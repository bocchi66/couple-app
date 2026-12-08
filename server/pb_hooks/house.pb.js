/// <reference path="../pb_data/types.d.ts" />

// POST /api/chore/confirm
// 伴侣确认或驳回家务打卡（事务内结算积分流水）
routerAdd("POST", "/api/chore/confirm", (e) => {
    const auth = e.auth;
    if (!auth) return e.unauthorizedError("请先登录", null);

    const body = e.requestInfo().body || {};
    const logId = String(body.log_id || "").trim();
    const action = String(body.action || "confirm").trim().toLowerCase();
    const rawBonus = parseInt(body.bonus, 10);
    const bonus = Number.isNaN(rawBonus) ? 0 : Math.max(0, Math.min(50, rawBonus));

    if (!logId) return e.badRequestError("缺少打卡记录 ID", null);
    if (action !== "confirm" && action !== "reject") {
        return e.badRequestError("无效的操作类型", null);
    }

    const myCouple = auth.getString("couple");
    if (!myCouple) return e.badRequestError("尚未绑定伴侣", null);

    let errMsg = "";
    let totalPoints = 0;

    try {
        $app.runInTransaction((txApp) => {
            const log = txApp.findRecordById("chore_logs", logId);
            if (log.getString("couple") !== myCouple) {
                errMsg = "无权操作该记录";
                throw new Error(errMsg);
            }
            if (log.getString("user") === auth.id) {
                errMsg = "不能自己确认自己的打卡";
                throw new Error(errMsg);
            }
            if (log.getString("status") !== "pending") {
                errMsg = "该打卡已处理过";
                throw new Error(errMsg);
            }

            if (action === "reject") {
                log.set("status", "rejected");
                log.set("bonus", 0);
                log.set("confirmed_by", auth.id);
                txApp.save(log);
                return;
            }

            const basePoints = log.getInt("points");
            totalPoints = basePoints + bonus;
            log.set("status", "confirmed");
            log.set("bonus", bonus);
            log.set("confirmed_by", auth.id);
            txApp.save(log);

            const ledgerCol = txApp.findCollectionByNameOrId("points_ledger");
            const entry = new Record(ledgerCol);
            entry.set("couple", myCouple);
            entry.set("user", log.getString("user"));
            entry.set("delta", totalPoints);
            const bonusText = bonus > 0 ? `（含额外夸夸 +${bonus}）` : "";
            entry.set("reason", `家务「${log.getString("template_name")}」已确认${bonusText}`);
            entry.set("ref_type", "chore_log");
            entry.set("ref_id", log.id);
            txApp.save(entry);
        });
    } catch (err) {
        return e.badRequestError(errMsg || "确认失败，请稍后重试", null);
    }

    return e.json(200, {
        status: action === "reject" ? "rejected" : "confirmed",
        points_awarded: totalPoints,
    });
}, $apis.requireAuth());

// POST /api/chore/withdraw
// 撤回本人发起且尚处于待确认状态的家务打卡
routerAdd("POST", "/api/chore/withdraw", (e) => {
    const auth = e.auth;
    if (!auth) return e.unauthorizedError("请先登录", null);

    const body = e.requestInfo().body || {};
    const logId = String(body.log_id || "").trim();
    if (!logId) return e.badRequestError("缺少打卡记录 ID", null);

    const myCouple = auth.getString("couple");
    if (!myCouple) return e.badRequestError("尚未绑定伴侣", null);

    let errMsg = "";
    try {
        $app.runInTransaction((txApp) => {
            const log = txApp.findRecordById("chore_logs", logId);
            if (log.getString("couple") !== myCouple) {
                errMsg = "无权操作该记录";
                throw new Error(errMsg);
            }
            if (log.getString("user") !== auth.id) {
                errMsg = "只能撤回自己发起的打卡";
                throw new Error(errMsg);
            }
            if (log.getString("status") !== "pending") {
                errMsg = "仅待确认的打卡可撤回";
                throw new Error(errMsg);
            }
            txApp.delete(log);
        });
    } catch (err) {
        return e.badRequestError(errMsg || "撤回失败，请稍后重试", null);
    }

    return e.json(200, {
        ok: true,
        id: logId,
    });
}, $apis.requireAuth());

// POST /api/reward/redeem
// 使用积分兑换奖励，在事务中校验余额、扣分并生成券
routerAdd("POST", "/api/reward/redeem", (e) => {
    const auth = e.auth;
    if (!auth) return e.unauthorizedError("请先登录", null);

    const body = e.requestInfo().body || {};
    const rewardId = String(body.reward_id || "").trim();
    if (!rewardId) return e.badRequestError("请选择要兑换的奖励", null);

    const myCouple = auth.getString("couple");
    if (!myCouple) return e.badRequestError("尚未绑定伴侣", null);

    let errMsg = "";
    let couponPayload = null;
    let newBalance = 0;

    try {
        $app.runInTransaction((txApp) => {
            const reward = txApp.findRecordById("rewards", rewardId);
            if (reward.getString("couple") !== myCouple) {
                errMsg = "无权兑换该奖励";
                throw new Error(errMsg);
            }
            if (!reward.getBool("active")) {
                errMsg = "该奖励已下架";
                throw new Error(errMsg);
            }

            const cost = reward.getInt("cost");
            const entries = txApp.findRecordsByFilter(
                "points_ledger",
                "couple = {:couple} && user = {:user}",
                "",
                0,
                0,
                { couple: myCouple, user: auth.id }
            );
            let balance = 0;
            for (const item of entries) {
                balance += item.getInt("delta");
            }
            if (balance < cost) {
                errMsg = `积分不足（当前 ${balance} 分，需要 ${cost} 分）`;
                throw new Error(errMsg);
            }

            const validDays = reward.getInt("valid_days");
            const expiresAt = validDays > 0
                ? new Date(Date.now() + validDays * 24 * 60 * 60 * 1000).toISOString()
                : "";

            const couponsCol = txApp.findCollectionByNameOrId("coupons");
            const coupon = new Record(couponsCol);
            coupon.set("couple", myCouple);
            coupon.set("owner", auth.id);
            coupon.set("performer", reward.getString("performer"));
            coupon.set("reward", reward.id);
            coupon.set("reward_name", reward.getString("name"));
            coupon.set("reward_icon", reward.getString("icon"));
            coupon.set("cost", cost);
            coupon.set("status", "unused");
            coupon.set("expires_at", expiresAt);
            txApp.save(coupon);

            const ledgerCol = txApp.findCollectionByNameOrId("points_ledger");
            const ledger = new Record(ledgerCol);
            ledger.set("couple", myCouple);
            ledger.set("user", auth.id);
            ledger.set("delta", -cost);
            ledger.set("reason", `兑换「${reward.getString("name")}」`);
            ledger.set("ref_type", "coupon");
            ledger.set("ref_id", coupon.id);
            txApp.save(ledger);

            newBalance = balance - cost;
            couponPayload = {
                id: coupon.id,
                reward_name: coupon.getString("reward_name"),
                status: "unused",
                expires_at: expiresAt,
            };
        });
    } catch (err) {
        return e.badRequestError(errMsg || "兑换失败，请稍后重试", null);
    }

    return e.json(200, {
        coupon: couponPayload,
        balance: newBalance,
    });
}, $apis.requireAuth());

// POST /api/coupon/use
// 持有者发起使用券
routerAdd("POST", "/api/coupon/use", (e) => {
    const auth = e.auth;
    if (!auth) return e.unauthorizedError("请先登录", null);

    const body = e.requestInfo().body || {};
    const couponId = String(body.coupon_id || "").trim();
    const useNote = String(body.use_note || "").trim().slice(0, 120);
    if (!couponId) return e.badRequestError("缺少券 ID", null);

    let errMsg = "";
    try {
        $app.runInTransaction((txApp) => {
            const coupon = txApp.findRecordById("coupons", couponId);
            if (coupon.getString("owner") !== auth.id) {
                errMsg = "只能使用自己的券";
                throw new Error(errMsg);
            }
            if (coupon.getString("status") !== "unused") {
                errMsg = "该券当前不可使用";
                throw new Error(errMsg);
            }
            const exp = coupon.getString("expires_at");
            if (exp) {
                const expMs = Date.parse(exp.replace(" ", "T"));
                if (!Number.isNaN(expMs) && expMs < Date.now()) {
                    coupon.set("status", "expired");
                    txApp.save(coupon);
                    errMsg = "该券已过期";
                    throw new Error(errMsg);
                }
            }
            coupon.set("status", "requested");
            coupon.set("use_note", useNote);
            coupon.set("reply_note", "");
            txApp.save(coupon);
        });
    } catch (err) {
        return e.badRequestError(errMsg || "发起使用失败", null);
    }

    return e.json(200, { status: "requested" });
}, $apis.requireAuth());

// POST /api/coupon/cancel
// 持有者撤回使用请求
routerAdd("POST", "/api/coupon/cancel", (e) => {
    const auth = e.auth;
    if (!auth) return e.unauthorizedError("请先登录", null);

    const body = e.requestInfo().body || {};
    const couponId = String(body.coupon_id || "").trim();
    if (!couponId) return e.badRequestError("缺少券 ID", null);

    let errMsg = "";
    try {
        $app.runInTransaction((txApp) => {
            const coupon = txApp.findRecordById("coupons", couponId);
            if (coupon.getString("owner") !== auth.id) {
                errMsg = "只能撤回自己的券";
                throw new Error(errMsg);
            }
            if (coupon.getString("status") !== "requested") {
                errMsg = "当前状态不可撤回";
                throw new Error(errMsg);
            }
            coupon.set("status", "unused");
            coupon.set("use_note", "");
            txApp.save(coupon);
        });
    } catch (err) {
        return e.badRequestError(errMsg || "撤回失败", null);
    }

    return e.json(200, { status: "unused" });
}, $apis.requireAuth());

// POST /api/coupon/fulfill
// 伴侣确认已兑现或暂缓退回
routerAdd("POST", "/api/coupon/fulfill", (e) => {
    const auth = e.auth;
    if (!auth) return e.unauthorizedError("请先登录", null);

    const body = e.requestInfo().body || {};
    const couponId = String(body.coupon_id || "").trim();
    const action = String(body.action || "fulfill").trim().toLowerCase();
    const replyNote = String(body.reply_note || "").trim().slice(0, 120);

    if (!couponId) return e.badRequestError("缺少券 ID", null);
    if (action !== "fulfill" && action !== "return") {
        return e.badRequestError("无效的操作类型", null);
    }

    const myCouple = auth.getString("couple");
    let errMsg = "";
    let nextStatus = "fulfilled";

    try {
        $app.runInTransaction((txApp) => {
            const coupon = txApp.findRecordById("coupons", couponId);
            if (coupon.getString("couple") !== myCouple) {
                errMsg = "无权操作该券";
                throw new Error(errMsg);
            }
            if (coupon.getString("owner") === auth.id) {
                errMsg = "不能自己给自己确认兑现";
                throw new Error(errMsg);
            }
            if (coupon.getString("status") !== "requested") {
                errMsg = "对方尚未发起使用该券";
                throw new Error(errMsg);
            }
            if (action === "return") {
                nextStatus = "unused";
                coupon.set("status", "unused");
                coupon.set("reply_note", replyNote);
            } else {
                nextStatus = "fulfilled";
                coupon.set("status", "fulfilled");
                coupon.set("reply_note", replyNote);
                coupon.set("fulfilled_at", new Date().toISOString());
            }
            txApp.save(coupon);
        });
    } catch (err) {
        return e.badRequestError(errMsg || "操作失败", null);
    }

    return e.json(200, { status: nextStatus });
}, $apis.requireAuth());

// 每 10 分钟检查超过 24 小时未确认的打卡并自动入账
cronAdd("er_chore_auto_confirm", "*/10 * * * *", () => {
    const cutoffMs = Date.now() - 24 * 60 * 60 * 1000;
    let pendingList = [];
    try {
        pendingList = $app.findRecordsByFilter("chore_logs", "status = 'pending'", "created", 100, 0);
    } catch (_) {
        return;
    }

    for (const item of pendingList) {
        const createdMs = Date.parse(String(item.getString("created")).replace(" ", "T"));
        if (Number.isNaN(createdMs) || createdMs > cutoffMs) continue;

        try {
            $app.runInTransaction((txApp) => {
                const log = txApp.findRecordById("chore_logs", item.id);
                if (log.getString("status") !== "pending") return;

                const pts = log.getInt("points");
                log.set("status", "auto");
                txApp.save(log);

                const ledgerCol = txApp.findCollectionByNameOrId("points_ledger");
                const entry = new Record(ledgerCol);
                entry.set("couple", log.getString("couple"));
                entry.set("user", log.getString("user"));
                entry.set("delta", pts);
                entry.set("reason", `家务「${log.getString("template_name")}」满 24 小时自动入账`);
                entry.set("ref_type", "chore_log");
                entry.set("ref_id", log.id);
                txApp.save(entry);
            });
        } catch (err) {
            $app.logger().error("er_chore_auto_confirm failed", "id", item.id, "error", String(err));
        }
    }
});

// 每天 00:05 清理过期未使用的券
cronAdd("er_coupon_expire", "5 0 * * *", () => {
    let unusedList = [];
    try {
        unusedList = $app.findRecordsByFilter("coupons", "status = 'unused' && expires_at != ''", "", 200, 0);
    } catch (_) {
        return;
    }

    const nowMs = Date.now();
    for (const item of unusedList) {
        const expMs = Date.parse(String(item.getString("expires_at")).replace(" ", "T"));
        if (!Number.isNaN(expMs) && expMs < nowMs) {
            try {
                item.set("status", "expired");
                $app.save(item);
            } catch (_) {}
        }
    }
});
