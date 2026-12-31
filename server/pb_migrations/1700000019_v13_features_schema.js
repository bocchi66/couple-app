/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    // 1. announcements 新增置顶（pinned）和多图（images）字段，保留原 image / image_url 以兼容旧版客户端与小程序
    const announcements = app.findCollectionByNameOrId("announcements");
    if (!announcements.fields.getByName("pinned")) {
        announcements.fields.add(new BoolField({
            name: "pinned",
            required: false,
        }));
    }
    if (!announcements.fields.getByName("images")) {
        announcements.fields.add(new FileField({
            name: "images",
            required: false,
            maxSelect: 9,
            maxSize: 10485760,
            mimeTypes: ["image/jpeg", "image/png", "image/webp", "image/gif"],
        }));
    }
    app.save(announcements);

    // 2. diaries 新增置顶（pinned）字段
    const diaries = app.findCollectionByNameOrId("diaries");
    if (!diaries.fields.getByName("pinned")) {
        diaries.fields.add(new BoolField({
            name: "pinned",
            required: false,
        }));
        app.save(diaries);
    }
}, (app) => {
    try {
        const announcements = app.findCollectionByNameOrId("announcements");
        announcements.fields.removeByName("pinned");
        announcements.fields.removeByName("images");
        app.save(announcements);
    } catch (_) {}

    try {
        const diaries = app.findCollectionByNameOrId("diaries");
        diaries.fields.removeByName("pinned");
        app.save(diaries);
    } catch (_) {}
});
