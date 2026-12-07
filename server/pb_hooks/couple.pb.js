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
        };
    }

    function serializeCouple(record) {
        if (!record) return null;
        return {
            id: record.id,
            user_a: record.getString("user_a"),
            user_b: record.getString("user_b"),
            invite_code: record.getString("invite_code"),
            invite_expires: record.getString("invite_expires"),
            start_date: record.getString("start_date"),
            home_title: record.getString("home_title"),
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

            if (orphanCouple && orphanCouple.id !== targetCouple.id) {
                txApp.delete(orphanCouple);
            }

            const partner = txApp.findRecordById("users", targetCouple.getString("user_a"));
            resultPayload = {
                paired: true,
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
        };
    }

    function serializeCouple(record) {
        if (!record) return null;
        return {
            id: record.id,
            user_a: record.getString("user_a"),
            user_b: record.getString("user_b"),
            invite_code: record.getString("invite_code"),
            invite_expires: record.getString("invite_expires"),
            start_date: record.getString("start_date"),
            home_title: record.getString("home_title"),
        };
    }

    const coupleId = auth.getString("couple");
    if (!coupleId) {
        return e.json(200, {
            paired: false,
            couple: null,
            partner: null,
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
        } catch (_) {
            partnerRecord = null;
        }
    }

    return e.json(200, {
        paired: paired,
        couple: serializeCouple(coupleRecord),
        partner: serializePartner(partnerRecord),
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

        return e.json(200, {
            couple: {
                id: coupleRecord.id,
                user_a: coupleRecord.getString("user_a"),
                user_b: coupleRecord.getString("user_b"),
                invite_code: coupleRecord.getString("invite_code"),
                invite_expires: coupleRecord.getString("invite_expires"),
                start_date: coupleRecord.getString("start_date"),
                home_title: coupleRecord.getString("home_title"),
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
            },
        });
    } catch (err) {
        $app.logger().error("POST /api/couple/home-title failed", "error", String(err));
        return e.internalServerError("更新顶栏文字失败，请稍后重试", null);
    }
}, $apis.requireAuth());
