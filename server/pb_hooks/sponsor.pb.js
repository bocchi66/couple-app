/// <reference path="../pb_data/types.d.ts" />

// 赞助记录表变更时，自动规范邮箱格式与自定义铭牌文案，并同步 users.is_pro / users.badge_text

onRecordCreate((e) => {
    const helper = require(__hooks + "/sponsor_helper.js");
    const normalized = helper.normalizeEmail(e.record.getString("email"));
    if (normalized) {
        e.record.set("email", normalized);
    }
    e.record.set("badge_text", String(e.record.getString("badge_text") || "").trim());
    e.next();
}, "sponsors");

onRecordUpdate((e) => {
    const helper = require(__hooks + "/sponsor_helper.js");
    const normalized = helper.normalizeEmail(e.record.getString("email"));
    if (normalized) {
        e.record.set("email", normalized);
    }
    e.record.set("badge_text", String(e.record.getString("badge_text") || "").trim());
    e.next();
}, "sponsors");

onRecordAfterCreateSuccess((e) => {
    const helper = require(__hooks + "/sponsor_helper.js");
    try {
        helper.syncUserProByEmail($app, e.record.getString("email"));
    } catch (err) {
        $app.logger().warn("sponsor afterCreate syncUserPro failed", "error", String(err));
    }
}, "sponsors");

onRecordAfterUpdateSuccess((e) => {
    const helper = require(__hooks + "/sponsor_helper.js");
    try {
        const orig = e.record.original();
        const oldEmail = orig ? orig.getString("email") : "";
        const oldBadge = orig ? String(orig.getString("badge_text") || "").trim() : "";
        const newEmail = e.record.getString("email");
        if (oldEmail && helper.normalizeEmail(oldEmail) !== helper.normalizeEmail(newEmail)) {
            helper.syncUserProByEmail($app, oldEmail, oldBadge);
        }
        helper.syncUserProByEmail($app, newEmail, oldBadge);
    } catch (err) {
        $app.logger().warn("sponsor afterUpdate syncUserPro failed", "error", String(err));
    }
}, "sponsors");

onRecordAfterDeleteSuccess((e) => {
    const helper = require(__hooks + "/sponsor_helper.js");
    try {
        const oldBadge = String(e.record.getString("badge_text") || "").trim();
        helper.syncUserProByEmail($app, e.record.getString("email"), oldBadge);
    } catch (err) {
        $app.logger().warn("sponsor afterDelete syncUserPro failed", "error", String(err));
    }
}, "sponsors");

// 新用户注册后若邮箱已在 sponsors 名单中，自动同步 is_pro 与 badge_text
onRecordAfterCreateSuccess((e) => {
    const helper = require(__hooks + "/sponsor_helper.js");
    try {
        helper.syncUserProByEmail($app, e.record.getString("email"));
    } catch (err) {
        $app.logger().warn("users afterCreate syncUserPro failed", "error", String(err));
    }
}, "users");

// 防止普通客户端绕过接口自行修改 users.is_pro 与 users.badge_text
onRecordUpdateRequest((e) => {
    if (!e.hasSuperuserAuth()) {
        const orig = e.record.original();
        if (orig) {
            e.record.set("is_pro", orig.getBool("is_pro"));
            e.record.set("badge_text", orig.getString("badge_text"));
        }
    }
    return e.next();
}, "users");
