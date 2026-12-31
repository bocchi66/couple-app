/// <reference path="../pb_data/types.d.ts" />

// 自动清理对象存储中的孤立图片与实况视频（日记、评论、地图足迹、家务打卡、用户头像）
// 在删除或更新后，仅删除属于当前存储桶且不再被任何记录引用的文件。

// 1. 日记删除：同时收集本篇日记配图、语音及下属评论配图，待删除成功后统一清理
onRecordDelete((e) => {
    const storage = require(__hooks + "/storage_helper.js");
    let urls = storage.parseUrlArray(e.record.getString("images"));
    const voiceUrl = String(e.record.getString("voice_url") || "").trim();
    if (voiceUrl) {
        urls.push(voiceUrl);
    }

    try {
        const comments = $app.findRecordsByFilter(
            "diary_comments",
            "diary = {:did}",
            "",
            500,
            0,
            { did: e.record.id }
        ) || [];
        for (let i = 0; i < comments.length; i++) {
            const cImgs = storage.parseUrlArray(comments[i].getString("images"));
            if (cImgs.length > 0) {
                urls = urls.concat(cImgs);
            }
        }
    } catch (_) {}

    e.next();
    storage.cleanupUrls($app, urls);
}, "diaries");

onRecordAfterUpdateSuccess((e) => {
    const storage = require(__hooks + "/storage_helper.js");
    const orig = e.record.original();
    if (!orig) return;
    const removed = storage.diffRemovedUrls(
        orig.getString("images"),
        e.record.getString("images")
    );
    const oldVoice = String(orig.getString("voice_url") || "").trim();
    const newVoice = String(e.record.getString("voice_url") || "").trim();
    if (oldVoice && oldVoice !== newVoice) {
        removed.push(oldVoice);
    }
    if (removed.length > 0) {
        storage.cleanupUrls($app, removed);
    }
}, "diaries");

// 2. 日记评论删除 / 修改
onRecordAfterDeleteSuccess((e) => {
    const storage = require(__hooks + "/storage_helper.js");
    storage.cleanupUrls($app, e.record.getString("images"));
}, "diary_comments");

onRecordAfterUpdateSuccess((e) => {
    const storage = require(__hooks + "/storage_helper.js");
    const orig = e.record.original();
    if (!orig) return;
    const removed = storage.diffRemovedUrls(
        orig.getString("images"),
        e.record.getString("images")
    );
    if (removed.length > 0) {
        storage.cleanupUrls($app, removed);
    }
}, "diary_comments");

// 3. 地图足迹删除 / 修改
onRecordAfterDeleteSuccess((e) => {
    const storage = require(__hooks + "/storage_helper.js");
    storage.cleanupUrls($app, e.record.getString("images"));
}, "pins");

onRecordAfterUpdateSuccess((e) => {
    const storage = require(__hooks + "/storage_helper.js");
    const orig = e.record.original();
    if (!orig) return;
    const removed = storage.diffRemovedUrls(
        orig.getString("images"),
        e.record.getString("images")
    );
    if (removed.length > 0) {
        storage.cleanupUrls($app, removed);
    }
}, "pins");

// 4. 家务打卡删除 / 修改
onRecordAfterDeleteSuccess((e) => {
    const storage = require(__hooks + "/storage_helper.js");
    storage.cleanupUrls($app, e.record.getString("photo"));
}, "chore_logs");

onRecordAfterUpdateSuccess((e) => {
    const storage = require(__hooks + "/storage_helper.js");
    const orig = e.record.original();
    if (!orig) return;
    const removed = storage.diffRemovedUrls(
        orig.getString("photo"),
        e.record.getString("photo")
    );
    if (removed.length > 0) {
        storage.cleanupUrls($app, removed);
    }
}, "chore_logs");

// 5. 恋爱清单删除 / 修改
onRecordAfterDeleteSuccess((e) => {
    const storage = require(__hooks + "/storage_helper.js");
    storage.cleanupUrls($app, e.record.getString("images"));
}, "bucket_items");

onRecordAfterUpdateSuccess((e) => {
    const storage = require(__hooks + "/storage_helper.js");
    const orig = e.record.original();
    if (!orig) return;
    const removed = storage.diffRemovedUrls(
        orig.getString("images"),
        e.record.getString("images")
    );
    if (removed.length > 0) {
        storage.cleanupUrls($app, removed);
    }
}, "bucket_items");

// 6. 用户头像更换 / 删除（含本人与人机伴侣）
onRecordAfterDeleteSuccess((e) => {
    const storage = require(__hooks + "/storage_helper.js");
    storage.cleanupUrls($app, e.record.getString("avatar_key"));
}, "users");

onRecordAfterUpdateSuccess((e) => {
    const storage = require(__hooks + "/storage_helper.js");
    const orig = e.record.original();
    if (!orig) return;
    const removed = storage.diffRemovedUrls(
        orig.getString("avatar_key"),
        e.record.getString("avatar_key")
    );
    if (removed.length > 0) {
        storage.cleanupUrls($app, removed);
    }
}, "users");
