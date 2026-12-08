/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const couples = app.findCollectionByNameOrId("couples");
    const users = app.findCollectionByNameOrId("users");

    const userLocations = new Collection({
        name: "user_locations",
        type: "base",
        listRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        viewRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        createRule: '@request.auth.couple != "" && @request.body.couple = @request.auth.couple && @request.body.user = @request.auth.id',
        updateRule: '@request.auth.couple != "" && couple = @request.auth.couple && user = @request.auth.id',
        deleteRule: '@request.auth.couple != "" && couple = @request.auth.couple && user = @request.auth.id',
        indexes: [
            "CREATE UNIQUE INDEX idx_user_locations_user ON user_locations (user)",
        ],
    });

    userLocations.fields.add(new RelationField({
        name: "couple",
        collectionId: couples.id,
        maxSelect: 1,
        required: true,
    }));
    userLocations.fields.add(new RelationField({
        name: "user",
        collectionId: users.id,
        maxSelect: 1,
        required: true,
    }));
    userLocations.fields.add(new NumberField({
        name: "lat",
        required: false,
    }));
    userLocations.fields.add(new NumberField({
        name: "lng",
        required: false,
    }));
    userLocations.fields.add(new TextField({
        name: "city",
        required: false,
        max: 60,
    }));
    userLocations.fields.add(new TextField({
        name: "address",
        required: false,
        max: 200,
    }));
    userLocations.fields.add(new BoolField({
        name: "sharing",
        required: false,
    }));
    userLocations.fields.add(new TextField({
        name: "updated_at",
        required: false,
        max: 40,
    }));

    app.save(userLocations);
}, (app) => {
    try {
        app.delete(app.findCollectionByNameOrId("user_locations"));
    } catch (_) {}
});
