/// <reference path="../pb_data/types.d.ts" />

// 1. 微信小程序一键登录（通过 wx.login code 换取 openid，未注册时静默建号）
routerAdd("POST", "/api/wechat/login", (e) => {
    const body = e.requestInfo().body || {};
    const code = String(body.code || "").trim();
    const nicknameInput = String(body.nickname || "").trim().slice(0, 40);

    if (!code) {
        return e.badRequestError("缺少微信登录 code", null);
    }

    const wx = require(__hooks + "/wechat_helper.js");
    const session = wx.jscode2session(code);
    if (!session.ok) {
        if (session.reason === "wechat_not_configured") {
            return e.json(503, {
                code: 503,
                message: "服务端尚未配置微信小程序 WX_APP_ID / WX_APP_SECRET",
            });
        }
        return e.badRequestError(session.errmsg || "微信登录凭证校验失败", null);
    }

    const openid = session.openid;
    let user = null;
    let isNewUser = false;

    try {
        user = $app.findFirstRecordByFilter("users", "wx_openid = {:openid}", { openid: openid });
    } catch (_) {
        user = null;
    }

    try {
        if (!user) {
            isNewUser = true;
            const usersCol = $app.findCollectionByNameOrId("users");
            const newUser = new Record(usersCol);
            const openidHash = $security.md5(openid).slice(0, 16);
            newUser.set("email", `wx_${openidHash}@wx.local`);
            newUser.set("nickname", nicknameInput || "微信用户");
            newUser.set("wx_openid", openid);
            newUser.set("emailVisibility", false);
            newUser.set("verified", true);
            newUser.setPassword($security.randomString(32));
            $app.save(newUser);
            user = newUser;
        }

        const token = user.newAuthToken();
        const serialized = wx.serializeUser(user);

        return e.json(200, {
            token: token,
            record: serialized,
            is_new_user: isNewUser,
            is_wx_placeholder_email: serialized.is_wx_placeholder_email,
        });
    } catch (err) {
        $app.logger().error("POST /api/wechat/login failed", "error", String(err));
        return e.internalServerError("微信登录失败，请稍后重试", null);
    }
});

// 2. 绑定/关联邮箱账号
// - mode = "merge_existing": 未配对时将当前微信关联到已有 Android 邮箱账号并删除临时占位账号
// - mode = "set_email": 为当前微信账号绑定正式邮箱与密码（需 6 位邮箱验证码）
routerAdd("POST", "/api/wechat/bind-email", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    const wx = require(__hooks + "/wechat_helper.js");
    const body = e.requestInfo().body || {};
    const mode = String(body.mode || "").trim();
    const email = String(body.email || "").trim().toLowerCase();

    if (!email || email.indexOf("@") === -1) {
        return e.badRequestError("请输入有效的邮箱地址", null);
    }

    if (mode === "merge_existing") {
        const password = String(body.password || "");
        if (!password) {
            return e.badRequestError("请输入已有账号的密码", null);
        }

        const currentOpenid = auth.getString("wx_openid");
        if (!currentOpenid) {
            return e.badRequestError("当前账号未绑定微信，无法执行关联", null);
        }
        if (auth.getString("couple")) {
            return e.badRequestError("当前账号已绑定伴侣，请先解绑后再关联已有邮箱账号", null);
        }

        let targetUser = null;
        try {
            targetUser = $app.findAuthRecordByEmail("users", email);
        } catch (_) {
            targetUser = null;
        }
        if (!targetUser || !targetUser.validatePassword(password)) {
            return e.badRequestError("邮箱或密码错误", null);
        }
        if (targetUser.id === auth.id) {
            return e.badRequestError("目标邮箱已经是当前账号", null);
        }
        const existingTargetOpenid = targetUser.getString("wx_openid");
        if (existingTargetOpenid && existingTargetOpenid !== currentOpenid) {
            return e.badRequestError("该邮箱账号已绑定其他微信号", null);
        }

        try {
            let freshTarget = null;
            $app.runInTransaction((txApp) => {
                const tempUser = txApp.findRecordById("users", auth.id);
                tempUser.set("wx_openid", "");
                txApp.save(tempUser);

                freshTarget = txApp.findRecordById("users", targetUser.id);
                freshTarget.set("wx_openid", currentOpenid);
                txApp.save(freshTarget);

                txApp.delete(tempUser);
            });

            const serialized = wx.serializeUser(freshTarget);
            return e.json(200, {
                ok: true,
                merged: true,
                token: freshTarget.newAuthToken(),
                record: serialized,
                message: "已关联已有邮箱账号",
            });
        } catch (err) {
            $app.logger().error("POST /api/wechat/bind-email merge_existing failed", "error", String(err));
            return e.internalServerError("关联已有账号失败，请稍后重试", null);
        }
    } else if (mode === "set_email") {
        const password = String(body.password || "");
        const passwordConfirm = String(body.passwordConfirm || "");
        const code = String(body.code || "").trim();

        if (password.length < 8) {
            return e.badRequestError("密码长度至少需要 8 位", null);
        }
        if (password !== passwordConfirm) {
            return e.badRequestError("两次输入的密码不一致", null);
        }
        if (!/^\d{6}$/.test(code)) {
            return e.badRequestError("请输入 6 位邮箱验证码", null);
        }
        if (wx.isWxPlaceholderEmail(email)) {
            return e.badRequestError("请使用真实邮箱地址", null);
        }

        try {
            const occupied = $app.findAuthRecordByEmail("users", email);
            if (occupied && occupied.id !== auth.id) {
                return e.badRequestError("该邮箱已被其他账号使用", null);
            }
        } catch (_) {}

        let codeRecord = null;
        try {
            const list = $app.findRecordsByFilter(
                "email_codes",
                "email = {:email} && purpose = 'bind_email' && code = {:code} && used = false",
                "-expires_at",
                1,
                0,
                { email: email, code: code }
            );
            if (list.length > 0) {
                codeRecord = list[0];
            }
        } catch (err) {
            $app.logger().error("bind_email email_codes lookup failed", "error", String(err));
        }

        if (!codeRecord) {
            return e.badRequestError("验证码错误或已失效", null);
        }
        const expiresMs = new Date(codeRecord.getString("expires_at")).getTime();
        if (isNaN(expiresMs) || expiresMs <= Date.now()) {
            return e.badRequestError("验证码已过期，请重新获取", null);
        }

        try {
            let freshUser = null;
            $app.runInTransaction((txApp) => {
                codeRecord.set("used", true);
                txApp.save(codeRecord);

                freshUser = txApp.findRecordById("users", auth.id);
                freshUser.set("email", email);
                freshUser.set("emailVisibility", true);
                freshUser.set("verified", true);
                freshUser.setPassword(password);
                txApp.save(freshUser);
            });

            const serialized = wx.serializeUser(freshUser);
            return e.json(200, {
                ok: true,
                merged: false,
                token: freshUser.newAuthToken(),
                record: serialized,
                message: "邮箱与密码已绑定",
            });
        } catch (err) {
            $app.logger().error("POST /api/wechat/bind-email set_email failed", "error", String(err));
            return e.internalServerError("绑定邮箱失败，请稍后重试", null);
        }
    }

    return e.badRequestError("不支持的绑定模式（可选：merge_existing / set_email）", null);
}, $apis.requireAuth());

// 2.5 解除微信绑定（仅限已绑定正式邮箱的账号）
routerAdd("POST", "/api/wechat/unbind-wechat", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    const wx = require(__hooks + "/wechat_helper.js");
    const openid = auth.getString("wx_openid");
    if (!openid) {
        return e.badRequestError("当前账号尚未绑定微信", null);
    }

    const email = auth.getString("email");
    if (wx.isWxPlaceholderEmail(email)) {
        return e.badRequestError("请先绑定正式邮箱后再解绑微信，以免无法登录", null);
    }

    try {
        const freshUser = $app.findRecordById("users", auth.id);
        freshUser.set("wx_openid", "");
        $app.save(freshUser);

        return e.json(200, {
            ok: true,
            record: wx.serializeUser(freshUser),
            message: "已解除微信绑定",
        });
    } catch (err) {
        $app.logger().error("POST /api/wechat/unbind-wechat failed", "error", String(err));
        return e.internalServerError("解除微信绑定失败，请稍后重试", null);
    }
}, $apis.requireAuth());

// 3. 高德地图 POI 搜索代理
routerAdd("GET", "/api/wechat/poi-search", (e) => {
    const wx = require(__hooks + "/wechat_helper.js");
    const q = e.requestInfo().query || {};
    const result = wx.searchAmapPoi({
        keywords: q.keywords || "",
        city: q.city || "",
        location: q.location || "",
        page: q.page || 1,
        pageSize: q.page_size || 15,
    });

    if (!result.ok) {
        return e.json(result.status || 502, {
            code: result.status || 502,
            message: result.message || "POI 搜索失败",
        });
    }

    return e.json(200, {
        items: result.items,
        count: result.count,
    });
}, $apis.requireAuth());

// 4. 微信内容安全文本检测（msgSecCheck v2）
routerAdd("POST", "/api/wechat/msg-sec-check", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    const wx = require(__hooks + "/wechat_helper.js");
    const body = e.requestInfo().body || {};
    const content = String(body.content || "");
    const scene = Number(body.scene) || 2;
    const result = wx.msgSecCheck($app, auth.getString("wx_openid"), content, scene);

    return e.json(200, {
        ok: true,
        passed: Boolean(result.passed),
        skipped: Boolean(result.skipped),
        label: result.label || 100,
    });
}, $apis.requireAuth());

// 4.5 获取小程序公开功能开关（免登录可调用，用于控制未登录/审核期入口）
routerAdd("GET", "/api/wechat/public-config", (e) => {
    const wx = require(__hooks + "/wechat_helper.js");
    const cfg = wx.readMiniprogramConfig($app);
    return e.json(200, {
        show_diary: cfg.show_diary,
        diary_unavailable: cfg.diary_unavailable,
        show_partner_card: cfg.show_partner_card,
        show_friend_pairing: cfg.show_friend_pairing,
        show_solo_pairing: cfg.show_solo_pairing,
        show_map: cfg.show_map,
        show_album: cfg.show_album,
        show_sponsor: cfg.show_sponsor,
        show_home: cfg.show_home,
        show_house: cfg.show_house,
    });
});

// 5. 获取小程序前端所需配置（订阅消息模板 ID 等）
routerAdd("GET", "/api/wechat/config", (e) => {
    const wx = require(__hooks + "/wechat_helper.js");
    const cfg = wx.readMiniprogramConfig($app);
    return e.json(200, {
        show_diary: cfg.show_diary,
        diary_unavailable: cfg.diary_unavailable,
        show_partner_card: cfg.show_partner_card,
        show_friend_pairing: cfg.show_friend_pairing,
        show_solo_pairing: cfg.show_solo_pairing,
        show_map: cfg.show_map,
        show_album: cfg.show_album,
        show_sponsor: cfg.show_sponsor,
        show_home: cfg.show_home,
        show_house: cfg.show_house,
        subscribe_templates: {
            todo: wx.env("WX_SUBSCRIBE_TODO_TPL_ID"),
            anniversary: wx.env("WX_SUBSCRIBE_ANNIVERSARY_TPL_ID"),
        },
    });
}, $apis.requireAuth());

// 6. 日记与日记评论写入前服务端内容安全校验（防止绕过前端直调集合接口）
onRecordCreateRequest((e) => {
    const wx = require(__hooks + "/wechat_helper.js");
    const content = e.record.getString("content");
    const mood = e.record.getString("mood");
    const weather = e.record.getString("weather");
    const textToCheck = [content, mood, weather].filter(Boolean).join(" ").trim();
    if (textToCheck) {
        const openid = e.auth ? e.auth.getString("wx_openid") : "";
        const res = wx.msgSecCheck($app, openid, textToCheck, 2);
        if (!res.passed) {
            return e.badRequestError("内容包含违法违规或敏感信息，请修改后再发布", null);
        }
    }
    return e.next();
}, "diaries");

onRecordUpdateRequest((e) => {
    const wx = require(__hooks + "/wechat_helper.js");
    const content = e.record.getString("content");
    const mood = e.record.getString("mood");
    const weather = e.record.getString("weather");
    const textToCheck = [content, mood, weather].filter(Boolean).join(" ").trim();
    if (textToCheck) {
        const openid = e.auth ? e.auth.getString("wx_openid") : "";
        const res = wx.msgSecCheck($app, openid, textToCheck, 2);
        if (!res.passed) {
            return e.badRequestError("内容包含违法违规或敏感信息，请修改后再发布", null);
        }
    }
    return e.next();
}, "diaries");

onRecordCreateRequest((e) => {
    const wx = require(__hooks + "/wechat_helper.js");
    const content = e.record.getString("content").trim();
    if (content) {
        const openid = e.auth ? e.auth.getString("wx_openid") : "";
        const res = wx.msgSecCheck($app, openid, content, 2);
        if (!res.passed) {
            return e.badRequestError("评论内容包含违法违规或敏感信息，请修改后再发送", null);
        }
    }
    return e.next();
}, "diary_comments");
