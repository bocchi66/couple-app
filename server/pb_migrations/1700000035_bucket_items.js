/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    let hasCol = false;
    try {
        hasCol = Boolean(app.findCollectionByNameOrId("bucket_items"));
    } catch (_) {
        hasCol = false;
    }
    if (hasCol) return;

    const couples = app.findCollectionByNameOrId("couples");
    const users = app.findCollectionByNameOrId("users");

    const col = new Collection({
        name: "bucket_items",
        type: "base",
        listRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        viewRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        createRule: '@request.auth.couple != "" && @request.body.couple = @request.auth.couple',
        updateRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        deleteRule: '@request.auth.couple != "" && couple = @request.auth.couple',
    });

    col.fields.add(new RelationField({
        name: "couple",
        collectionId: couples.id,
        maxSelect: 1,
        required: true,
    }));
    col.fields.add(new TextField({
        name: "title",
        required: true,
        max: 120,
    }));
    col.fields.add(new TextField({
        name: "description",
        required: false,
        max: 500,
    }));
    col.fields.add(new TextField({
        name: "category",
        required: false,
        max: 32,
    }));
    col.fields.add(new TextField({
        name: "icon",
        required: false,
        max: 16,
    }));
    col.fields.add(new BoolField({
        name: "done",
        required: false,
    }));
    col.fields.add(new TextField({
        name: "done_at",
        required: false,
        max: 20,
    }));
    col.fields.add(new TextField({
        name: "done_note",
        required: false,
        max: 1000,
    }));
    col.fields.add(new RelationField({
        name: "done_by",
        collectionId: users.id,
        maxSelect: 1,
        required: false,
    }));
    col.fields.add(new JSONField({
        name: "images",
        required: false,
        maxSize: 200000,
    }));
    col.fields.add(new RelationField({
        name: "created_by",
        collectionId: users.id,
        maxSelect: 1,
        required: false,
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
}, (app) => {
    try {
        const col = app.findCollectionByNameOrId("bucket_items");
        app.delete(col);
    } catch (_) {}
});
