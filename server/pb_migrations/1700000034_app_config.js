/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    let hasCol = false;
    try {
        hasCol = Boolean(app.findCollectionByNameOrId("app_config"));
    } catch (_) {
        hasCol = false;
    }

    if (!hasCol) {
        const col = new Collection({
            name: "app_config",
            type: "base",
            listRule: "",
            viewRule: "",
            createRule: null,
            updateRule: null,
            deleteRule: null,
        });

        col.fields.add(new TextField({
            name: "key",
            required: true,
            max: 60,
        }));
        col.fields.add(new TextField({
            name: "default_server_url",
            required: false,
            max: 300,
        }));
        col.fields.add(new TextField({
            name: "remark",
            required: false,
            max: 300,
        }));
        col.fields.add(new AutodateField({
            name: "created",
            onCreate: true,
            onUpdate: false,
        }));
        col.fields.add(new AutodateField({
            name: "updated",
            onCreate: true,
            onUpdate: true,
        }));

        app.save(col);

        const rec = new Record(col);
        rec.set("key", "default");
        rec.set("default_server_url", "");
        rec.set(
            "remark",
            "APP 全局配置：填写 default_server_url（如 https://api.example.com/）可远程切换未自定义服务器用户的默认服务器地址；留空则保持内置默认地址"
        );
        app.save(rec);
    }
}, (app) => {
    try {
        const col = app.findCollectionByNameOrId("app_config");
        app.delete(col);
    } catch (_) {}
});
