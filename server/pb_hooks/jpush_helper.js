// 极光推送与伴侣查询辅助模块（由各隔离 Goja 回调通过 require(__hooks + "/jpush_helper.js") 引入）

function base64Encode(str) {
    const chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
    let out = "";
    let i = 0;
    while (i < str.length) {
        const c1 = str.charCodeAt(i++) & 0xff;
        if (i === str.length) {
            out += chars.charAt(c1 >> 2);
            out += chars.charAt((c1 & 0x3) << 4);
            out += "==";
            break;
        }
        const c2 = str.charCodeAt(i++) & 0xff;
        if (i === str.length) {
            out += chars.charAt(c1 >> 2);
            out += chars.charAt(((c1 & 0x3) << 4) | ((c2 & 0xf0) >> 4));
            out += chars.charAt((c2 & 0xf) << 2);
            out += "=";
            break;
        }
        const c3 = str.charCodeAt(i++) & 0xff;
        out += chars.charAt(c1 >> 2);
        out += chars.charAt(((c1 & 0x3) << 4) | ((c2 & 0xf0) >> 4));
        out += chars.charAt(((c2 & 0xf) << 2) | ((c3 & 0xc0) >> 6));
        out += chars.charAt(c3 & 0x3f);
    }
    return out;
}

function getUserName(app, userId) {
    if (!userId) return "TA";
    try {
        const u = app.findRecordById("users", userId);
        return u.getString("nickname") || "TA";
    } catch (_) {
        return "TA";
    }
}

function getPartnerId(app, coupleId, actorUserId) {
    if (!coupleId) return "";
    try {
        const c = app.findRecordById("couples", coupleId);
        const userA = c.getString("user_a");
        const userB = c.getString("user_b");
        if (actorUserId && userA === actorUserId) return userB || "";
        if (actorUserId && userB === actorUserId) return userA || "";
        return "";
    } catch (_) {
        return "";
    }
}

function sendToUser(app, targetUserId, title, alert, targetTab) {
    if (!targetUserId) {
        return { ok: false, reason: "missing_target_user" };
    }
    try {
        const devices = app.findRecordsByFilter(
            "push_devices",
            "user = {:uid} && enabled = true",
            "-id",
            20,
            0,
            { uid: targetUserId }
        );
        const regIds = [];
        for (const d of devices) {
            const rid = d.getString("registration_id");
            if (rid && regIds.indexOf(rid) === -1) {
                regIds.push(rid);
            }
        }
        if (regIds.length === 0) {
            return { ok: false, reason: "no_device" };
        }

        const appKey = String($os.getenv("JPUSH_APP_KEY") || "").trim();
        const masterSecret = String($os.getenv("JPUSH_MASTER_SECRET") || "").trim();
        if (!appKey || !masterSecret) {
            return { ok: false, reason: "jpush_not_configured" };
        }
        const authToken = base64Encode(appKey + ":" + masterSecret);

        const payload = {
            platform: ["android"],
            audience: {
                registration_id: regIds,
            },
            notification: {
                android: {
                    alert: alert,
                    title: title,
                    extras: {
                        target_tab: targetTab || "home",
                    },
                },
            },
            options: {
                apns_production: true,
            },
        };

        const res = $http.send({
            url: "https://api.jpush.cn/v3/push",
            method: "POST",
            headers: {
                "Authorization": "Basic " + authToken,
                "Content-Type": "application/json",
            },
            body: JSON.stringify(payload),
            timeout: 8,
        });

        if (res.statusCode >= 200 && res.statusCode < 300) {
            return { ok: true, status: res.statusCode };
        }
        return { ok: false, status: res.statusCode, raw: res.raw || "" };
    } catch (err) {
        return { ok: false, error: String(err) };
    }
}

module.exports = {
    getUserName,
    getPartnerId,
    sendToUser,
};
