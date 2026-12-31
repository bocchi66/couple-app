/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    // 1. sponsors.badge_text（可选自定义铭牌内容，留空默认显示 PRO）
    const sponsors = app.findCollectionByNameOrId("sponsors");
    if (!sponsors.fields.getByName("badge_text")) {
        sponsors.fields.add(new TextField({
            name: "badge_text",
            required: false,
            max: 24,
        }));
        app.save(sponsors);
    }

    // 2. users.badge_text（自动从 sponsors 同步，也可直接在后台给特定用户单独配置）
    const users = app.findCollectionByNameOrId("users");
    if (!users.fields.getByName("badge_text")) {
        users.fields.add(new TextField({
            name: "badge_text",
            required: false,
            max: 24,
        }));
        app.save(users);
    }
}, (app) => {
    try {
        const sponsors = app.findCollectionByNameOrId("sponsors");
        sponsors.fields.removeByName("badge_text");
        app.save(sponsors);
    } catch (_) {}

    try {
        const users = app.findCollectionByNameOrId("users");
        users.fields.removeByName("badge_text");
        app.save(users);
    } catch (_) {}
});
