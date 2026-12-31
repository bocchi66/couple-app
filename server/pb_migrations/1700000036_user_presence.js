/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const users = app.findCollectionByNameOrId("users");
    if (!users.fields.getByName("last_active_at")) {
        users.fields.add(new DateField({
            name: "last_active_at",
            required: false,
        }));
    }

    const indexName = "idx_users_last_active_at";
    const indexes = Array.isArray(users.indexes) ? users.indexes.slice() : [];
    if (!indexes.some((idx) => String(idx).indexOf(indexName) !== -1)) {
        indexes.push(`CREATE INDEX ${indexName} ON users (last_active_at)`);
        users.indexes = indexes;
    }

    app.save(users);
}, (app) => {
    try {
        const users = app.findCollectionByNameOrId("users");
        const indexes = Array.isArray(users.indexes) ? users.indexes : [];
        users.indexes = indexes.filter((idx) => String(idx).indexOf("idx_users_last_active_at") === -1);
        users.fields.removeByName("last_active_at");
        app.save(users);
    } catch (_) {}
});
