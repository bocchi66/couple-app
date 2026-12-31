/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    // 1. app_config 新增后台可控的 trial_notice_enabled 开关
    try {
        const appConfig = app.findCollectionByNameOrId("app_config");
        if (!appConfig.fields.getByName("trial_notice_enabled")) {
            appConfig.fields.add(new BoolField({
                name: "trial_notice_enabled",
                required: false,
            }));
            app.save(appConfig);
        }
    } catch (_) {}

    // 2. users 新增已佩戴铭牌与流光样式同步字段，并兜底确保存在 created 字段
    const users = app.findCollectionByNameOrId("users");
    let usersChanged = false;
    if (!users.fields.getByName("equipped_badge")) {
        users.fields.add(new TextField({
            name: "equipped_badge",
            required: false,
            max: 60,
        }));
        usersChanged = true;
    }
    if (!users.fields.getByName("pro_badge_style")) {
        users.fields.add(new TextField({
            name: "pro_badge_style",
            required: false,
            max: 40,
        }));
        usersChanged = true;
    }
    if (!users.fields.getByName("created")) {
        users.fields.add(new AutodateField({
            name: "created",
            onCreate: true,
            onUpdate: false,
        }));
        usersChanged = true;
    }
    if (usersChanged) {
        app.save(users);
    }

    // 3. couples 新增恋爱清单自定义主题分类（双人同步）
    const couples = app.findCollectionByNameOrId("couples");
    if (!couples.fields.getByName("bucket_categories")) {
        couples.fields.add(new JSONField({
            name: "bucket_categories",
            required: false,
            maxSize: 100000,
        }));
        app.save(couples);
    }
}, (app) => {
    try {
        const appConfig = app.findCollectionByNameOrId("app_config");
        appConfig.fields.removeByName("trial_notice_enabled");
        app.save(appConfig);
    } catch (_) {}

    try {
        const users = app.findCollectionByNameOrId("users");
        users.fields.removeByName("equipped_badge");
        users.fields.removeByName("pro_badge_style");
        app.save(users);
    } catch (_) {}

    try {
        const couples = app.findCollectionByNameOrId("couples");
        couples.fields.removeByName("bucket_categories");
        app.save(couples);
    } catch (_) {}
});
