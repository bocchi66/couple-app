/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    // 1. 赞赏用户记录表 sponsors
    let hasSponsors = false;
    try {
        hasSponsors = Boolean(app.findCollectionByNameOrId("sponsors"));
    } catch (_) {
        hasSponsors = false;
    }

    if (!hasSponsors) {
        const sponsors = new Collection({
            name: "sponsors",
            type: "base",
            listRule: null,
            viewRule: null,
            createRule: null,
            updateRule: null,
            deleteRule: null,
        });
        sponsors.fields.add(new TextField({
            name: "nickname",
            required: false,
            max: 80,
        }));
        sponsors.fields.add(new DateField({
            name: "sponsor_date",
            required: false,
        }));
        sponsors.fields.add(new TextField({
            name: "order_no",
            required: false,
            max: 120,
        }));
        sponsors.fields.add(new NumberField({
            name: "amount",
            required: false,
            min: 0,
        }));
        sponsors.fields.add(new EmailField({
            name: "email",
            required: true,
        }));
        sponsors.fields.add(new TextField({
            name: "note",
            required: false,
            max: 500,
        }));
        sponsors.fields.add(new AutodateField({
            name: "created",
            onCreate: true,
            onUpdate: false,
        }));
        sponsors.fields.add(new AutodateField({
            name: "updated",
            onCreate: true,
            onUpdate: true,
        }));
        app.save(sponsors);
    }

    // 2. users.is_pro 标记字段（根据 sponsors 表自动同步，方便后台筛选未赞赏过期用户）
    const users = app.findCollectionByNameOrId("users");
    if (!users.fields.getByName("is_pro")) {
        users.fields.add(new BoolField({
            name: "is_pro",
            required: false,
        }));
        app.save(users);
    }
}, (app) => {
    try {
        const sponsors = app.findCollectionByNameOrId("sponsors");
        app.delete(sponsors);
    } catch (_) {}

    try {
        const users = app.findCollectionByNameOrId("users");
        users.fields.removeByName("is_pro");
        app.save(users);
    } catch (_) {}
});
