/// <reference path="../pb_data/types.d.ts" />

// 全局请求活跃被动追踪（覆盖新旧客户端与小程序，仅对普通真实用户节流写入 last_active_at）
routerUse((e) => {
    const res = e.next();
    try {
        if (e.auth) {
            const helper = require(__hooks + "/presence_helper.js");
            helper.touchUserActivity($app, e.auth, 45000);
        }
    } catch (_) {}
    return res;
});

// 防止普通客户端自行篡改 users.last_active_at
onRecordUpdateRequest((e) => {
    if (!e.hasSuperuserAuth()) {
        const orig = e.record.original();
        if (orig) {
            e.record.set("last_active_at", orig.getString("last_active_at"));
        }
    }
    return e.next();
}, "users");

// POST /api/presence/heartbeat
// 客户端前台心跳接口（约每 60 秒上报一次，服务端按 25 秒最小间隔节流）
routerAdd("POST", "/api/presence/heartbeat", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }
    const helper = require(__hooks + "/presence_helper.js");
    helper.touchUserActivity($app, auth, 25000);
    return e.json(200, {
        ok: true,
        server_time: helper.toPbUtcString(Date.now()),
    });
}, $apis.requireAuth());

// GET /api/admin/online-stats?window=5
// 仅管理员可查看：返回在线人数、DAU、总用户数、今日新增及已配对情侣统计（自动排除人机账号）
routerAdd("GET", "/api/admin/online-stats", (e) => {
    const q = (e.requestInfo && e.requestInfo().query) || {};
    const parsedWindow = parseInt(String(q.window || "5"), 10);
    const windowMinutes = Number.isFinite(parsedWindow)
        ? Math.min(60, Math.max(1, parsedWindow))
        : 5;

    const helper = require(__hooks + "/presence_helper.js");
    const nowMs = Date.now();
    const cutoffUtc = helper.toPbUtcString(nowMs - windowMinutes * 60 * 1000);
    const todayStartUtc = helper.getBeijingDayStartUtcString(nowMs);

    try {
        const onlineUsers = helper.queryCount(
            $app,
            "SELECT COUNT(*) AS total FROM users WHERE COALESCE(is_bot, 0) = 0 AND last_active_at != '' AND last_active_at >= {:cutoff}",
            { cutoff: cutoffUtc }
        );
        const dauToday = helper.queryCount(
            $app,
            "SELECT COUNT(*) AS total FROM users WHERE COALESCE(is_bot, 0) = 0 AND last_active_at != '' AND last_active_at >= {:todayStart}",
            { todayStart: todayStartUtc }
        );
        const totalUsers = helper.queryCount(
            $app,
            "SELECT COUNT(*) AS total FROM users WHERE COALESCE(is_bot, 0) = 0"
        );
        const newUsersToday = helper.queryCount(
            $app,
            "SELECT COUNT(*) AS total FROM users WHERE COALESCE(is_bot, 0) = 0 AND created >= {:todayStart}",
            { todayStart: todayStartUtc }
        );
        const pairedCouples = helper.queryCount(
            $app,
            "SELECT COUNT(*) AS total FROM couples WHERE user_a != '' AND user_b != '' AND COALESCE(is_bot_partner, 0) = 0"
        );
        const botCouples = helper.queryCount(
            $app,
            "SELECT COUNT(*) AS total FROM couples WHERE user_a != '' AND user_b != '' AND COALESCE(is_bot_partner, 0) = 1"
        );

        return e.json(200, {
            online_users: onlineUsers,
            dau_today: dauToday,
            total_users: totalUsers,
            new_users_today: newUsersToday,
            paired_couples: pairedCouples,
            bot_couples: botCouples,
            window_minutes: windowMinutes,
            server_time: helper.toPbUtcString(nowMs),
        });
    } catch (err) {
        $app.logger().error("GET /api/admin/online-stats failed", "error", String(err));
        return e.internalServerError("获取在线统计失败", null);
    }
}, $apis.requireSuperuserAuth());
