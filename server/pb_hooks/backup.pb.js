/// <reference path="../pb_data/types.d.ts" />

// 1. 导出当前情侣空间数据为标准化 JSON
routerAdd("POST", "/api/backup/export", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    const coupleId = auth.getString("couple");
    if (!coupleId) {
        return e.badRequestError("尚未完成伴侣配对，暂无可导出数据", null);
    }

    let coupleRecord = null;
    try {
        coupleRecord = $app.findRecordById("couples", coupleId);
    } catch (_) {
        return e.badRequestError("情侣空间不存在", null);
    }

    const userA = coupleRecord.getString("user_a");
    const userB = coupleRecord.getString("user_b");
    const partnerId = auth.id === userA ? userB : (auth.id === userB ? userA : "");

    function toRole(uid) {
        if (!uid) return "";
        if (uid === auth.id) return "self";
        if (partnerId && uid === partnerId) return "partner";
        return "";
    }

    function parseJsonArray(raw) {
        if (Array.isArray(raw)) return raw;
        if (!raw) return [];
        try {
            const parsed = JSON.parse(String(raw));
            return Array.isArray(parsed) ? parsed : [];
        } catch (_) {
            return [];
        }
    }

    const allModules = ["anniversaries", "moods", "diaries", "pins", "house_tasks", "house_economy"];
    const body = e.requestInfo().body || {};
    const requestedModules = Array.isArray(body.modules) && body.modules.length > 0
        ? body.modules.map((m) => String(m))
        : allModules;
    const moduleSet = new Set(requestedModules);

    const data = {};

    // 1. 纪念日与在一起日期
    if (moduleSet.has("anniversaries")) {
        data.couple_meta = {
            start_date: coupleRecord.getString("start_date") || "",
            home_title: coupleRecord.getString("home_title") || "",
        };
        const anns = $app.findRecordsByFilter(
            "anniversaries",
            "couple = {:cid}",
            "-id",
            500,
            0,
            { cid: coupleId }
        );
        data.anniversaries = anns.map((r) => ({
            id: r.id,
            title: r.getString("title"),
            date: r.getString("date"),
            is_lunar: r.getBool("is_lunar"),
            yearly: r.getBool("yearly"),
            count_mode: r.getString("count_mode") || "countdown",
            is_milestone: r.getBool("is_milestone"),
            pinned: r.getBool("pinned"),
            sort_order: r.getInt("sort_order"),
        }));
    }

    // 2. 心情历史
    if (moduleSet.has("moods")) {
        const moods = $app.findRecordsByFilter(
            "moods",
            "couple = {:cid}",
            "-date",
            2000,
            0,
            { cid: coupleId }
        );
        data.moods = moods.map((r) => ({
            id: r.id,
            user_role: toRole(r.getString("user")),
            date: r.getString("date"),
            mood: r.getString("mood"),
            note: r.getString("note"),
        }));
    }

    // 3. 日记、评论与回应（私密日记仅导出当前操作者本人的）
    if (moduleSet.has("diaries")) {
        const diaries = $app.findRecordsByFilter(
            "diaries",
            "couple = {:cid} && (visibility = 'couple' || author = {:uid})",
            "-id",
            2000,
            0,
            { cid: coupleId, uid: auth.id }
        );
        const diaryIdSet = new Set();
        data.diaries = diaries.map((r) => {
            diaryIdSet.add(r.id);
            return {
                id: r.id,
                author_role: toRole(r.getString("author")),
                content: r.getString("content"),
                mood: r.getString("mood"),
                weather: r.getString("weather"),
                images: parseJsonArray(r.get("images")),
                visibility: r.getString("visibility") || "couple",
                diary_date: r.getString("diary_date"),
                pin: r.getString("pin") || "",
                pinned: r.getBool("pinned"),
                voice_url: r.getString("voice_url") || "",
                voice_duration: r.getInt("voice_duration") || 0,
            };
        });

        const comments = $app.findRecordsByFilter(
            "diary_comments",
            "couple = {:cid}",
            "-id",
            3000,
            0,
            { cid: coupleId }
        );
        data.diary_comments = [];
        for (const c of comments) {
            const did = c.getString("diary");
            if (!diaryIdSet.has(did)) continue;
            data.diary_comments.push({
                id: c.id,
                diary: did,
                author_role: toRole(c.getString("author")),
                content: c.getString("content"),
                images: parseJsonArray(c.get("images")),
                reply_to_name: c.getString("reply_to_name") || "",
            });
        }

        const reactions = $app.findRecordsByFilter(
            "diary_reactions",
            "couple = {:cid}",
            "-id",
            3000,
            0,
            { cid: coupleId }
        );
        data.diary_reactions = [];
        for (const rx of reactions) {
            const did = rx.getString("diary");
            if (!diaryIdSet.has(did)) continue;
            data.diary_reactions.push({
                id: rx.id,
                diary: did,
                user_role: toRole(rx.getString("user")),
                emoji: rx.getString("emoji"),
            });
        }

        try {
            const buckets = $app.findRecordsByFilter(
                "bucket_items",
                "couple = {:cid}",
                "-id",
                1000,
                0,
                { cid: coupleId }
            );
            data.bucket_items = buckets.map((b) => ({
                id: b.id,
                title: b.getString("title"),
                description: b.getString("description"),
                category: b.getString("category") || "romance",
                icon: b.getString("icon") || "💕",
                done: b.getBool("done"),
                done_at: b.getString("done_at"),
                done_note: b.getString("done_note"),
                done_by_role: toRole(b.getString("done_by")),
                created_by_role: toRole(b.getString("created_by")),
                images: parseJsonArray(b.get("images")),
            }));
        } catch (_) {}
    }

    // 4. 地图足迹
    if (moduleSet.has("pins")) {
        const pins = $app.findRecordsByFilter(
            "pins",
            "couple = {:cid}",
            "-id",
            1000,
            0,
            { cid: coupleId }
        );
        data.pins = pins.map((r) => ({
            id: r.id,
            author_role: toRole(r.getString("author")),
            category: r.getString("category") || "food",
            poi_id: r.getString("poi_id"),
            name: r.getString("name"),
            address: r.getString("address"),
            lat: r.getFloat("lat"),
            lng: r.getFloat("lng"),
            adcode: r.getString("adcode"),
            city_code: r.getString("city_code"),
            city: r.getString("city"),
            rating: r.getInt("rating"),
            review: r.getString("review"),
            images: parseJsonArray(r.get("images")),
            visited_at: r.getString("visited_at"),
        }));
    }

    // 5. 待办与家务打卡
    if (moduleSet.has("house_tasks")) {
        const templates = $app.findRecordsByFilter(
            "chore_templates",
            "couple = {:cid}",
            "-id",
            500,
            0,
            { cid: coupleId }
        );
        data.chore_templates = templates.map((r) => ({
            id: r.id,
            name: r.getString("name"),
            icon: r.getString("icon"),
            points: r.getInt("points"),
        }));

        const todos = $app.findRecordsByFilter(
            "todos",
            "couple = {:cid}",
            "-id",
            1000,
            0,
            { cid: coupleId }
        );
        data.todos = todos.map((r) => ({
            id: r.id,
            title: r.getString("title"),
            assignee_role: toRole(r.getString("assignee")),
            due: r.getString("due"),
            end_time: r.getString("end_time") || "",
            done: r.getBool("done"),
            done_by_role: toRole(r.getString("done_by")),
            chore_template: r.getString("chore_template"),
        }));

        const logs = $app.findRecordsByFilter(
            "chore_logs",
            "couple = {:cid}",
            "-id",
            2000,
            0,
            { cid: coupleId }
        );
        data.chore_logs = logs.map((r) => ({
            id: r.id,
            user_role: toRole(r.getString("user")),
            template: r.getString("template"),
            points: r.getInt("points"),
            photo: r.getString("photo"),
            note: r.getString("note"),
            status: r.getString("status"),
            bonus: r.getInt("bonus"),
            confirmed_by_role: toRole(r.getString("confirmed_by")),
        }));
    }

    // 6. 积分流水、商店与券包
    if (moduleSet.has("house_economy")) {
        const rewards = $app.findRecordsByFilter(
            "rewards",
            "couple = {:cid}",
            "-id",
            500,
            0,
            { cid: coupleId }
        );
        data.rewards = rewards.map((r) => ({
            id: r.id,
            name: r.getString("name"),
            icon: r.getString("icon"),
            cost: r.getInt("cost"),
            performer_role: toRole(r.getString("performer")),
            valid_days: r.getInt("valid_days"),
            active: r.getBool("active"),
        }));

        const coupons = $app.findRecordsByFilter(
            "coupons",
            "couple = {:cid}",
            "-id",
            1000,
            0,
            { cid: coupleId }
        );
        data.coupons = coupons.map((r) => ({
            id: r.id,
            owner_role: toRole(r.getString("owner")),
            performer_role: toRole(r.getString("performer")),
            reward: r.getString("reward"),
            status: r.getString("status"),
            expires_at: r.getString("expires_at"),
            use_note: r.getString("use_note"),
            reply_note: r.getString("reply_note"),
            fulfilled_at: r.getString("fulfilled_at"),
        }));

        const ledger = $app.findRecordsByFilter(
            "points_ledger",
            "couple = {:cid}",
            "-id",
            2000,
            0,
            { cid: coupleId }
        );
        data.points_ledger = ledger.map((r) => ({
            id: r.id,
            user_role: toRole(r.getString("user")),
            delta: r.getInt("delta"),
            reason: r.getString("reason"),
            ref_type: r.getString("ref_type"),
            ref_id: r.getString("ref_id"),
        }));
    }

    return e.json(200, {
        schema_version: 1,
        app_name: "贰",
        exported_at: new Date().toISOString(),
        modules: requestedModules,
        data: data,
    });
}, $apis.requireAuth());

// 2. 增量导入标准化 JSON 备份
routerAdd("POST", "/api/backup/import", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    const coupleId = auth.getString("couple");
    if (!coupleId) {
        return e.badRequestError("请先完成伴侣配对后再导入备份", null);
    }

    const body = e.requestInfo().body || {};
    if (Number(body.schema_version) !== 1 || !body.data || typeof body.data !== "object") {
        return e.badRequestError("不支持的备份文件格式或版本号", null);
    }

    let coupleRecord = null;
    try {
        coupleRecord = $app.findRecordById("couples", coupleId);
    } catch (_) {
        return e.badRequestError("情侣空间不存在", null);
    }

    const userA = coupleRecord.getString("user_a");
    const userB = coupleRecord.getString("user_b");
    const partnerId = auth.id === userA ? userB : (auth.id === userB ? userA : "");

    function fromRole(role) {
        if (role === "self") return auth.id;
        if (role === "partner") return partnerId || auth.id;
        return "";
    }

    function existsInCouple(txApp, colName, oldId) {
        if (!oldId) return false;
        try {
            const r = txApp.findRecordById(colName, String(oldId));
            return r && r.getString("couple") === coupleId;
        } catch (_) {
            return false;
        }
    }

    const d = body.data;
    const idMaps = {
        pins: {},
        diaries: {},
        chore_templates: {},
        rewards: {},
        chore_logs: {},
        coupons: {},
    };
    let totalImported = 0;
    let totalSkipped = 0;

    try {
        $app.runInTransaction((txApp) => {
            // 1. 补全在一起日期（仅当当前为空时）
            if (d.couple_meta && typeof d.couple_meta === "object") {
                const freshCouple = txApp.findRecordById("couples", coupleId);
                let changed = false;
                if (!freshCouple.getString("start_date") && d.couple_meta.start_date) {
                    freshCouple.set("start_date", String(d.couple_meta.start_date));
                    changed = true;
                }
                if (changed) txApp.save(freshCouple);
            }

            // 2. 纪念日
            if (Array.isArray(d.anniversaries)) {
                const col = txApp.findCollectionByNameOrId("anniversaries");
                for (const item of d.anniversaries) {
                    if (existsInCouple(txApp, "anniversaries", item.id)) {
                        totalSkipped++;
                        continue;
                    }
                    const rec = new Record(col);
                    rec.set("couple", coupleId);
                    rec.set("title", String(item.title || "").slice(0, 60));
                    rec.set("date", String(item.date || "").slice(0, 20));
                    rec.set("is_lunar", Boolean(item.is_lunar));
                    rec.set("yearly", Boolean(item.yearly));
                    rec.set("count_mode", String(item.count_mode || "countdown").slice(0, 20));
                    rec.set("is_milestone", Boolean(item.is_milestone));
                    rec.set("pinned", Boolean(item.pinned));
                    rec.set("sort_order", Number(item.sort_order || 0));
                    txApp.save(rec);
                    totalImported++;
                }
            }

            // 3. 心情历史（按 user + date 唯一键去重）
            if (Array.isArray(d.moods)) {
                const col = txApp.findCollectionByNameOrId("moods");
                for (const item of d.moods) {
                    const targetUser = fromRole(item.user_role);
                    const dateStr = String(item.date || "").slice(0, 20);
                    if (!targetUser || !dateStr) {
                        totalSkipped++;
                        continue;
                    }
                    let dup = false;
                    try {
                        txApp.findFirstRecordByFilter(
                            "moods",
                            "user = {:uid} && date = {:dt}",
                            { uid: targetUser, dt: dateStr }
                        );
                        dup = true;
                    } catch (_) {}
                    if (dup) {
                        totalSkipped++;
                        continue;
                    }
                    const rec = new Record(col);
                    rec.set("couple", coupleId);
                    rec.set("user", targetUser);
                    rec.set("date", dateStr);
                    rec.set("mood", String(item.mood || "happy").slice(0, 24));
                    rec.set("note", String(item.note || "").slice(0, 120));
                    txApp.save(rec);
                    totalImported++;
                }
            }

            // 4. 地图足迹（先于日记导入，以便重连 diaries.pin）
            if (Array.isArray(d.pins)) {
                const col = txApp.findCollectionByNameOrId("pins");
                for (const item of d.pins) {
                    if (existsInCouple(txApp, "pins", item.id)) {
                        idMaps.pins[item.id] = item.id;
                        totalSkipped++;
                        continue;
                    }
                    const rec = new Record(col);
                    rec.set("couple", coupleId);
                    rec.set("author", fromRole(item.author_role) || auth.id);
                    rec.set("category", String(item.category || "food"));
                    rec.set("poi_id", String(item.poi_id || ""));
                    rec.set("name", String(item.name || ""));
                    rec.set("address", String(item.address || ""));
                    rec.set("lat", Number(item.lat || 0));
                    rec.set("lng", Number(item.lng || 0));
                    rec.set("adcode", String(item.adcode || ""));
                    rec.set("city_code", String(item.city_code || ""));
                    rec.set("city", String(item.city || ""));
                    rec.set("rating", Math.max(1, Math.min(5, Number(item.rating || 5))));
                    rec.set("review", String(item.review || ""));
                    rec.set("images", Array.isArray(item.images) ? item.images : []);
                    rec.set("visited_at", String(item.visited_at || ""));
                    txApp.save(rec);
                    if (item.id) idMaps.pins[item.id] = rec.id;
                    totalImported++;
                }
            }

            // 5. 日记
            if (Array.isArray(d.diaries)) {
                const col = txApp.findCollectionByNameOrId("diaries");
                for (const item of d.diaries) {
                    if (existsInCouple(txApp, "diaries", item.id)) {
                        idMaps.diaries[item.id] = item.id;
                        totalSkipped++;
                        continue;
                    }
                    const rec = new Record(col);
                    rec.set("couple", coupleId);
                    rec.set("author", fromRole(item.author_role) || auth.id);
                    rec.set("content", String(item.content || ""));
                    rec.set("mood", String(item.mood || ""));
                    rec.set("weather", String(item.weather || ""));
                    rec.set("images", Array.isArray(item.images) ? item.images : []);
                    rec.set("visibility", item.visibility === "private" ? "private" : "couple");
                    rec.set("diary_date", String(item.diary_date || ""));
                    const mappedPin = item.pin ? (idMaps.pins[item.pin] || (existsInCouple(txApp, "pins", item.pin) ? item.pin : "")) : "";
                    rec.set("pin", mappedPin);
                    rec.set("pinned", Boolean(item.pinned));
                    if (item.voice_url) {
                        rec.set("voice_url", String(item.voice_url));
                        rec.set("voice_duration", Number(item.voice_duration) || 0);
                    }
                    txApp.save(rec);
                    if (item.id) idMaps.diaries[item.id] = rec.id;
                    totalImported++;
                }
            }

            // 6. 日记评论
            if (Array.isArray(d.diary_comments)) {
                const col = txApp.findCollectionByNameOrId("diary_comments");
                for (const item of d.diary_comments) {
                    if (existsInCouple(txApp, "diary_comments", item.id)) {
                        totalSkipped++;
                        continue;
                    }
                    const parentDiary = idMaps.diaries[item.diary] || (existsInCouple(txApp, "diaries", item.diary) ? item.diary : "");
                    if (!parentDiary) {
                        totalSkipped++;
                        continue;
                    }
                    const rec = new Record(col);
                    rec.set("couple", coupleId);
                    rec.set("diary", parentDiary);
                    rec.set("author", fromRole(item.author_role) || auth.id);
                    rec.set("content", String(item.content || ""));
                    if (item.reply_to_name) {
                        rec.set("reply_to_name", String(item.reply_to_name));
                    }
                    if (Array.isArray(item.images)) {
                        rec.set("images", item.images);
                    }
                    txApp.save(rec);
                    totalImported++;
                }
            }

            // 7. 日记表情回应
            if (Array.isArray(d.diary_reactions)) {
                const col = txApp.findCollectionByNameOrId("diary_reactions");
                for (const item of d.diary_reactions) {
                    if (existsInCouple(txApp, "diary_reactions", item.id)) {
                        totalSkipped++;
                        continue;
                    }
                    const parentDiary = idMaps.diaries[item.diary] || (existsInCouple(txApp, "diaries", item.diary) ? item.diary : "");
                    if (!parentDiary) {
                        totalSkipped++;
                        continue;
                    }
                    const rec = new Record(col);
                    rec.set("couple", coupleId);
                    rec.set("diary", parentDiary);
                    rec.set("user", fromRole(item.user_role) || auth.id);
                    rec.set("emoji", String(item.emoji || "💗"));
                    txApp.save(rec);
                    totalImported++;
                }
            }

            // 7.1 恋爱清单
            if (Array.isArray(d.bucket_items)) {
                const col = txApp.findCollectionByNameOrId("bucket_items");
                for (const item of d.bucket_items) {
                    if (existsInCouple(txApp, "bucket_items", item.id)) {
                        totalSkipped++;
                        continue;
                    }
                    const rec = new Record(col);
                    rec.set("couple", coupleId);
                    rec.set("title", String(item.title || ""));
                    rec.set("description", String(item.description || ""));
                    rec.set("category", String(item.category || "romance"));
                    rec.set("icon", String(item.icon || "💕"));
                    rec.set("done", Boolean(item.done));
                    rec.set("done_at", String(item.done_at || ""));
                    rec.set("done_note", String(item.done_note || ""));
                    rec.set("done_by", fromRole(item.done_by_role));
                    rec.set("created_by", fromRole(item.created_by_role) || auth.id);
                    rec.set("images", Array.isArray(item.images) ? item.images : []);
                    txApp.save(rec);
                    totalImported++;
                }
            }

            // 8. 家务模板 -> 待办 -> 家务打卡
            if (Array.isArray(d.chore_templates)) {
                const col = txApp.findCollectionByNameOrId("chore_templates");
                for (const item of d.chore_templates) {
                    if (existsInCouple(txApp, "chore_templates", item.id)) {
                        idMaps.chore_templates[item.id] = item.id;
                        totalSkipped++;
                        continue;
                    }
                    const rec = new Record(col);
                    rec.set("couple", coupleId);
                    rec.set("name", String(item.name || ""));
                    rec.set("icon", String(item.icon || "✨"));
                    rec.set("points", Number(item.points || 10));
                    txApp.save(rec);
                    if (item.id) idMaps.chore_templates[item.id] = rec.id;
                    totalImported++;
                }
            }

            if (Array.isArray(d.todos)) {
                const col = txApp.findCollectionByNameOrId("todos");
                for (const item of d.todos) {
                    if (existsInCouple(txApp, "todos", item.id)) {
                        totalSkipped++;
                        continue;
                    }
                    const rec = new Record(col);
                    rec.set("couple", coupleId);
                    rec.set("title", String(item.title || ""));
                    rec.set("assignee", fromRole(item.assignee_role));
                    rec.set("due", String(item.due || ""));
                    rec.set("end_time", String(item.end_time || ""));
                    rec.set("done", Boolean(item.done));
                    rec.set("done_by", fromRole(item.done_by_role));
                    const tplId = item.chore_template ? (idMaps.chore_templates[item.chore_template] || (existsInCouple(txApp, "chore_templates", item.chore_template) ? item.chore_template : "")) : "";
                    rec.set("chore_template", tplId);
                    txApp.save(rec);
                    totalImported++;
                }
            }

            if (Array.isArray(d.chore_logs)) {
                const col = txApp.findCollectionByNameOrId("chore_logs");
                for (const item of d.chore_logs) {
                    if (existsInCouple(txApp, "chore_logs", item.id)) {
                        idMaps.chore_logs[item.id] = item.id;
                        totalSkipped++;
                        continue;
                    }
                    const tplId = item.template ? (idMaps.chore_templates[item.template] || (existsInCouple(txApp, "chore_templates", item.template) ? item.template : "")) : "";
                    if (!tplId) {
                        totalSkipped++;
                        continue;
                    }
                    const rec = new Record(col);
                    rec.set("couple", coupleId);
                    rec.set("user", fromRole(item.user_role) || auth.id);
                    rec.set("template", tplId);
                    rec.set("points", Number(item.points || 0));
                    rec.set("photo", String(item.photo || ""));
                    rec.set("note", String(item.note || ""));
                    rec.set("status", String(item.status || "confirmed"));
                    rec.set("bonus", Number(item.bonus || 0));
                    rec.set("confirmed_by", fromRole(item.confirmed_by_role));
                    txApp.save(rec);
                    if (item.id) idMaps.chore_logs[item.id] = rec.id;
                    totalImported++;
                }
            }

            // 9. 奖励 -> 券包 -> 积分流水
            if (Array.isArray(d.rewards)) {
                const col = txApp.findCollectionByNameOrId("rewards");
                for (const item of d.rewards) {
                    if (existsInCouple(txApp, "rewards", item.id)) {
                        idMaps.rewards[item.id] = item.id;
                        totalSkipped++;
                        continue;
                    }
                    const rec = new Record(col);
                    rec.set("couple", coupleId);
                    rec.set("name", String(item.name || ""));
                    rec.set("icon", String(item.icon || "🎁"));
                    rec.set("cost", Number(item.cost || 10));
                    rec.set("performer", fromRole(item.performer_role) || partnerId || auth.id);
                    rec.set("valid_days", Number(item.valid_days || 0));
                    rec.set("active", item.active !== false);
                    txApp.save(rec);
                    if (item.id) idMaps.rewards[item.id] = rec.id;
                    totalImported++;
                }
            }

            if (Array.isArray(d.coupons)) {
                const col = txApp.findCollectionByNameOrId("coupons");
                for (const item of d.coupons) {
                    if (existsInCouple(txApp, "coupons", item.id)) {
                        idMaps.coupons[item.id] = item.id;
                        totalSkipped++;
                        continue;
                    }
                    const rewardId = item.reward ? (idMaps.rewards[item.reward] || (existsInCouple(txApp, "rewards", item.reward) ? item.reward : "")) : "";
                    if (!rewardId) {
                        totalSkipped++;
                        continue;
                    }
                    const rec = new Record(col);
                    rec.set("couple", coupleId);
                    rec.set("owner", fromRole(item.owner_role) || auth.id);
                    rec.set("performer", fromRole(item.performer_role) || partnerId || auth.id);
                    rec.set("reward", rewardId);
                    rec.set("status", String(item.status || "unused"));
                    rec.set("expires_at", String(item.expires_at || ""));
                    rec.set("use_note", String(item.use_note || ""));
                    rec.set("reply_note", String(item.reply_note || ""));
                    rec.set("fulfilled_at", String(item.fulfilled_at || ""));
                    txApp.save(rec);
                    if (item.id) idMaps.coupons[item.id] = rec.id;
                    totalImported++;
                }
            }

            if (Array.isArray(d.points_ledger)) {
                const col = txApp.findCollectionByNameOrId("points_ledger");
                for (const item of d.points_ledger) {
                    if (existsInCouple(txApp, "points_ledger", item.id)) {
                        totalSkipped++;
                        continue;
                    }
                    const rawRef = String(item.ref_id || "");
                    const mappedRef = idMaps.chore_logs[rawRef] || idMaps.coupons[rawRef] || rawRef;
                    const rec = new Record(col);
                    rec.set("couple", coupleId);
                    rec.set("user", fromRole(item.user_role) || auth.id);
                    rec.set("delta", Number(item.delta || 0));
                    rec.set("reason", String(item.reason || ""));
                    rec.set("ref_type", String(item.ref_type || ""));
                    rec.set("ref_id", mappedRef);
                    txApp.save(rec);
                    totalImported++;
                }
            }
        });

        return e.json(200, {
            ok: true,
            total_imported: totalImported,
            total_skipped: totalSkipped,
            detail: `成功导入 ${totalImported} 条，跳过重复 ${totalSkipped} 条`,
        });
    } catch (err) {
        $app.logger().error("POST /api/backup/import failed", "error", String(err));
        return e.internalServerError("导入备份失败，请检查文件格式", null);
    }
}, $apis.requireAuth());
