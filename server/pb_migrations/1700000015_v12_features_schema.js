/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    // 1. 系统通知/公告表 announcements
    const announcements = new Collection({
        name: "announcements",
        type: "base",
        listRule: '@request.auth.id != "" && published = true',
        viewRule: '@request.auth.id != "" && published = true',
        createRule: null,
        updateRule: null,
        deleteRule: null,
    });
    announcements.fields.add(new TextField({
        name: "title",
        required: true,
        max: 120,
    }));
    announcements.fields.add(new TextField({
        name: "content",
        required: false,
        max: 5000,
    }));
    announcements.fields.add(new FileField({
        name: "image",
        required: false,
        maxSelect: 1,
        maxSize: 10485760,
        mimeTypes: ["image/jpeg", "image/png", "image/webp", "image/gif"],
    }));
    announcements.fields.add(new URLField({
        name: "image_url",
        required: false,
    }));
    announcements.fields.add(new BoolField({
        name: "published",
        required: false,
    }));
    announcements.fields.add(new AutodateField({
        name: "created",
        onCreate: true,
        onUpdate: false,
    }));
    announcements.fields.add(new AutodateField({
        name: "updated",
        onCreate: true,
        onUpdate: true,
    }));
    app.save(announcements);

    // 2. 日记评论支持图片：content 改为非必填，新增 images JSONField
    const comments = app.findCollectionByNameOrId("diary_comments");
    const contentField = comments.fields.getByName("content");
    if (contentField) {
        contentField.required = false;
    }
    if (!comments.fields.getByName("images")) {
        comments.fields.add(new JSONField({
            name: "images",
            required: false,
            maxSize: 100000,
        }));
    }
    app.save(comments);

    // 3. users.is_bot
    const users = app.findCollectionByNameOrId("users");
    if (!users.fields.getByName("is_bot")) {
        users.fields.add(new BoolField({
            name: "is_bot",
            required: false,
        }));
        app.save(users);
    }

    // 4. couples.is_bot_partner
    const couples = app.findCollectionByNameOrId("couples");
    if (!couples.fields.getByName("is_bot_partner")) {
        couples.fields.add(new BoolField({
            name: "is_bot_partner",
            required: false,
        }));
        app.save(couples);
    }
}, (app) => {
    try {
        const announcements = app.findCollectionByNameOrId("announcements");
        app.delete(announcements);
    } catch (_) {}

    try {
        const comments = app.findCollectionByNameOrId("diary_comments");
        const contentField = comments.fields.getByName("content");
        if (contentField) contentField.required = true;
        comments.fields.removeByName("images");
        app.save(comments);
    } catch (_) {}

    try {
        const users = app.findCollectionByNameOrId("users");
        users.fields.removeByName("is_bot");
        app.save(users);
    } catch (_) {}

    try {
        const couples = app.findCollectionByNameOrId("couples");
        couples.fields.removeByName("is_bot_partner");
        app.save(couples);
    } catch (_) {}
});
