/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const col = app.findCollectionByNameOrId("miniprogram_config");
    const fields = ["show_album", "show_sponsor", "show_home", "show_house"];
    let changed = false;
    for (let i = 0; i < fields.length; i++) {
        const name = fields[i];
        if (!col.fields.getByName(name)) {
            col.fields.add(new BoolField({
                name: name,
                required: false,
            }));
            changed = true;
        }
    }
    if (changed) {
        app.save(col);
    }

    try {
        const rec = app.findFirstRecordByFilter("miniprogram_config", "key = 'default'");
        if (rec) {
            for (let i = 0; i < fields.length; i++) {
                rec.set(fields[i], false);
            }
            rec.set("remark", "show_diary=控制底栏/入口是否显示日记；diary_unavailable=勾选时diary/diary-edit显示功能暂未开放；show_partner_card=勾选时「我的」页显示伴侣关系卡片；show_friend_pairing=勾选时关联页显示微信好友快捷关联；show_solo_pairing=勾选时关联页显示单人体验模式卡片（关闭时显示一键开始使用）；show_map=勾选时显示地图页面与足迹入口；show_album=勾选时显示我们的相册入口；show_sponsor=勾选时显示支持作者入口；show_home=勾选时显示首页Tab；show_house=勾选时显示家Tab");
            app.save(rec);
        }
    } catch (_) {}
}, (app) => {
    try {
        const col = app.findCollectionByNameOrId("miniprogram_config");
        const fields = ["show_album", "show_sponsor", "show_home", "show_house"];
        for (let i = 0; i < fields.length; i++) {
            col.fields.removeByName(fields[i]);
        }
        app.save(col);
    } catch (_) {}
});
