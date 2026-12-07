/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const couples = app.findCollectionByNameOrId("couples");
    const users = app.findCollectionByNameOrId("users");

    // 1. 创建美食/旅行地图图钉表 pins
    const pins = new Collection({
        name: "pins",
        type: "base",
        listRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        viewRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        createRule: '@request.auth.couple != "" && @request.body.couple = @request.auth.couple && @request.body.author = @request.auth.id',
        updateRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        deleteRule: '@request.auth.couple != "" && couple = @request.auth.couple',
    });
    pins.fields.add(new RelationField({
        name: "couple",
        collectionId: couples.id,
        maxSelect: 1,
        required: true,
    }));
    pins.fields.add(new RelationField({
        name: "author",
        collectionId: users.id,
        maxSelect: 1,
        required: true,
    }));
    pins.fields.add(new TextField({
        name: "category",
        required: true,
        max: 16,
    }));
    pins.fields.add(new TextField({
        name: "poi_id",
        required: false,
        max: 64,
    }));
    pins.fields.add(new TextField({
        name: "name",
        required: true,
        max: 80,
    }));
    pins.fields.add(new TextField({
        name: "address",
        required: false,
        max: 200,
    }));
    pins.fields.add(new NumberField({
        name: "lat",
        required: true,
    }));
    pins.fields.add(new NumberField({
        name: "lng",
        required: true,
    }));
    pins.fields.add(new TextField({
        name: "adcode",
        required: false,
        max: 16,
    }));
    pins.fields.add(new TextField({
        name: "city_code",
        required: false,
        max: 16,
    }));
    pins.fields.add(new TextField({
        name: "city",
        required: false,
        max: 40,
    }));
    pins.fields.add(new NumberField({
        name: "rating",
        required: false,
        onlyInt: true,
        min: 1,
        max: 5,
    }));
    pins.fields.add(new TextField({
        name: "review",
        required: false,
        max: 1000,
    }));
    pins.fields.add(new JSONField({
        name: "images",
        required: false,
        maxSize: 200000,
    }));
    pins.fields.add(new TextField({
        name: "visited_at",
        required: false,
        max: 20,
    }));
    pins.fields.add(new AutodateField({
        name: "created",
        onCreate: true,
        onUpdate: false,
    }));
    pins.fields.add(new AutodateField({
        name: "updated",
        onCreate: true,
        onUpdate: true,
    }));
    app.save(pins);

    // 2. 为 diaries 表补充 pin 关联字段
    const diaries = app.findCollectionByNameOrId("diaries");
    let hasPin = false;
    try {
        hasPin = Boolean(diaries.fields.getByName("pin"));
    } catch (_) {
        hasPin = false;
    }
    if (!hasPin) {
        diaries.fields.add(new RelationField({
            name: "pin",
            collectionId: pins.id,
            maxSelect: 1,
            required: false,
        }));
        app.save(diaries);
    }
}, (app) => {
    try {
        const diaries = app.findCollectionByNameOrId("diaries");
        diaries.fields.removeByName("pin");
        app.save(diaries);
    } catch (_) {}
    try {
        app.delete(app.findCollectionByNameOrId("pins"));
    } catch (_) {}
});
