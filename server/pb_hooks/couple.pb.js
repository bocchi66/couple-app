/// <reference path="../pb_data/types.d.ts" />

// POST /api/couple/invite
// 生成或刷新 6 位邀请码（有效期 24 小时）
routerAdd("POST", "/api/couple/invite", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    function generateInviteCode(length) {
        const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        let result = "";
        for (let i = 0; i < length; i++) {
            const idx = Math.floor(Math.random() * chars.length);
            result += chars.charAt(idx);
        }
        return result;
    }

    function formatDateOnly(date) {
        const y = date.getFullYear();
        const m = String(date.getMonth() + 1).padStart(2, "0");
        const d = String(date.getDate()).padStart(2, "0");
        return `${y}-${m}-${d}`;
    }

    try {
        const existingCoupleId = auth.getString("couple");
        let coupleRecord = null;

        if (existingCoupleId) {
            try {
                coupleRecord = $app.findRecordById("couples", existingCoupleId);
            } catch (_) {
                coupleRecord = null;
            }
        }

        if (coupleRecord && coupleRecord.getString("user_b")) {
            return e.badRequestError("你已经完成配对，无法再次生成邀请码", null);
        }

        let inviteCode = "";
        for (let attempt = 0; attempt < 8; attempt++) {
            const candidate = generateInviteCode(6);
            try {
                $app.findFirstRecordByFilter("couples", "invite_code = {:code}", { code: candidate });
            } catch (_) {
                inviteCode = candidate;
                break;
            }
        }
        if (!inviteCode) {
            return e.internalServerError("生成邀请码失败，请重试", null);
        }

        const expiresIso = new Date(Date.now() + 24 * 60 * 60 * 1000).toISOString();

        $app.runInTransaction((txApp) => {
            if (coupleRecord) {
                coupleRecord.set("invite_code", inviteCode);
                coupleRecord.set("invite_expires", expiresIso);
                txApp.save(coupleRecord);
            } else {
                const couplesCollection = txApp.findCollectionByNameOrId("couples");
                const newCouple = new Record(couplesCollection);
                newCouple.set("user_a", auth.id);
                newCouple.set("invite_code", inviteCode);
                newCouple.set("invite_expires", expiresIso);
                newCouple.set("start_date", formatDateOnly(new Date()));
                txApp.save(newCouple);

                const freshUser = txApp.findRecordById("users", auth.id);
                freshUser.set("couple", newCouple.id);
                txApp.save(freshUser);
                coupleRecord = newCouple;
            }
        });

        return e.json(200, {
            couple_id: coupleRecord.id,
            invite_code: inviteCode,
            invite_expires: expiresIso,
        });
    } catch (err) {
        $app.logger().error("POST /api/couple/invite failed", "error", String(err));
        return e.internalServerError("生成邀请码失败，请稍后重试", null);
    }
}, $apis.requireAuth());

// POST /api/couple/join
// 输入对方的 6 位邀请码完成配对
routerAdd("POST", "/api/couple/join", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    function formatDateOnly(date) {
        const y = date.getFullYear();
        const m = String(date.getMonth() + 1).padStart(2, "0");
        const d = String(date.getDate()).padStart(2, "0");
        return `${y}-${m}-${d}`;
    }

    function serializePartner(record) {
        if (!record) return null;
        return {
            id: record.id,
            nickname: record.getString("nickname"),
            email: record.getString("email"),
            avatar: record.getString("avatar"),
            avatar_key: record.getString("avatar_key"),
            birthday: record.getString("birthday"),
            birthday_lunar: record.getBool("birthday_lunar"),
            is_bot: record.getBool("is_bot"),
            is_pro: record.getBool("is_pro"),
            badge_text: String(record.getString("badge_text") || "").trim(),
            equipped_badge: String(record.getString("equipped_badge") || "").trim(),
            pro_badge_style: String(record.getString("pro_badge_style") || "").trim(),
        };
    }

    function serializeCouple(record) {
        if (!record) return null;
        function parseJsonArray(field) {
            try {
                const raw = record.getString(field);
                if (!raw || raw === "null") return [];
                const parsed = JSON.parse(raw);
                return Array.isArray(parsed) ? parsed : [];
            } catch (_) {
                return [];
            }
        }
        return {
            id: record.id,
            user_a: record.getString("user_a"),
            user_b: record.getString("user_b"),
            invite_code: record.getString("invite_code"),
            invite_expires: record.getString("invite_expires"),
            start_date: record.getString("start_date"),
            home_title: record.getString("home_title"),
            is_bot_partner: record.getBool("is_bot_partner"),
            custom_moods: parseJsonArray("custom_moods"),
            diary_mood_tags: parseJsonArray("diary_mood_tags"),
            diary_weather_tags: parseJsonArray("diary_weather_tags"),
            bucket_categories: parseJsonArray("bucket_categories"),
        };
    }

    const body = e.requestInfo().body || {};
    const inviteCode = String(body.invite_code || "").trim().toUpperCase();
    const startDateInput = String(body.start_date || "").trim();

    if (!inviteCode || inviteCode.length < 4) {
        return e.badRequestError("请输入有效的邀请码", null);
    }

    let resultPayload = null;
    let errorMessage = "";

    try {
        $app.runInTransaction((txApp) => {
            const currentUser = txApp.findRecordById("users", auth.id);
            const currentCoupleId = currentUser.getString("couple");
            let orphanCouple = null;

            if (currentCoupleId) {
                try {
                    const existingCouple = txApp.findRecordById("couples", currentCoupleId);
                    if (existingCouple.getString("user_b")) {
                        errorMessage = "你已经完成配对，无法重复绑定";
                        throw new Error(errorMessage);
                    }
                    if (existingCouple.getString("user_a") === currentUser.id) {
                        orphanCouple = existingCouple;
                    }
                } catch (err) {
                    if (errorMessage) throw err;
                }
            }

            let targetCouple = null;
            try {
                targetCouple = txApp.findFirstRecordByFilter("couples", "invite_code = {:code}", { code: inviteCode });
            } catch (_) {
                errorMessage = "邀请码不存在或已失效";
                throw new Error(errorMessage);
            }

            if (targetCouple.getString("user_b")) {
                errorMessage = "该邀请码已被使用";
                throw new Error(errorMessage);
            }
            if (targetCouple.getString("user_a") === currentUser.id) {
                errorMessage = "不能绑定自己生成的邀请码";
                throw new Error(errorMessage);
            }

            const expiresStr = targetCouple.getString("invite_expires");
            if (expiresStr) {
                const expiresMs = Date.parse(expiresStr.replace(" ", "T"));
                if (!Number.isNaN(expiresMs) && expiresMs < Date.now()) {
                    errorMessage = "邀请码已过期，请让对方重新生成";
                    throw new Error(errorMessage);
                }
            }

            const partnerId = targetCouple.getString("user_a");
            let restoredCouple = null;
            try {
                const histList = txApp.findRecordsByFilter(
                    "couples",
                    "((user_a = {:ua} && user_b = {:ub}) || (user_a = {:ub} && user_b = {:ua})) && id != {:tid}",
                    "",
                    50,
                    0,
                    { ua: partnerId, ub: currentUser.id, tid: targetCouple.id }
                );
                if (histList && histList.length > 0) {
                    const dataCollections = ["diaries", "pins", "anniversaries", "moods", "todos", "chore_logs"];
                    let bestCouple = histList[0];
                    let bestScore = -1;
                    for (const cand of histList) {
                        let score = 0;
                        for (const colName of dataCollections) {
                            try {
                                const rows = txApp.findRecordsByFilter(
                                    colName,
                                    "couple = {:cid}",
                                    "",
                                    1,
                                    0,
                                    { cid: cand.id }
                                );
                                if (rows && rows.length > 0) {
                                    score += 1;
                                }
                            } catch (_) {}
                        }
                        if (score > bestScore) {
                            bestScore = score;
                            bestCouple = cand;
                        }
                    }
                    restoredCouple = bestCouple;
                }
            } catch (histErr) {
                $app.logger().warn("POST /api/couple/join history lookup failed", "error", String(histErr));
                restoredCouple = null;
            }

            const partner = txApp.findRecordById("users", partnerId);

            if (restoredCouple) {
                restoredCouple.set("invite_code", "");
                restoredCouple.set("invite_expires", "");
                if (startDateInput) {
                    restoredCouple.set("start_date", startDateInput);
                } else if (!restoredCouple.getString("start_date")) {
                    restoredCouple.set("start_date", formatDateOnly(new Date()));
                }
                txApp.save(restoredCouple);

                partner.set("couple", restoredCouple.id);
                txApp.save(partner);
                currentUser.set("couple", restoredCouple.id);
                txApp.save(currentUser);

                const { seedInitialMilestonesIfNeeded } = require(`${__hooks}/milestone_helper.js`);
                seedInitialMilestonesIfNeeded(txApp, restoredCouple);

                if (orphanCouple && orphanCouple.id !== restoredCouple.id && orphanCouple.id !== targetCouple.id) {
                    txApp.delete(orphanCouple);
                }
                if (targetCouple.id !== restoredCouple.id) {
                    txApp.delete(targetCouple);
                }

                resultPayload = {
                    paired: true,
                    restored: true,
                    couple: serializeCouple(restoredCouple),
                    partner: serializePartner(partner),
                };
                return;
            }

            targetCouple.set("user_b", currentUser.id);
            targetCouple.set("invite_code", "");
            targetCouple.set("invite_expires", "");
            if (startDateInput) {
                targetCouple.set("start_date", startDateInput);
            } else if (!targetCouple.getString("start_date")) {
                targetCouple.set("start_date", formatDateOnly(new Date()));
            }
            txApp.save(targetCouple);

            currentUser.set("couple", targetCouple.id);
            txApp.save(currentUser);

            const { seedInitialMilestonesIfNeeded } = require(`${__hooks}/milestone_helper.js`);
            seedInitialMilestonesIfNeeded(txApp, targetCouple);

            if (orphanCouple && orphanCouple.id !== targetCouple.id) {
                txApp.delete(orphanCouple);
            }

            resultPayload = {
                paired: true,
                restored: false,
                couple: serializeCouple(targetCouple),
                partner: serializePartner(partner),
            };
        });
    } catch (err) {
        if (!errorMessage) {
            $app.logger().error("POST /api/couple/join failed", "error", String(err));
        }
        return e.badRequestError(errorMessage || "配对失败，请稍后重试", null);
    }

    return e.json(200, resultPayload);
}, $apis.requireAuth());

// GET /api/couple/me
// 查询当前用户的配对状态和伴侣信息
routerAdd("GET", "/api/couple/me", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    function serializePartner(record) {
        if (!record) return null;
        return {
            id: record.id,
            nickname: record.getString("nickname"),
            email: record.getString("email"),
            avatar: record.getString("avatar"),
            avatar_key: record.getString("avatar_key"),
            birthday: record.getString("birthday"),
            birthday_lunar: record.getBool("birthday_lunar"),
            is_bot: record.getBool("is_bot"),
            is_pro: record.getBool("is_pro"),
            badge_text: String(record.getString("badge_text") || "").trim(),
            equipped_badge: String(record.getString("equipped_badge") || "").trim(),
            pro_badge_style: String(record.getString("pro_badge_style") || "").trim(),
        };
    }

    function serializeCouple(record) {
        if (!record) return null;
        function parseJsonArray(field) {
            try {
                const raw = record.getString(field);
                if (!raw || raw === "null") return [];
                const parsed = JSON.parse(raw);
                return Array.isArray(parsed) ? parsed : [];
            } catch (_) {
                return [];
            }
        }
        return {
            id: record.id,
            user_a: record.getString("user_a"),
            user_b: record.getString("user_b"),
            invite_code: record.getString("invite_code"),
            invite_expires: record.getString("invite_expires"),
            start_date: record.getString("start_date"),
            home_title: record.getString("home_title"),
            is_bot_partner: record.getBool("is_bot_partner"),
            custom_moods: parseJsonArray("custom_moods"),
            diary_mood_tags: parseJsonArray("diary_mood_tags"),
            diary_weather_tags: parseJsonArray("diary_weather_tags"),
            bucket_categories: parseJsonArray("bucket_categories"),
        };
    }

    const sponsorHelper = require(`${__hooks}/sponsor_helper.js`);
    let selfIsPro = auth.getBool("is_pro");
    let selfBadgeText = String(auth.getString("badge_text") || "").trim();
    const selfEquippedBadge = String(auth.getString("equipped_badge") || "").trim();
    const selfProBadgeStyle = String(auth.getString("pro_badge_style") || "").trim();
    const selfCreated = String(auth.getString("created") || auth.getString("updated") || "").trim();
    let trialNoticeEnabled = /^(1|true|yes|on)$/i.test(
        String($os.getenv("ER_TRIAL_NOTICE_ENABLED") || "").trim()
    );
    if (!trialNoticeEnabled) {
        try {
            const cfg = $app.findFirstRecordByFilter("app_config", "key = 'default'");
            if (cfg && cfg.getBool("trial_notice_enabled")) {
                trialNoticeEnabled = true;
            }
        } catch (_) {}
    }
    const sponsorStatus = sponsorHelper.getSponsorStatusByEmail($app, auth.getString("email"));
    const currentBadges = sponsorHelper.parseBadgeList(selfBadgeText);
    let missingSponsorBadge = false;
    for (let i = 0; i < sponsorStatus.badges.length; i++) {
        if (currentBadges.indexOf(sponsorStatus.badges[i]) === -1) {
            missingSponsorBadge = true;
            break;
        }
    }
    if ((!selfIsPro && sponsorStatus.isPro) || missingSponsorBadge) {
        const synced = sponsorHelper.syncUserProByEmail($app, auth.getString("email"));
        selfIsPro = synced.isPro;
        selfBadgeText = synced.badgeText || selfBadgeText;
    }

    const coupleId = auth.getString("couple");
    if (!coupleId) {
        return e.json(200, {
            paired: false,
            couple: null,
            partner: null,
            self_is_pro: selfIsPro,
            self_badge_text: selfBadgeText,
            self_equipped_badge: selfEquippedBadge,
            self_pro_badge_style: selfProBadgeStyle,
            self_created: selfCreated,
            trial_notice_enabled: trialNoticeEnabled,
        });
    }

    let coupleRecord = null;
    try {
        coupleRecord = $app.findRecordById("couples", coupleId);
    } catch (_) {
        return e.json(200, {
            paired: false,
            couple: null,
            partner: null,
            self_is_pro: selfIsPro,
            self_badge_text: selfBadgeText,
            self_equipped_badge: selfEquippedBadge,
            self_pro_badge_style: selfProBadgeStyle,
            self_created: selfCreated,
            trial_notice_enabled: trialNoticeEnabled,
        });
    }

    const userAId = coupleRecord.getString("user_a");
    const userBId = coupleRecord.getString("user_b");
    const paired = Boolean(userAId && userBId);

    let partnerRecord = null;
    if (paired) {
        const partnerId = userAId === auth.id ? userBId : userAId;
        try {
            partnerRecord = $app.findRecordById("users", partnerId);
            if (partnerRecord && !partnerRecord.getBool("is_bot")) {
                const pStatus = sponsorHelper.getSponsorStatusByEmail($app, partnerRecord.getString("email"));
                const pCurrentBadges = sponsorHelper.parseBadgeList(partnerRecord.getString("badge_text"));
                let pMissingBadge = false;
                for (let i = 0; i < pStatus.badges.length; i++) {
                    if (pCurrentBadges.indexOf(pStatus.badges[i]) === -1) {
                        pMissingBadge = true;
                        break;
                    }
                }
                if ((!partnerRecord.getBool("is_pro") && pStatus.isPro) || pMissingBadge) {
                    sponsorHelper.syncUserProByEmail($app, partnerRecord.getString("email"));
                    partnerRecord = $app.findRecordById("users", partnerId);
                }
            }
        } catch (_) {
            partnerRecord = null;
        }
    }

    return e.json(200, {
        paired: paired,
        couple: serializeCouple(coupleRecord),
        partner: serializePartner(partnerRecord),
        self_is_pro: selfIsPro,
        self_badge_text: selfBadgeText,
        self_equipped_badge: selfEquippedBadge,
        self_pro_badge_style: selfProBadgeStyle,
        self_created: selfCreated,
        trial_notice_enabled: trialNoticeEnabled,
    });
}, $apis.requireAuth());

// POST /api/couple/start-date
// 修改在一起的起始日期
routerAdd("POST", "/api/couple/start-date", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    const body = e.requestInfo().body || {};
    const startDate = String(body.start_date || "").trim();
    if (!/^\d{4}-\d{2}-\d{2}$/.test(startDate)) {
        return e.badRequestError("日期格式需为 YYYY-MM-DD", null);
    }

    const coupleId = auth.getString("couple");
    if (!coupleId) {
        return e.badRequestError("尚未绑定伴侣", null);
    }

    try {
        const coupleRecord = $app.findRecordById("couples", coupleId);
        coupleRecord.set("start_date", startDate);
        $app.save(coupleRecord);

        const { seedInitialMilestonesIfNeeded } = require(`${__hooks}/milestone_helper.js`);
        seedInitialMilestonesIfNeeded($app, coupleRecord);

        return e.json(200, {
            couple: {
                id: coupleRecord.id,
                user_a: coupleRecord.getString("user_a"),
                user_b: coupleRecord.getString("user_b"),
                invite_code: coupleRecord.getString("invite_code"),
                invite_expires: coupleRecord.getString("invite_expires"),
                start_date: coupleRecord.getString("start_date"),
                home_title: coupleRecord.getString("home_title"),
                custom_moods: (() => { try { return JSON.parse(coupleRecord.getString("custom_moods") || "[]") || []; } catch (_) { return []; } })(),
                diary_mood_tags: (() => { try { return JSON.parse(coupleRecord.getString("diary_mood_tags") || "[]") || []; } catch (_) { return []; } })(),
                diary_weather_tags: (() => { try { return JSON.parse(coupleRecord.getString("diary_weather_tags") || "[]") || []; } catch (_) { return []; } })(),
                bucket_categories: (() => { try { return JSON.parse(coupleRecord.getString("bucket_categories") || "[]") || []; } catch (_) { return []; } })(),
            },
        });
    } catch (err) {
        $app.logger().error("POST /api/couple/start-date failed", "error", String(err));
        return e.internalServerError("更新日期失败，请稍后重试", null);
    }
}, $apis.requireAuth());

// POST /api/couple/home-title
// 修改首页顶栏文字
routerAdd("POST", "/api/couple/home-title", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    const body = e.requestInfo().body || {};
    const homeTitle = String(body.home_title || "").trim().slice(0, 20);

    const coupleId = auth.getString("couple");
    if (!coupleId) {
        return e.badRequestError("尚未绑定伴侣", null);
    }

    try {
        const coupleRecord = $app.findRecordById("couples", coupleId);
        coupleRecord.set("home_title", homeTitle);
        $app.save(coupleRecord);

        return e.json(200, {
            couple: {
                id: coupleRecord.id,
                user_a: coupleRecord.getString("user_a"),
                user_b: coupleRecord.getString("user_b"),
                invite_code: coupleRecord.getString("invite_code"),
                invite_expires: coupleRecord.getString("invite_expires"),
                start_date: coupleRecord.getString("start_date"),
                home_title: coupleRecord.getString("home_title"),
                custom_moods: (() => { try { return JSON.parse(coupleRecord.getString("custom_moods") || "[]") || []; } catch (_) { return []; } })(),
                diary_mood_tags: (() => { try { return JSON.parse(coupleRecord.getString("diary_mood_tags") || "[]") || []; } catch (_) { return []; } })(),
                diary_weather_tags: (() => { try { return JSON.parse(coupleRecord.getString("diary_weather_tags") || "[]") || []; } catch (_) { return []; } })(),
                bucket_categories: (() => { try { return JSON.parse(coupleRecord.getString("bucket_categories") || "[]") || []; } catch (_) { return []; } })(),
            },
        });
    } catch (err) {
        $app.logger().error("POST /api/couple/home-title failed", "error", String(err));
        return e.internalServerError("更新顶栏文字失败，请稍后重试", null);
    }
}, $apis.requireAuth());

// POST /api/couple/custom-tags
// 保存双人共用的自定义心情选项与日记标签
routerAdd("POST", "/api/couple/custom-tags", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    const coupleId = auth.getString("couple");
    if (!coupleId) {
        return e.badRequestError("尚未绑定伴侣", null);
    }

    const body = e.requestInfo().body || {};

    function parseJsonArray(record, field) {
        try {
            const raw = record.getString(field);
            if (!raw || raw === "null") return [];
            const parsed = JSON.parse(raw);
            return Array.isArray(parsed) ? parsed : [];
        } catch (_) {
            return [];
        }
    }

    try {
        const coupleRecord = $app.findRecordById("couples", coupleId);

        if (Array.isArray(body.custom_moods)) {
            const cleanedMoods = body.custom_moods
                .slice(0, 8)
                .map((item, idx) => ({
                    key: String((item && item.key) || ("custom_" + (idx + 1))).trim().slice(0, 24),
                    emoji: String((item && item.emoji) || "💗").trim().slice(0, 8) || "💗",
                    label: String((item && item.label) || "").trim().slice(0, 12),
                }))
                .filter((item) => item.key && item.label);
            coupleRecord.set("custom_moods", cleanedMoods);
        }

        if (Array.isArray(body.diary_mood_tags)) {
            const cleanedDiaryMoods = body.diary_mood_tags
                .slice(0, 16)
                .map((s) => String(s || "").trim().slice(0, 12))
                .filter(Boolean);
            coupleRecord.set("diary_mood_tags", cleanedDiaryMoods);
        }

        if (Array.isArray(body.diary_weather_tags)) {
            const cleanedWeathers = body.diary_weather_tags
                .slice(0, 16)
                .map((s) => String(s || "").trim().slice(0, 12))
                .filter(Boolean);
            coupleRecord.set("diary_weather_tags", cleanedWeathers);
        }

        if (Array.isArray(body.bucket_categories)) {
            const seenKeys = {};
            const cleanedBucketCats = body.bucket_categories
                .slice(0, 12)
                .map((item, idx) => ({
                    key: String((item && item.key) || ("cat_" + (idx + 1))).trim().slice(0, 24),
                    emoji: String((item && item.emoji) || "✨").trim().slice(0, 8) || "✨",
                    label: String((item && item.label) || "").trim().slice(0, 12),
                }))
                .filter((item) => {
                    if (!item.key || !item.label || seenKeys[item.key]) return false;
                    seenKeys[item.key] = true;
                    return true;
                });
            coupleRecord.set("bucket_categories", cleanedBucketCats);
        }

        $app.save(coupleRecord);

        return e.json(200, {
            couple: {
                id: coupleRecord.id,
                user_a: coupleRecord.getString("user_a"),
                user_b: coupleRecord.getString("user_b"),
                invite_code: coupleRecord.getString("invite_code"),
                invite_expires: coupleRecord.getString("invite_expires"),
                start_date: coupleRecord.getString("start_date"),
                home_title: coupleRecord.getString("home_title"),
                custom_moods: parseJsonArray(coupleRecord, "custom_moods"),
                diary_mood_tags: parseJsonArray(coupleRecord, "diary_mood_tags"),
                diary_weather_tags: parseJsonArray(coupleRecord, "diary_weather_tags"),
                bucket_categories: parseJsonArray(coupleRecord, "bucket_categories"),
            },
        });
    } catch (err) {
        $app.logger().error("POST /api/couple/custom-tags failed", "error", String(err));
        return e.internalServerError("保存自定义标签失败，请稍后重试", null);
    }
}, $apis.requireAuth());

// POST /api/couple/unbind
// 软解绑伴侣：清空双方账号上的 couple 关联，保留原 couple 数据以便原伴侣重绑时自动恢复
routerAdd("POST", "/api/couple/unbind", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    const coupleId = auth.getString("couple");
    if (!coupleId) {
        return e.badRequestError("当前尚未绑定伴侣", null);
    }

    let partnerId = "";
    let isBotPartner = false;
    let myName = auth.getString("nickname") || "对方";

    try {
        $app.runInTransaction((txApp) => {
            const currentUser = txApp.findRecordById("users", auth.id);
            myName = currentUser.getString("nickname") || myName;
            const coupleRecord = txApp.findRecordById("couples", coupleId);
            const userA = coupleRecord.getString("user_a");
            const userB = coupleRecord.getString("user_b");
            partnerId = userA === auth.id ? userB : userA;
            isBotPartner = coupleRecord.getBool("is_bot_partner");

            coupleRecord.set("invite_code", "");
            coupleRecord.set("invite_expires", "");
            txApp.save(coupleRecord);

            currentUser.set("couple", "");
            txApp.save(currentUser);

            if (partnerId) {
                try {
                    const partnerUser = txApp.findRecordById("users", partnerId);
                    if (partnerUser.getString("couple") === coupleId) {
                        partnerUser.set("couple", "");
                        txApp.save(partnerUser);
                    }
                } catch (_) {}
            }
        });
    } catch (err) {
        $app.logger().error("POST /api/couple/unbind failed", "error", String(err));
        return e.internalServerError("解除绑定失败，请稍后重试", null);
    }

    if (partnerId && !isBotPartner) {
        try {
            const jpush = require(__hooks + "/jpush_helper.js");
            jpush.sendToUser(
                $app,
                partnerId,
                "伴侣绑定状态变更",
                `${myName} 已解除伴侣绑定，重新绑定可恢复历史回忆`,
                { tab: "profile" }
            );
        } catch (pushErr) {
            $app.logger().warn("POST /api/couple/unbind push failed", "error", String(pushErr));
        }
    }

    return e.json(200, { ok: true });
}, $apis.requireAuth());

// POST /api/couple/pair-bot
// 与人机（虚拟伴侣）配对并直接进入
routerAdd("POST", "/api/couple/pair-bot", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    function formatDateOnly(date) {
        const y = date.getFullYear();
        const m = String(date.getMonth() + 1).padStart(2, "0");
        const d = String(date.getDate()).padStart(2, "0");
        return `${y}-${m}-${d}`;
    }

    function randomString(len) {
        const chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!@#";
        let out = "";
        for (let i = 0; i < len; i++) {
            out += chars.charAt(Math.floor(Math.random() * chars.length));
        }
        return out;
    }

    function serializeBotCouple(record) {
        function parseJsonArray(field) {
            try {
                const raw = record.getString(field);
                if (!raw || raw === "null") return [];
                const parsed = JSON.parse(raw);
                return Array.isArray(parsed) ? parsed : [];
            } catch (_) {
                return [];
            }
        }
        return {
            id: record.id,
            user_a: record.getString("user_a"),
            user_b: record.getString("user_b"),
            invite_code: "",
            invite_expires: "",
            start_date: record.getString("start_date"),
            home_title: record.getString("home_title"),
            is_bot_partner: true,
            custom_moods: parseJsonArray("custom_moods"),
            diary_mood_tags: parseJsonArray("diary_mood_tags"),
            diary_weather_tags: parseJsonArray("diary_weather_tags"),
            bucket_categories: parseJsonArray("bucket_categories"),
        };
    }

    function serializeBotPartner(record) {
        return {
            id: record.id,
            nickname: record.getString("nickname"),
            email: record.getString("email"),
            avatar: record.getString("avatar"),
            avatar_key: record.getString("avatar_key"),
            birthday: record.getString("birthday"),
            birthday_lunar: record.getBool("birthday_lunar"),
            is_bot: true,
            is_pro: record.getBool("is_pro"),
            badge_text: String(record.getString("badge_text") || "").trim(),
            equipped_badge: String(record.getString("equipped_badge") || "").trim(),
            pro_badge_style: String(record.getString("pro_badge_style") || "").trim(),
        };
    }

    const body = e.requestInfo().body || {};
    const botEmailInput = String(body.bot_email || "").trim().toLowerCase();
    const botNickname = String(body.nickname || "").trim().slice(0, 40) || "小机器人";
    const botAvatarKey = String(body.avatar_key || "").trim().slice(0, 255);
    const startDateInput = String(body.start_date || "").trim();
    const startDate = /^\d{4}-\d{2}-\d{2}$/.test(startDateInput) ? startDateInput : formatDateOnly(new Date());

    let resultPayload = null;
    let errorMessage = "";

    try {
        $app.runInTransaction((txApp) => {
            const currentUser = txApp.findRecordById("users", auth.id);
            const currentCoupleId = currentUser.getString("couple");
            let reusableCouple = null;

            if (currentCoupleId) {
                try {
                    const existing = txApp.findRecordById("couples", currentCoupleId);
                    if (existing.getString("user_b")) {
                        errorMessage = "你已经完成配对，无法重复配对";
                        return;
                    }
                    reusableCouple = existing;
                } catch (_) {}
            }

            if (botEmailInput) {
                // 通过人机邮箱恢复原人机绑定与历史数据
                let botUser = null;
                try {
                    botUser = txApp.findFirstRecordByFilter("users", "email = {:email}", { email: botEmailInput });
                } catch (_) {
                    botUser = null;
                }
                if (!botUser || !botUser.getBool("is_bot")) {
                    errorMessage = "未找到该人机邮箱，请核对后重试";
                    return;
                }
                if (botUser.getString("couple")) {
                    errorMessage = "该人机当前已处于绑定状态";
                    return;
                }

                const historyList = txApp.findRecordsByFilter(
                    "couples",
                    "(user_a = {:u1} && user_b = {:u2}) || (user_a = {:u2} && user_b = {:u1})",
                    "",
                    20,
                    0,
                    { u1: auth.id, u2: botUser.id }
                ) || [];

                if (historyList.length === 0) {
                    errorMessage = "未找到你与该人机的历史绑定记录";
                    return;
                }

                let targetCouple = historyList[0];
                let bestScore = -1;
                const checkCollections = ["diaries", "pins", "anniversaries", "moods", "todos", "chore_logs"];
                for (let i = 0; i < historyList.length; i++) {
                    const cand = historyList[i];
                    let score = 0;
                    for (let j = 0; j < checkCollections.length; j++) {
                        try {
                            const found = txApp.findRecordsByFilter(
                                checkCollections[j],
                                "couple = {:cid}",
                                "",
                                1,
                                0,
                                { cid: cand.id }
                            );
                            if (found && found.length > 0) score++;
                        } catch (_) {}
                    }
                    if (score > bestScore) {
                        bestScore = score;
                        targetCouple = cand;
                    }
                }

                if (reusableCouple && reusableCouple.id !== targetCouple.id) {
                    try {
                        txApp.delete(reusableCouple);
                    } catch (_) {}
                }

                targetCouple.set("invite_code", "");
                targetCouple.set("invite_expires", "");
                targetCouple.set("is_bot_partner", true);
                if (!targetCouple.getString("start_date")) {
                    targetCouple.set("start_date", startDate);
                }
                txApp.save(targetCouple);

                currentUser.set("couple", targetCouple.id);
                txApp.save(currentUser);

                botUser.set("couple", targetCouple.id);
                txApp.save(botUser);

                const { seedInitialMilestonesIfNeeded } = require(`${__hooks}/milestone_helper.js`);
                seedInitialMilestonesIfNeeded(txApp, targetCouple);

                resultPayload = {
                    paired: true,
                    restored: true,
                    couple: serializeBotCouple(targetCouple),
                    partner: serializeBotPartner(botUser),
                };
                return;
            }

            // 新建人机伴侣
            const usersCollection = txApp.findCollectionByNameOrId("users");
            const botUser = new Record(usersCollection);
            const botPassword = randomString(28);
            botUser.set("email", `bot_${auth.id}_${Date.now()}_${Math.floor(Math.random() * 1000)}@bot.local`);
            botUser.set("password", botPassword);
            botUser.set("passwordConfirm", botPassword);
            botUser.set("verified", true);
            botUser.set("nickname", botNickname);
            if (botAvatarKey) {
                botUser.set("avatar_key", botAvatarKey);
            }
            botUser.set("is_bot", true);
            txApp.save(botUser);

            let targetCouple = reusableCouple;
            if (!targetCouple) {
                const couplesCollection = txApp.findCollectionByNameOrId("couples");
                targetCouple = new Record(couplesCollection);
            }
            targetCouple.set("user_a", auth.id);
            targetCouple.set("user_b", botUser.id);
            targetCouple.set("invite_code", "");
            targetCouple.set("invite_expires", "");
            targetCouple.set("start_date", startDate);
            targetCouple.set("is_bot_partner", true);
            txApp.save(targetCouple);

            currentUser.set("couple", targetCouple.id);
            txApp.save(currentUser);

            botUser.set("couple", targetCouple.id);
            txApp.save(botUser);

            const { seedInitialMilestonesIfNeeded } = require(`${__hooks}/milestone_helper.js`);
            seedInitialMilestonesIfNeeded(txApp, targetCouple);

            resultPayload = {
                paired: true,
                restored: false,
                couple: serializeBotCouple(targetCouple),
                partner: serializeBotPartner(botUser),
            };
        });

        if (errorMessage) {
            return e.badRequestError(errorMessage, null);
        }
        return e.json(200, resultPayload);
    } catch (err) {
        $app.logger().error("POST /api/couple/pair-bot failed", "error", String(err));
        return e.internalServerError("人机配对失败，请稍后重试", null);
    }
}, $apis.requireAuth());

// POST /api/couple/update-bot
// 修改人机伴侣的昵称与头像
routerAdd("POST", "/api/couple/update-bot", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    const coupleId = auth.getString("couple");
    if (!coupleId) {
        return e.badRequestError("尚未绑定伴侣", null);
    }

    const body = e.requestInfo().body || {};
    const hasNickname = Object.prototype.hasOwnProperty.call(body, "nickname");
    const hasAvatarKey = Object.prototype.hasOwnProperty.call(body, "avatar_key");

    try {
        const coupleRecord = $app.findRecordById("couples", coupleId);
        if (!coupleRecord.getBool("is_bot_partner")) {
            return e.badRequestError("当前伴侣不是人机，无法直接修改", null);
        }

        const userA = coupleRecord.getString("user_a");
        const userB = coupleRecord.getString("user_b");
        const botId = userA === auth.id ? userB : userA;
        if (!botId) {
            return e.badRequestError("未找到人机伴侣记录", null);
        }

        const botUser = $app.findRecordById("users", botId);
        if (hasNickname) {
            const nickname = String(body.nickname || "").trim().slice(0, 40);
            if (!nickname) {
                return e.badRequestError("人机昵称不能为空", null);
            }
            botUser.set("nickname", nickname);
        }
        if (hasAvatarKey) {
            botUser.set("avatar_key", String(body.avatar_key || "").trim().slice(0, 255));
        }
        $app.save(botUser);

        return e.json(200, {
            partner: {
                id: botUser.id,
                nickname: botUser.getString("nickname"),
                email: botUser.getString("email"),
                avatar: botUser.getString("avatar"),
                avatar_key: botUser.getString("avatar_key"),
                birthday: botUser.getString("birthday"),
                birthday_lunar: botUser.getBool("birthday_lunar"),
                is_bot: botUser.getBool("is_bot"),
                is_pro: botUser.getBool("is_pro"),
                badge_text: String(botUser.getString("badge_text") || "").trim(),
                equipped_badge: String(botUser.getString("equipped_badge") || "").trim(),
                pro_badge_style: String(botUser.getString("pro_badge_style") || "").trim(),
            },
        });
    } catch (err) {
        $app.logger().error("POST /api/couple/update-bot failed", "error", String(err));
        return e.internalServerError("更新人机信息失败，请稍后重试", null);
    }
}, $apis.requireAuth());
