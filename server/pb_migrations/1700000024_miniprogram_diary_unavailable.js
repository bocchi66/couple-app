/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const col = app.findCollectionByNameOrId("miniprogram_config");
    if (!col.fields.getByName("diary_unavailable")) {
        col.fields.add(new BoolField({
            name: "diary_unavailable",
            required: false,
        }));
        app.save(col);
    }

    try {
        const rec = app.findFirstRecordByFilter("miniprogram_config", "key = 'default'");
        if (rec) {
            rec.set("diary_unavailable", true);
            rec.set("remark", "show_diary=控制底栏/入口是否显示日记；diary_unavailable=勾选时将diary与diary-edit内容显示为「功能暂未开放」");
            app.save(rec);
        }
    } catch (_) {}
}, (app) => {
    try {
        const col = app.findCollectionByNameOrId("miniprogram_config");
        col.fields.removeByName("diary_unavailable");
        app.save(col);
    } catch (_) {}
});
