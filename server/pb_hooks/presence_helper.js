/// <reference path="../pb_data/types.d.ts" />

function toPbUtcString(ms) {
    return new Date(ms).toISOString().replace("T", " ");
}

function getBeijingDayStartUtcString(nowMs) {
    const offsetMs = 8 * 60 * 60 * 1000;
    const bj = new Date(nowMs + offsetMs);
    const midnightUtcMs = Date.UTC(
        bj.getUTCFullYear(),
        bj.getUTCMonth(),
        bj.getUTCDate(),
        0,
        0,
        0,
        0
    ) - offsetMs;
    return toPbUtcString(midnightUtcMs);
}

function touchUserActivity(app, authRecord, minIntervalMs) {
    try {
        if (!authRecord || !authRecord.collection() || authRecord.collection().name !== "users") {
            return false;
        }
        if (authRecord.getBool("is_bot")) {
            return false;
        }

        const nowMs = Date.now();
        const interval = typeof minIntervalMs === "number" && minIntervalMs > 0 ? minIntervalMs : 45000;
        const key = "presence_last_touch:" + authRecord.id;
        const lastTouched = Number(app.store().get(key) || 0);
        if (lastTouched > 0 && nowMs - lastTouched < interval) {
            return false;
        }

        app.store().set(key, nowMs);
        app.db()
            .newQuery("UPDATE users SET last_active_at = {:ts} WHERE id = {:id}")
            .bind({ ts: toPbUtcString(nowMs), id: authRecord.id })
            .execute();
        return true;
    } catch (err) {
        try {
            app.logger().warn("touchUserActivity failed", "error", String(err));
        } catch (_) {}
        return false;
    }
}

function queryCount(app, sql, params) {
    const row = new DynamicModel({ total: 0 });
    const q = app.db().newQuery(sql);
    if (params) {
        q.bind(params);
    }
    q.one(row);
    return Number(row.total || 0);
}

module.exports = {
    toPbUtcString,
    getBeijingDayStartUtcString,
    touchUserActivity,
    queryCount,
};
