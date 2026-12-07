/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    function hasField(collection, name) {
        try {
            return Boolean(collection.fields.getByName(name));
        } catch (_) {
            return false;
        }
    }

    const users = app.findCollectionByNameOrId("users");

    // 1. 补齐 couples 缺失字段与索引
    const couples = app.findCollectionByNameOrId("couples");
    let couplesChanged = false;

    if (!hasField(couples, "user_a")) {
        couples.fields.add(new RelationField({
            name: "user_a",
            collectionId: users.id,
            maxSelect: 1,
            required: false,
        }));
        couplesChanged = true;
    }
    if (!hasField(couples, "user_b")) {
        couples.fields.add(new RelationField({
            name: "user_b",
            collectionId: users.id,
            maxSelect: 1,
            required: false,
        }));
        couplesChanged = true;
    }
    if (!hasField(couples, "invite_code")) {
        couples.fields.add(new TextField({
            name: "invite_code",
            required: false,
            max: 12,
        }));
        couplesChanged = true;
    }
    if (!hasField(couples, "invite_expires")) {
        couples.fields.add(new DateField({
            name: "invite_expires",
            required: false,
        }));
        couplesChanged = true;
    }
    if (!hasField(couples, "start_date")) {
        couples.fields.add(new TextField({
            name: "start_date",
            required: false,
            max: 20,
        }));
        couplesChanged = true;
    }

    const targetIndex = "CREATE UNIQUE INDEX idx_couples_invite_code ON couples (invite_code) WHERE invite_code != ''";
    const existingIndexes = couples.indexes || [];
    if (!existingIndexes.some((idx) => String(idx).includes("idx_couples_invite_code"))) {
        couples.indexes = [...existingIndexes, targetIndex];
        couplesChanged = true;
    }

    if (couplesChanged) {
        app.save(couples);
    }

    // 2. 清理之前因字段缺失产生的空 couples 记录，并重置对应用户的 couple 引用
    const allCouples = app.findAllRecords("couples");
    const brokenIds = new Set();
    for (const c of allCouples) {
        if (!c.getString("user_a")) {
            brokenIds.add(c.id);
        }
    }
    if (brokenIds.size > 0) {
        const allUsers = app.findAllRecords("users");
        for (const u of allUsers) {
            if (brokenIds.has(u.getString("couple"))) {
                u.set("couple", "");
                app.save(u);
            }
        }
        for (const c of allCouples) {
            if (brokenIds.has(c.id)) {
                app.delete(c);
            }
        }
    }

    // 3. 补齐 app_versions 缺失字段
    const appVersions = app.findCollectionByNameOrId("app_versions");
    let versionsChanged = false;

    if (!hasField(appVersions, "version_code")) {
        appVersions.fields.add(new NumberField({
            name: "version_code",
            required: true,
            onlyInt: true,
            min: 1,
        }));
        versionsChanged = true;
    }
    if (!hasField(appVersions, "version_name")) {
        appVersions.fields.add(new TextField({
            name: "version_name",
            required: true,
            max: 32,
        }));
        versionsChanged = true;
    }
    if (!hasField(appVersions, "apk_url")) {
        appVersions.fields.add(new URLField({
            name: "apk_url",
            required: true,
        }));
        versionsChanged = true;
    }
    if (!hasField(appVersions, "changelog")) {
        appVersions.fields.add(new TextField({
            name: "changelog",
            required: false,
            max: 2000,
        }));
        versionsChanged = true;
    }
    if (!hasField(appVersions, "force")) {
        appVersions.fields.add(new BoolField({
            name: "force",
            required: false,
        }));
        versionsChanged = true;
    }

    if (versionsChanged) {
        app.save(appVersions);
    }
}, (app) => {
    // 修复迁移无需回滚结构
});
