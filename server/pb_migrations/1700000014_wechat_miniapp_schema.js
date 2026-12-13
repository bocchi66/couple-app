/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const users = app.findCollectionByNameOrId("users");

    let hasWxOpenid = false;
    try {
        hasWxOpenid = Boolean(users.fields.getByName("wx_openid"));
    } catch (_) {
        hasWxOpenid = false;
    }

    if (!hasWxOpenid) {
        users.fields.add(new TextField({
            name: "wx_openid",
            required: false,
            max: 64,
        }));
    }

    const indexName = "idx_users_wx_openid";
    const indexes = Array.isArray(users.indexes) ? users.indexes.slice() : [];
    if (!indexes.some((idx) => String(idx).indexOf(indexName) !== -1)) {
        indexes.push(`CREATE UNIQUE INDEX ${indexName} ON users (wx_openid) WHERE wx_openid != ''`);
        users.indexes = indexes;
    }

    app.save(users);
}, (app) => {
    try {
        const users = app.findCollectionByNameOrId("users");
        const indexes = Array.isArray(users.indexes) ? users.indexes : [];
        users.indexes = indexes.filter((idx) => String(idx).indexOf("idx_users_wx_openid") === -1);
        users.fields.removeByName("wx_openid");
        app.save(users);
    } catch (_) {}
});
