/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const users = app.findCollectionByNameOrId("users");
    const couples = app.findCollectionByNameOrId("couples");

    // 1. 推送设备表 push_devices
    const pushDevices = new Collection({
        name: "push_devices",
        type: "base",
        listRule: '@request.auth.id != "" && user = @request.auth.id',
        viewRule: '@request.auth.id != "" && user = @request.auth.id',
        createRule: '@request.auth.id != "" && @request.body.user = @request.auth.id',
        updateRule: '@request.auth.id != "" && user = @request.auth.id',
        deleteRule: '@request.auth.id != "" && user = @request.auth.id',
        indexes: [
            "CREATE UNIQUE INDEX idx_push_devices_reg ON push_devices (registration_id)",
        ],
    });
    pushDevices.fields.add(new RelationField({
        name: "user",
        collectionId: users.id,
        maxSelect: 1,
        required: true,
    }));
    pushDevices.fields.add(new RelationField({
        name: "couple",
        collectionId: couples.id,
        maxSelect: 1,
        required: false,
    }));
    pushDevices.fields.add(new TextField({
        name: "registration_id",
        required: true,
        max: 128,
    }));
    pushDevices.fields.add(new TextField({
        name: "brand",
        required: false,
        max: 40,
    }));
    pushDevices.fields.add(new BoolField({
        name: "enabled",
        required: false,
    }));
    app.save(pushDevices);

    // 2. 确保 app_versions 公开可读，便于客户端检查更新
    try {
        const appVersions = app.findCollectionByNameOrId("app_versions");
        appVersions.listRule = "";
        appVersions.viewRule = "";
        app.save(appVersions);
    } catch (_) {}
}, (app) => {
    try {
        app.delete(app.findCollectionByNameOrId("push_devices"));
    } catch (_) {}
});
