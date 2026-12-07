/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const couples = app.findCollectionByNameOrId("couples");
    const users = app.findCollectionByNameOrId("users");

    // 1. 日记表 diaries
    const diaries = new Collection({
        name: "diaries",
        type: "base",
        listRule: '@request.auth.couple != "" && couple = @request.auth.couple && (visibility = "couple" || author = @request.auth.id)',
        viewRule: '@request.auth.couple != "" && couple = @request.auth.couple && (visibility = "couple" || author = @request.auth.id)',
        createRule: '@request.auth.couple != "" && @request.body.couple = @request.auth.couple && @request.body.author = @request.auth.id',
        updateRule: '@request.auth.couple != "" && couple = @request.auth.couple && author = @request.auth.id',
        deleteRule: '@request.auth.couple != "" && couple = @request.auth.couple && author = @request.auth.id',
    });
    diaries.fields.add(new RelationField({
        name: "couple",
        collectionId: couples.id,
        maxSelect: 1,
        required: true,
    }));
    diaries.fields.add(new RelationField({
        name: "author",
        collectionId: users.id,
        maxSelect: 1,
        required: true,
    }));
    diaries.fields.add(new TextField({
        name: "content",
        required: false,
        max: 5000,
    }));
    diaries.fields.add(new TextField({
        name: "mood",
        required: false,
        max: 24,
    }));
    diaries.fields.add(new TextField({
        name: "weather",
        required: false,
        max: 32,
    }));
    diaries.fields.add(new JSONField({
        name: "images",
        required: false,
        maxSize: 200000,
    }));
    diaries.fields.add(new TextField({
        name: "visibility",
        required: true,
        max: 16,
    }));
    diaries.fields.add(new TextField({
        name: "diary_date",
        required: false,
        max: 20,
    }));
    diaries.fields.add(new AutodateField({
        name: "created",
        onCreate: true,
        onUpdate: false,
    }));
    diaries.fields.add(new AutodateField({
        name: "updated",
        onCreate: true,
        onUpdate: true,
    }));
    app.save(diaries);

    // 2. 日记评论表 diary_comments
    const comments = new Collection({
        name: "diary_comments",
        type: "base",
        listRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        viewRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        createRule: '@request.auth.couple != "" && @request.body.couple = @request.auth.couple && @request.body.author = @request.auth.id',
        updateRule: null,
        deleteRule: '@request.auth.couple != "" && couple = @request.auth.couple && author = @request.auth.id',
    });
    comments.fields.add(new RelationField({
        name: "couple",
        collectionId: couples.id,
        maxSelect: 1,
        required: true,
    }));
    comments.fields.add(new RelationField({
        name: "diary",
        collectionId: diaries.id,
        maxSelect: 1,
        required: true,
        cascadeDelete: true,
    }));
    comments.fields.add(new RelationField({
        name: "author",
        collectionId: users.id,
        maxSelect: 1,
        required: true,
    }));
    comments.fields.add(new TextField({
        name: "content",
        required: true,
        max: 500,
    }));
    comments.fields.add(new AutodateField({
        name: "created",
        onCreate: true,
        onUpdate: false,
    }));
    app.save(comments);

    // 3. 日记表情回应表 diary_reactions
    const reactions = new Collection({
        name: "diary_reactions",
        type: "base",
        listRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        viewRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        createRule: '@request.auth.couple != "" && @request.body.couple = @request.auth.couple && @request.body.user = @request.auth.id',
        updateRule: null,
        deleteRule: '@request.auth.couple != "" && couple = @request.auth.couple && user = @request.auth.id',
        indexes: [
            "CREATE UNIQUE INDEX idx_diary_reactions_unique ON diary_reactions (diary, user, emoji)",
        ],
    });
    reactions.fields.add(new RelationField({
        name: "couple",
        collectionId: couples.id,
        maxSelect: 1,
        required: true,
    }));
    reactions.fields.add(new RelationField({
        name: "diary",
        collectionId: diaries.id,
        maxSelect: 1,
        required: true,
        cascadeDelete: true,
    }));
    reactions.fields.add(new RelationField({
        name: "user",
        collectionId: users.id,
        maxSelect: 1,
        required: true,
    }));
    reactions.fields.add(new TextField({
        name: "emoji",
        required: true,
        max: 16,
    }));
    reactions.fields.add(new AutodateField({
        name: "created",
        onCreate: true,
        onUpdate: false,
    }));
    app.save(reactions);
}, (app) => {
    for (const name of ["diary_reactions", "diary_comments", "diaries"]) {
        try {
            app.delete(app.findCollectionByNameOrId(name));
        } catch (_) {}
    }
});
