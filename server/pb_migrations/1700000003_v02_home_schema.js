/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const couples = app.findCollectionByNameOrId("couples");
    const users = app.findCollectionByNameOrId("users");

    // 1. 纪念日表 anniversaries
    const anniversaries = new Collection({
        name: "anniversaries",
        type: "base",
        listRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        viewRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        createRule: '@request.auth.couple != "" && @request.body.couple = @request.auth.couple',
        updateRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        deleteRule: '@request.auth.couple != "" && couple = @request.auth.couple',
    });
    anniversaries.fields.add(new RelationField({
        name: "couple",
        collectionId: couples.id,
        maxSelect: 1,
        required: true,
    }));
    anniversaries.fields.add(new TextField({
        name: "title",
        required: true,
        max: 60,
    }));
    anniversaries.fields.add(new TextField({
        name: "date",
        required: true,
        max: 20,
    }));
    anniversaries.fields.add(new BoolField({
        name: "is_lunar",
        required: false,
    }));
    anniversaries.fields.add(new BoolField({
        name: "yearly",
        required: false,
    }));
    app.save(anniversaries);

    // 2. 每日心情打卡表 moods
    const moods = new Collection({
        name: "moods",
        type: "base",
        listRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        viewRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        createRule: '@request.auth.couple != "" && @request.body.couple = @request.auth.couple && @request.body.user = @request.auth.id',
        updateRule: '@request.auth.couple != "" && couple = @request.auth.couple && user = @request.auth.id',
        deleteRule: '@request.auth.couple != "" && couple = @request.auth.couple && user = @request.auth.id',
        indexes: [
            "CREATE UNIQUE INDEX idx_moods_user_date ON moods (user, date)",
        ],
    });
    moods.fields.add(new RelationField({
        name: "couple",
        collectionId: couples.id,
        maxSelect: 1,
        required: true,
    }));
    moods.fields.add(new RelationField({
        name: "user",
        collectionId: users.id,
        maxSelect: 1,
        required: true,
    }));
    moods.fields.add(new TextField({
        name: "date",
        required: true,
        max: 20,
    }));
    moods.fields.add(new TextField({
        name: "mood",
        required: true,
        max: 24,
    }));
    moods.fields.add(new TextField({
        name: "note",
        required: false,
        max: 120,
    }));
    app.save(moods);
}, (app) => {
    try {
        app.delete(app.findCollectionByNameOrId("moods"));
    } catch (_) {}
    try {
        app.delete(app.findCollectionByNameOrId("anniversaries"));
    } catch (_) {}
});
