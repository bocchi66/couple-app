/// <reference path="../pb_data/types.d.ts" />

// 1. 登记/更新极光推送设备
routerAdd("POST", "/api/push/register", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    const body = e.requestInfo().body || {};
    const registrationId = String(body.registration_id || "").trim();
    const brand = String(body.brand || "").trim().slice(0, 40);
    const enabled = body.enabled !== false;

    if (!registrationId) {
        return e.badRequestError("registration_id 不能为空", null);
    }

    try {
        let record = null;
        try {
            record = $app.findFirstRecordByFilter(
                "push_devices",
                "registration_id = {:rid}",
                { rid: registrationId }
            );
        } catch (_) {
            record = null;
        }

        if (record) {
            record.set("user", auth.id);
            record.set("couple", auth.getString("couple") || "");
            record.set("brand", brand);
            record.set("enabled", enabled);
            $app.save(record);
        } else {
            const col = $app.findCollectionByNameOrId("push_devices");
            record = new Record(col);
            record.set("user", auth.id);
            record.set("couple", auth.getString("couple") || "");
            record.set("registration_id", registrationId);
            record.set("brand", brand);
            record.set("enabled", enabled);
            $app.save(record);
        }

        return e.json(200, {
            ok: true,
            id: record.id,
            registration_id: registrationId,
            enabled: enabled,
        });
    } catch (err) {
        $app.logger().error("POST /api/push/register failed", "error", String(err));
        return e.internalServerError("登记推送设备失败", null);
    }
}, $apis.requireAuth());

// 2. 发送测试推送到当前设备
routerAdd("POST", "/api/push/test", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    const jpush = require(__hooks + "/jpush_helper.js");
    const result = jpush.sendToUser(
        $app,
        auth.id,
        "贰 · 测试通知",
        "极光推送通道正常，可以收到对方的消息啦 💗",
        "profile"
    );

    return e.json(200, {
        ok: Boolean(result && result.ok),
        detail: result && result.ok ? "测试推送已发送" : String((result && (result.reason || result.raw || result.error)) || "发送失败"),
    });
}, $apis.requireAuth());

// 3. 首页「最近动态」聚合接口
routerAdd("GET", "/api/activity/recent", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    const coupleId = auth.getString("couple");
    if (!coupleId) {
        return e.json(200, { items: [] });
    }

    const jpush = require(__hooks + "/jpush_helper.js");
    const items = [];

    function safeSnippet(str, maxLen) {
        const s = String(str || "").replace(/\s+/g, " ").trim();
        if (s.length <= maxLen) return s;
        return s.slice(0, maxLen) + "…";
    }

    // 共享日记
    try {
        const diaries = $app.findRecordsByFilter(
            "diaries",
            "couple = {:cid} && (visibility = 'couple' || author = {:uid})",
            "-created",
            10,
            0,
            { cid: coupleId, uid: auth.id }
        );
        for (const d of diaries) {
            const actor = jpush.getUserName($app, d.getString("author"));
            const snippet = safeSnippet(d.getString("content"), 26) || "分享了一篇新日记";
            items.push({
                id: "diary_" + d.id,
                type: "diary",
                title: "写了一篇日记",
                summary: snippet,
                actor_name: actor,
                target_tab: "diary",
                created: d.getString("created"),
            });
        }
    } catch (_) {}

    // 日记评论
    try {
        const comments = $app.findRecordsByFilter(
            "diary_comments",
            "couple = {:cid}",
            "-created",
            8,
            0,
            { cid: coupleId }
        );
        for (const c of comments) {
            const actor = jpush.getUserName($app, c.getString("author"));
            items.push({
                id: "comment_" + c.id,
                type: "comment",
                title: "评论了日记",
                summary: safeSnippet(c.getString("content"), 26),
                actor_name: actor,
                target_tab: "diary",
                created: c.getString("created"),
            });
        }
    } catch (_) {}

    // 家务打卡
    try {
        const logs = $app.findRecordsByFilter(
            "chore_logs",
            "couple = {:cid}",
            "-created",
            8,
            0,
            { cid: coupleId }
        );
        for (const l of logs) {
            const actor = jpush.getUserName($app, l.getString("user"));
            let tplName = "家务";
            try {
                const tpl = $app.findRecordById("chore_templates", l.getString("template"));
                tplName = tpl.getString("name") || "家务";
            } catch (_) {}
            const status = l.getString("status");
            const actionText = status === "confirmed" || status === "auto"
                ? `完成「${tplName}」+${l.getInt("points") + l.getInt("bonus")}分`
                : `打卡了「${tplName}」（待确认）`;
            items.push({
                id: "chore_" + l.id,
                type: "chore",
                title: "家务动态",
                summary: actionText,
                actor_name: actor,
                target_tab: "house",
                created: l.getString("updated") || l.getString("created"),
            });
        }
    } catch (_) {}

    // 兑换券动态
    try {
        const coupons = $app.findRecordsByFilter(
            "coupons",
            "couple = {:cid}",
            "-updated",
            8,
            0,
            { cid: coupleId }
        );
        for (const cp of coupons) {
            let rewardName = "心愿券";
            try {
                const rw = $app.findRecordById("rewards", cp.getString("reward"));
                rewardName = rw.getString("name") || "心愿券";
            } catch (_) {}
            const owner = jpush.getUserName($app, cp.getString("owner"));
            const status = cp.getString("status");
            const summary = status === "requested"
                ? `申请使用「${rewardName}」`
                : status === "fulfilled"
                    ? `兑现了「${rewardName}」`
                    : `兑换了「${rewardName}」`;
            items.push({
                id: "coupon_" + cp.id,
                type: "coupon",
                title: "券包动态",
                summary: summary,
                actor_name: owner,
                target_tab: "house",
                created: cp.getString("updated") || cp.getString("created"),
            });
        }
    } catch (_) {}

    // 地图足迹
    try {
        const pins = $app.findRecordsByFilter(
            "pins",
            "couple = {:cid}",
            "-created",
            8,
            0,
            { cid: coupleId }
        );
        for (const p of pins) {
            const actor = jpush.getUserName($app, p.getString("author"));
            const city = p.getString("city");
            const name = p.getString("name") || "新地点";
            items.push({
                id: "pin_" + p.id,
                type: "pin",
                title: "点亮足迹",
                summary: city ? `${name} · ${city}` : name,
                actor_name: actor,
                target_tab: "map",
                created: p.getString("created"),
            });
        }
    } catch (_) {}

    // 已完成待办
    try {
        const todos = $app.findRecordsByFilter(
            "todos",
            "couple = {:cid} && done = true",
            "-updated",
            8,
            0,
            { cid: coupleId }
        );
        for (const t of todos) {
            const actor = jpush.getUserName($app, t.getString("done_by") || t.getString("assignee"));
            items.push({
                id: "todo_" + t.id,
                type: "todo",
                title: "完成了待办",
                summary: safeSnippet(t.getString("title"), 26),
                actor_name: actor,
                target_tab: "diary_todo",
                created: t.getString("updated") || t.getString("created"),
            });
        }
    } catch (_) {}

    // 达成的恋爱清单
    try {
        const buckets = $app.findRecordsByFilter(
            "bucket_items",
            "couple = {:cid} && done = true",
            "-updated",
            8,
            0,
            { cid: coupleId }
        );
        for (const b of buckets) {
            const actor = jpush.getUserName($app, b.getString("done_by") || b.getString("created_by"));
            const icon = b.getString("icon") || "🎯";
            items.push({
                id: "bucket_" + b.id,
                type: "bucket",
                title: "达成了恋爱清单",
                summary: `${icon} ${safeSnippet(b.getString("title"), 24)}`,
                actor_name: actor,
                target_tab: "diary_bucket",
                created: b.getString("updated") || b.getString("created"),
            });
        }
    } catch (_) {}

    items.sort((a, b) => String(b.created || "").localeCompare(String(a.created || "")));
    return e.json(200, { items: items.slice(0, 10) });
}, $apis.requireAuth());

// 4. 自动推送 Hook：新共享日记
onRecordAfterCreateSuccess((e) => {
    try {
        const r = e.record;
        if (r.getString("visibility") !== "couple") return;
        const jpush = require(__hooks + "/jpush_helper.js");
        const actorId = r.getString("author");
        const partnerId = jpush.getPartnerId($app, r.getString("couple"), actorId);
        if (!partnerId) return;
        const actorName = jpush.getUserName($app, actorId);
        const content = (r.getString("content") || "").trim().slice(0, 40);
        jpush.sendToUser($app, partnerId, `${actorName} 写了新日记`, content || "快去看看写了什么吧 💌", "diary");
    } catch (_) {}
}, "diaries");

// 5. 自动推送 Hook：日记评论
onRecordAfterCreateSuccess((e) => {
    try {
        const r = e.record;
        const jpush = require(__hooks + "/jpush_helper.js");
        const actorId = r.getString("author");
        const partnerId = jpush.getPartnerId($app, r.getString("couple"), actorId);
        if (!partnerId) return;
        const actorName = jpush.getUserName($app, actorId);
        const content = (r.getString("content") || "").trim().slice(0, 40);
        jpush.sendToUser($app, partnerId, `${actorName} 评论了日记`, content || "给你留了一条评论 💬", "diary");
    } catch (_) {}
}, "diary_comments");

// 6. 自动推送 Hook：日记表情回应
onRecordAfterCreateSuccess((e) => {
    try {
        const r = e.record;
        const jpush = require(__hooks + "/jpush_helper.js");
        const actorId = r.getString("user");
        const partnerId = jpush.getPartnerId($app, r.getString("couple"), actorId);
        if (!partnerId) return;
        const actorName = jpush.getUserName($app, actorId);
        const emoji = r.getString("emoji") || "💗";
        jpush.sendToUser($app, partnerId, `${actorName} 回应了日记`, `送出了一个 ${emoji}`, "diary");
    } catch (_) {}
}, "diary_reactions");

// 7. 自动推送 Hook：今日心情打卡
onRecordAfterCreateSuccess((e) => {
    try {
        const r = e.record;
        const jpush = require(__hooks + "/jpush_helper.js");
        const actorId = r.getString("user");
        const partnerId = jpush.getPartnerId($app, r.getString("couple"), actorId);
        if (!partnerId) return;
        const actorName = jpush.getUserName($app, actorId);
        const note = (r.getString("note") || "").trim();
        jpush.sendToUser($app, partnerId, `${actorName} 打卡了今日心情`, note || "去首页看看 TA 今天的心情吧 ✨", "home");
    } catch (_) {}
}, "moods");

// 8. 自动推送 Hook：新增地图足迹
onRecordAfterCreateSuccess((e) => {
    try {
        const r = e.record;
        const jpush = require(__hooks + "/jpush_helper.js");
        const actorId = r.getString("author");
        const partnerId = jpush.getPartnerId($app, r.getString("couple"), actorId);
        if (!partnerId) return;
        const actorName = jpush.getUserName($app, actorId);
        const name = r.getString("name") || "新足迹";
        const city = r.getString("city");
        jpush.sendToUser($app, partnerId, `${actorName} 点亮了新足迹`, city ? `${name} · ${city}` : name, "map");
    } catch (_) {}
}, "pins");

// 9. 自动推送 Hook：待办指派 & 完成
onRecordAfterCreateSuccess((e) => {
    try {
        const r = e.record;
        const assignee = r.getString("assignee");
        if (!assignee) return;
        const jpush = require(__hooks + "/jpush_helper.js");
        const title = r.getString("title") || "有一项新待办需要完成";
        jpush.sendToUser($app, assignee, "收到新待办提醒", title, "house");

        try {
            const wx = require(__hooks + "/wechat_helper.js");
            const now = new Date();
            const fmtDateTime = (d) =>
                `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")} ${String(d.getHours()).padStart(2, "0")}:${String(d.getMinutes()).padStart(2, "0")}`;
            const dueRaw = String(r.getString("due") || "").trim();
            const dueTime = dueRaw.length >= 10 ? `${dueRaw.slice(0, 10)} 23:59` : fmtDateTime(now);
            const partnerId = jpush.getPartnerId($app, r.getString("couple"), assignee);
            const actorName = partnerId ? jpush.getUserName($app, partnerId) : "TA";
            wx.sendTodoSubscribeMessage($app, assignee, {
                title: title,
                itemTime: fmtDateTime(now),
                dueTime: dueTime,
                userName: actorName,
                description: "收到新的待办事项提醒",
            });
        } catch (_) {}
    } catch (_) {}
}, "todos");

onRecordAfterUpdateSuccess((e) => {
    try {
        const r = e.record;
        const orig = r.original();
        if (!r.getBool("done") || (orig && orig.getBool("done"))) return;
        const jpush = require(__hooks + "/jpush_helper.js");
        const actorId = r.getString("done_by") || r.getString("assignee");
        const partnerId = jpush.getPartnerId($app, r.getString("couple"), actorId);
        if (!partnerId) return;
        const actorName = jpush.getUserName($app, actorId);
        jpush.sendToUser($app, partnerId, `${actorName} 完成了待办`, r.getString("title") || "去「家」里看看吧", "house");
    } catch (_) {}
}, "todos");

// 10. 自动推送 Hook：家务打卡 & 确认入账
onRecordAfterCreateSuccess((e) => {
    try {
        const r = e.record;
        const jpush = require(__hooks + "/jpush_helper.js");
        const actorId = r.getString("user");
        const partnerId = jpush.getPartnerId($app, r.getString("couple"), actorId);
        if (!partnerId) return;
        const actorName = jpush.getUserName($app, actorId);
        jpush.sendToUser($app, partnerId, `${actorName} 提交了家务打卡`, "等你确认并打分入账哦 ✨", "house");
    } catch (_) {}
}, "chore_logs");

onRecordAfterUpdateSuccess((e) => {
    try {
        const r = e.record;
        const orig = r.original();
        const status = r.getString("status");
        if (status !== "confirmed" || (orig && orig.getString("status") === "confirmed")) return;
        const jpush = require(__hooks + "/jpush_helper.js");
        const ownerId = r.getString("user");
        const total = r.getInt("points") + r.getInt("bonus");
        jpush.sendToUser($app, ownerId, "家务打卡已确认入账", `获得 ${total} 积分，继续加油 💗`, "house");
    } catch (_) {}
}, "chore_logs");

// 11. 自动推送 Hook：券使用申请 & 兑现/退回通知
onRecordAfterUpdateSuccess((e) => {
    try {
        const r = e.record;
        const orig = r.original();
        const status = r.getString("status");
        const prevStatus = orig ? orig.getString("status") : "";
        if (status === prevStatus) return;

        const jpush = require(__hooks + "/jpush_helper.js");
        let rewardName = "心愿券";
        try {
            const rw = $app.findRecordById("rewards", r.getString("reward"));
            rewardName = rw.getString("name") || "心愿券";
        } catch (_) {}

        if (status === "requested") {
            const ownerId = r.getString("owner");
            const targetId = r.getString("performer") || jpush.getPartnerId($app, r.getString("couple"), ownerId);
            if (!targetId) return;
            const ownerName = jpush.getUserName($app, ownerId);
            const note = (r.getString("use_note") || "").trim();
            jpush.sendToUser(
                $app,
                targetId,
                `${ownerName} 向你递出了一张「${rewardName}」`,
                note ? `备注：${note}` : "点击去「家」确认兑现或协商暂缓",
                "house"
            );
        } else if (status === "fulfilled" && prevStatus === "requested") {
            const ownerId = r.getString("owner");
            const note = (r.getString("reply_note") || "").trim();
            jpush.sendToUser(
                $app,
                ownerId,
                `「${rewardName}」已兑现 🎉`,
                note ? `对方留言：${note}` : "对方已确认完成啦",
                "house"
            );
        } else if (status === "unused" && prevStatus === "requested") {
            const ownerId = r.getString("owner");
            const note = (r.getString("reply_note") || "").trim();
            jpush.sendToUser(
                $app,
                ownerId,
                `「${rewardName}」暂缓退回`,
                note ? `对方说明：${note}` : "券已退回你的券包，下次再用吧",
                "house"
            );
        }
    } catch (_) {}
}, "coupons");

// 12. 自动推送 Hook：恋爱清单达成通知
onRecordAfterUpdateSuccess((e) => {
    try {
        const r = e.record;
        const orig = r.original();
        if (!r.getBool("done") || (orig && orig.getBool("done"))) return;
        const jpush = require(__hooks + "/jpush_helper.js");
        const actorId = r.getString("done_by") || r.getString("created_by");
        const partnerId = jpush.getPartnerId($app, r.getString("couple"), actorId);
        if (!partnerId) return;
        const actorName = jpush.getUserName($app, actorId);
        const icon = r.getString("icon") || "🎉";
        const title = r.getString("title") || "恋爱目标";
        jpush.sendToUser($app, partnerId, `${actorName} 达成了恋爱清单 🎉`, `${icon} ${title}`, "diary_bucket");
    } catch (_) {}
}, "bucket_items");

// 13. 定时任务：每天北京时间 09:00（PocketBase cron 默认按 UTC 触发，即 UTC 01:00）检查当天与明天纪念日推送双方
cronAdd("er_anniversary_remind", "0 1 * * *", () => {
    try {
        const jpush = require(__hooks + "/jpush_helper.js");
        const now = new Date();
        const tomorrow = new Date(now.getTime() + 24 * 60 * 60 * 1000);
        const fmtMd = (d) => String(d.getMonth() + 1).padStart(2, "0") + "-" + String(d.getDate()).padStart(2, "0");
        const todayMd = fmtMd(now);
        const tomorrowMd = fmtMd(tomorrow);

        const list = $app.findAllRecords("anniversaries");
        for (const a of list) {
            if (a.getBool("is_lunar")) continue;
            const rawDate = a.getString("date") || "";
            if (rawDate.length < 10) continue;
            const md = rawDate.slice(5, 10);
            let prefix = "";
            if (md === todayMd) prefix = "今天是";
            else if (md === tomorrowMd) prefix = "明天是";
            if (!prefix) continue;

            const title = a.getString("title") || "纪念日";
            const isToday = md === todayMd;
            const targetDate = isToday ? now : tomorrow;
            const dateStr = `${targetDate.getFullYear()}-${String(targetDate.getMonth() + 1).padStart(2, "0")}-${String(targetDate.getDate()).padStart(2, "0")}`;
            try {
                const couple = $app.findRecordById("couples", a.getString("couple"));
                const userA = couple.getString("user_a");
                const userB = couple.getString("user_b");
                if (userA) jpush.sendToUser($app, userA, "纪念日提醒 💝", `${prefix}「${title}」，别忘了准备小惊喜哦`, "home");
                if (userB) jpush.sendToUser($app, userB, "纪念日提醒 💝", `${prefix}「${title}」，别忘了准备小惊喜哦`, "home");

                try {
                    const wx = require(__hooks + "/wechat_helper.js");
                    const wxPayload = {
                        name: title,
                        date: dateStr,
                        tip: `${prefix}「${title}」，别忘了准备小惊喜哦`,
                        countdown: isToday ? "就是今天" : "还有 1 天",
                        lunar: "公历纪念日",
                    };
                    if (userA) wx.sendAnniversarySubscribeMessage($app, userA, wxPayload);
                    if (userB) wx.sendAnniversarySubscribeMessage($app, userB, wxPayload);
                } catch (_) {}
            } catch (_) {}
        }
    } catch (_) {}
});
