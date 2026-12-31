/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    // 扩展 sponsors.badge_text 和 users.badge_text 长度至 200，支持逗号/换行分隔多个自定义铭牌
    const targets = ["sponsors", "users"];
    for (let i = 0; i < targets.length; i++) {
        const col = app.findCollectionByNameOrId(targets[i]);
        const field = col.fields.getByName("badge_text");
        if (!field) {
            col.fields.add(new TextField({
                name: "badge_text",
                required: false,
                max: 200,
            }));
        } else {
            field.max = 200;
        }
        app.save(col);
    }
}, (app) => {
    const targets = ["sponsors", "users"];
    for (let i = 0; i < targets.length; i++) {
        try {
            const col = app.findCollectionByNameOrId(targets[i]);
            const field = col.fields.getByName("badge_text");
            if (field) {
                field.max = 24;
                app.save(col);
            }
        } catch (_) {}
    }
});
