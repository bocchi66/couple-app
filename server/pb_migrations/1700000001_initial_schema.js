/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const users = app.findCollectionByNameOrId("users");

    // 1. 先创建 couples 表，供 users.couple 关联
    const couples = new Collection({
        name: "couples",
        type: "base",
        listRule: '@request.auth.id != "" && (user_a = @request.auth.id || user_b = @request.auth.id)',
        viewRule: '@request.auth.id != "" && (user_a = @request.auth.id || user_b = @request.auth.id)',
        createRule: null,
        updateRule: null,
        deleteRule: null,
        indexes: [
            "CREATE UNIQUE INDEX idx_couples_invite_code ON couples (invite_code) WHERE invite_code != ''",
        ],
    });
    couples.fields.add(new RelationField({
        name: "user_a",
        collectionId: users.id,
        maxSelect: 1,
        required: true,
    }));
    couples.fields.add(new RelationField({
        name: "user_b",
        collectionId: users.id,
        maxSelect: 1,
        required: false,
    }));
    couples.fields.add(new TextField({
        name: "invite_code",
        required: false,
        max: 12,
    }));
    couples.fields.add(new DateField({
        name: "invite_expires",
        required: false,
    }));
    couples.fields.add(new TextField({
        name: "start_date",
        required: false,
        max: 20,
    }));
    app.save(couples);

    // 2. 扩展 users auth 表
    users.fields.add(new TextField({
        name: "nickname",
        required: false,
        max: 40,
    }));
    users.fields.add(new TextField({
        name: "avatar_key",
        required: false,
        max: 255,
    }));
    users.fields.add(new RelationField({
        name: "couple",
        collectionId: couples.id,
        maxSelect: 1,
        required: false,
    }));
    users.fields.add(new TextField({
        name: "birthday",
        required: false,
        max: 20,
    }));
    users.fields.add(new BoolField({
        name: "birthday_lunar",
        required: false,
    }));

    // 允许同 couple 的伴侣查看对方资料
    users.viewRule = 'id = @request.auth.id || (@request.auth.couple != "" && couple = @request.auth.couple)';
    users.listRule = 'id = @request.auth.id || (@request.auth.couple != "" && couple = @request.auth.couple)';
    app.save(users);

    // 3. 创建 app_versions 表（公开可读，用于 APP 内检查更新）
    const appVersions = new Collection({
        name: "app_versions",
        type: "base",
        listRule: "",
        viewRule: "",
        createRule: null,
        updateRule: null,
        deleteRule: null,
    });
    appVersions.fields.add(new NumberField({
        name: "version_code",
        required: true,
        onlyInt: true,
        min: 1,
    }));
    appVersions.fields.add(new TextField({
        name: "version_name",
        required: true,
        max: 32,
    }));
    appVersions.fields.add(new URLField({
        name: "apk_url",
        required: true,
    }));
    appVersions.fields.add(new TextField({
        name: "changelog",
        required: false,
        max: 2000,
    }));
    appVersions.fields.add(new BoolField({
        name: "force",
        required: false,
    }));
    app.save(appVersions);
}, (app) => {
    try {
        const appVersions = app.findCollectionByNameOrId("app_versions");
        app.delete(appVersions);
    } catch (_) {}

    try {
        const users = app.findCollectionByNameOrId("users");
        for (const name of ["nickname", "avatar_key", "couple", "birthday", "birthday_lunar"]) {
            users.fields.removeByName(name);
        }
        users.viewRule = "id = @request.auth.id";
        users.listRule = "id = @request.auth.id";
        app.save(users);
    } catch (_) {}

    try {
        const couples = app.findCollectionByNameOrId("couples");
        app.delete(couples);
    } catch (_) {}
});
