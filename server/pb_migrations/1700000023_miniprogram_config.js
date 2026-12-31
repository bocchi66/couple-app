/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const col = new Collection({
        name: "miniprogram_config",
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
    col.fields.add(new BoolField({
        name: "show_diary",
        required: false,
    }));
    col.fields.add(new TextField({
        name: "remark",
        required: false,
        max: 200,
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
    rec.set("show_diary", false);
    rec.set("remark", "微信小程序功能开关：勾选 show_diary 显示日记功能，取消勾选则仅显示待办");
    app.save(rec);
}, (app) => {
    try {
        const col = app.findCollectionByNameOrId("miniprogram_config");
        app.delete(col);
    } catch (_) {}
});
