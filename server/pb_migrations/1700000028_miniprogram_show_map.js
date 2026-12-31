/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const col = app.findCollectionByNameOrId("miniprogram_config");
    if (!col.fields.getByName("show_map")) {
        col.fields.add(new BoolField({
            name: "show_map",
            required: false,
        }));
        app.save(col);
    }

    try {
        const rec = app.findFirstRecordByFilter("miniprogram_config", "key = 'default'");
        if (rec) {
            rec.set("show_map", false);
            rec.set("remark", "show_diary=控制底栏/入口是否显示日记；diary_unavailable=勾选时diary/diary-edit显示功能暂未开放；show_partner_card=勾选时「我的」页显示伴侣关系卡片；show_friend_pairing=勾选时关联页显示微信好友快捷关联；show_solo_pairing=勾选时关联页显示单人体验模式卡片（关闭时显示一键开始使用）；show_map=勾选时显示地图页面与足迹入口");
            app.save(rec);
        }
    } catch (_) {}
}, (app) => {
    try {
        const col = app.findCollectionByNameOrId("miniprogram_config");
        col.fields.removeByName("show_map");
        app.save(col);
    } catch (_) {}
});
