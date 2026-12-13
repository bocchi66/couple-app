/// <reference path="../pb_data/types.d.ts" />

// 1. 发送邮箱验证码（支持注册 register 与修改密码 change_password）
routerAdd("POST", "/api/auth/send-code", (e) => {
    const body = e.requestInfo().body || {};
    const purpose = String(body.purpose || "").trim();

    let targetEmail = "";
    if (purpose === "change_password") {
        if (!e.auth) {
            return e.unauthorizedError("请先登录", null);
        }
        targetEmail = e.auth.getString("email").trim().toLowerCase();
    } else if (purpose === "register" || purpose === "bind_email") {
        if (purpose === "bind_email" && !e.auth) {
            return e.unauthorizedError("请先登录", null);
        }
        targetEmail = String(body.email || "").trim().toLowerCase();
        if (!targetEmail || targetEmail.indexOf("@") === -1) {
            return e.badRequestError("请输入有效的邮箱地址", null);
        }
        try {
            $app.findAuthRecordByEmail("users", targetEmail);
            return e.badRequestError("该邮箱已被注册", null);
        } catch (_) {}
    } else {
        return e.badRequestError("不支持的验证类型", null);
    }

    if (!targetEmail) {
        return e.badRequestError("未找到可用邮箱地址", null);
    }

    try {
        const recent = $app.findRecordsByFilter(
            "email_codes",
            "email = {:email} && purpose = {:purpose}",
            "-expires_at",
            1,
            0,
            { email: targetEmail, purpose: purpose }
        );
        if (recent.length > 0) {
            const lastSentMs = new Date(recent[0].getString("expires_at")).getTime() - 10 * 60 * 1000;
            if (!isNaN(lastSentMs) && Date.now() - lastSentMs < 60 * 1000) {
                return e.badRequestError("发送过于频繁，请 60 秒后再试", null);
            }
        }
    } catch (err) {
        $app.logger().error("email_codes rate-limit query failed", "error", String(err));
    }

    const code = String(Math.floor(100000 + Math.random() * 900000));
    const expiresAt = new Date(Date.now() + 10 * 60 * 1000).toISOString();

    try {
        const col = $app.findCollectionByNameOrId("email_codes");
        const record = new Record(col);
        record.set("email", targetEmail);
        record.set("purpose", purpose);
        record.set("code", code);
        record.set("expires_at", expiresAt);
        record.set("used", false);
        $app.save(record);

        const subject = purpose === "register"
            ? "「贰」注册邮箱验证码"
            : purpose === "bind_email"
                ? "「我们俩」绑定邮箱验证码"
                : "「贰」修改密码验证码";
        const msg = new MailerMessage({
            from: {
                address: $app.settings().meta.senderAddress,
                name: $app.settings().meta.senderName || "贰",
            },
            to: [{ address: targetEmail }],
            subject: subject,
            html: `<p>你好，你的邮箱验证码为：<strong style="font-size:20px;letter-spacing:4px;">${code}</strong></p><p>验证码 10 分钟内有效，请勿泄露给他人。</p>`,
        });
        $app.newMailClient().send(msg);

        return e.json(200, {
            ok: true,
            message: "验证码已发送至邮箱",
        });
    } catch (err) {
        $app.logger().error("POST /api/auth/send-code failed", "error", String(err));
        return e.internalServerError("发送验证码失败，请检查邮件服务配置", null);
    }
});

// 2. 校验邮箱验证码并完成注册
routerAdd("POST", "/api/auth/register-with-code", (e) => {
    const body = e.requestInfo().body || {};
    const email = String(body.email || "").trim().toLowerCase();
    const password = String(body.password || "");
    const passwordConfirm = String(body.passwordConfirm || "");
    const nickname = String(body.nickname || "").trim();
    const code = String(body.code || "").trim();

    if (!email || email.indexOf("@") === -1) {
        return e.badRequestError("请输入有效的邮箱地址", null);
    }
    if (!nickname) {
        return e.badRequestError("请填写你的昵称", null);
    }
    if (password.length < 8) {
        return e.badRequestError("密码长度至少需要 8 位", null);
    }
    if (password !== passwordConfirm) {
        return e.badRequestError("两次输入的密码不一致", null);
    }
    if (!/^\d{6}$/.test(code)) {
        return e.badRequestError("请输入 6 位邮箱验证码", null);
    }

    try {
        $app.findAuthRecordByEmail("users", email);
        return e.badRequestError("该邮箱已被注册", null);
    } catch (_) {}

    let codeRecord = null;
    try {
        const list = $app.findRecordsByFilter(
            "email_codes",
            "email = {:email} && purpose = 'register' && code = {:code} && used = false",
            "-expires_at",
            1,
            0,
            { email: email, code: code }
        );
        if (list.length > 0) {
            codeRecord = list[0];
        }
    } catch (err) {
        $app.logger().error("register email_codes lookup failed", "error", String(err));
    }

    if (!codeRecord) {
        return e.badRequestError("验证码错误或已失效", null);
    }
    const expiresMs = new Date(codeRecord.getString("expires_at")).getTime();
    if (isNaN(expiresMs) || expiresMs <= Date.now()) {
        return e.badRequestError("验证码已过期，请重新获取", null);
    }

    try {
        $app.runInTransaction((txApp) => {
            codeRecord.set("used", true);
            txApp.save(codeRecord);

            const usersCol = txApp.findCollectionByNameOrId("users");
            const user = new Record(usersCol);
            user.set("email", email);
            user.set("nickname", nickname);
            user.set("emailVisibility", true);
            user.set("verified", true);
            user.setPassword(password);
            txApp.save(user);
        });

        return e.json(200, {
            ok: true,
            message: "注册成功",
        });
    } catch (err) {
        $app.logger().error("POST /api/auth/register-with-code failed", "error", String(err));
        return e.internalServerError("注册失败，请稍后重试", null);
    }
});

// 3. 校验邮箱验证码并修改密码（需已登录）
routerAdd("POST", "/api/auth/change-password-with-code", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    const body = e.requestInfo().body || {};
    const code = String(body.code || "").trim();
    const newPassword = String(body.new_password || "");
    const newPasswordConfirm = String(body.new_password_confirm || "");

    if (!/^\d{6}$/.test(code)) {
        return e.badRequestError("请输入 6 位邮箱验证码", null);
    }
    if (newPassword.length < 8) {
        return e.badRequestError("新密码长度至少需要 8 位", null);
    }
    if (newPassword !== newPasswordConfirm) {
        return e.badRequestError("两次输入的新密码不一致", null);
    }

    const targetEmail = auth.getString("email").trim().toLowerCase();
    let codeRecord = null;
    try {
        const list = $app.findRecordsByFilter(
            "email_codes",
            "email = {:email} && purpose = 'change_password' && code = {:code} && used = false",
            "-expires_at",
            1,
            0,
            { email: targetEmail, code: code }
        );
        if (list.length > 0) {
            codeRecord = list[0];
        }
    } catch (err) {
        $app.logger().error("change_password email_codes lookup failed", "error", String(err));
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
            freshUser.setPassword(newPassword);
            txApp.save(freshUser);
        });

        const freshToken = freshUser ? freshUser.newAuthToken() : "";
        return e.json(200, {
            ok: true,
            token: freshToken,
            message: "密码已修改",
        });
    } catch (err) {
        $app.logger().error("POST /api/auth/change-password-with-code failed", "error", String(err));
        return e.internalServerError("修改密码失败，请稍后重试", null);
    }
}, $apis.requireAuth());
