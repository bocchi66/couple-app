/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const couples = app.findCollectionByNameOrId("couples");
    const users = app.findCollectionByNameOrId("users");

    // 1. 家务模板 chore_templates
    const choreTemplates = new Collection({
        name: "chore_templates",
        type: "base",
        listRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        viewRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        createRule: '@request.auth.couple != "" && @request.body.couple = @request.auth.couple',
        updateRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        deleteRule: '@request.auth.couple != "" && couple = @request.auth.couple',
    });
    choreTemplates.fields.add(new RelationField({
        name: "couple",
        collectionId: couples.id,
        maxSelect: 1,
        required: true,
    }));
    choreTemplates.fields.add(new TextField({
        name: "name",
        required: true,
        max: 40,
    }));
    choreTemplates.fields.add(new TextField({
        name: "icon",
        required: false,
        max: 16,
    }));
    choreTemplates.fields.add(new NumberField({
        name: "points",
        required: true,
        onlyInt: true,
        min: 1,
    }));
    choreTemplates.fields.add(new AutodateField({
        name: "created",
        onCreate: true,
        onUpdate: false,
    }));
    app.save(choreTemplates);

    // 2. 待办清单 todos
    const todos = new Collection({
        name: "todos",
        type: "base",
        listRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        viewRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        createRule: '@request.auth.couple != "" && @request.body.couple = @request.auth.couple',
        updateRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        deleteRule: '@request.auth.couple != "" && couple = @request.auth.couple',
    });
    todos.fields.add(new RelationField({
        name: "couple",
        collectionId: couples.id,
        maxSelect: 1,
        required: true,
    }));
    todos.fields.add(new TextField({
        name: "title",
        required: true,
        max: 120,
    }));
    todos.fields.add(new RelationField({
        name: "assignee",
        collectionId: users.id,
        maxSelect: 1,
        required: false,
    }));
    todos.fields.add(new TextField({
        name: "due",
        required: false,
        max: 20,
    }));
    todos.fields.add(new BoolField({
        name: "done",
        required: false,
    }));
    todos.fields.add(new RelationField({
        name: "done_by",
        collectionId: users.id,
        maxSelect: 1,
        required: false,
    }));
    todos.fields.add(new RelationField({
        name: "chore_template",
        collectionId: choreTemplates.id,
        maxSelect: 1,
        required: false,
    }));
    todos.fields.add(new AutodateField({
        name: "created",
        onCreate: true,
        onUpdate: false,
    }));
    todos.fields.add(new AutodateField({
        name: "updated",
        onCreate: true,
        onUpdate: true,
    }));
    app.save(todos);

    // 3. 家务打卡记录 chore_logs（创建时强制 pending，确认/驳回只能走服务端 hook）
    const choreLogs = new Collection({
        name: "chore_logs",
        type: "base",
        listRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        viewRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        createRule: '@request.auth.couple != "" && @request.body.couple = @request.auth.couple && @request.body.user = @request.auth.id && @request.body.status = "pending"',
        updateRule: null,
        deleteRule: null,
    });
    choreLogs.fields.add(new RelationField({
        name: "couple",
        collectionId: couples.id,
        maxSelect: 1,
        required: true,
    }));
    choreLogs.fields.add(new RelationField({
        name: "user",
        collectionId: users.id,
        maxSelect: 1,
        required: true,
    }));
    choreLogs.fields.add(new RelationField({
        name: "template",
        collectionId: choreTemplates.id,
        maxSelect: 1,
        required: false,
    }));
    choreLogs.fields.add(new TextField({
        name: "template_name",
        required: true,
        max: 60,
    }));
    choreLogs.fields.add(new NumberField({
        name: "points",
        required: true,
        onlyInt: true,
        min: 1,
    }));
    choreLogs.fields.add(new TextField({
        name: "photo",
        required: false,
        max: 500,
    }));
    choreLogs.fields.add(new TextField({
        name: "note",
        required: false,
        max: 200,
    }));
    choreLogs.fields.add(new TextField({
        name: "status",
        required: true,
        max: 16,
    }));
    choreLogs.fields.add(new NumberField({
        name: "bonus",
        required: false,
        onlyInt: true,
    }));
    choreLogs.fields.add(new RelationField({
        name: "confirmed_by",
        collectionId: users.id,
        maxSelect: 1,
        required: false,
    }));
    choreLogs.fields.add(new AutodateField({
        name: "created",
        onCreate: true,
        onUpdate: false,
    }));
    choreLogs.fields.add(new AutodateField({
        name: "updated",
        onCreate: true,
        onUpdate: true,
    }));
    app.save(choreLogs);

    // 4. 积分流水表 points_ledger（仅允许服务端 hooks 写入）
    const pointsLedger = new Collection({
        name: "points_ledger",
        type: "base",
        listRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        viewRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        createRule: null,
        updateRule: null,
        deleteRule: null,
    });
    pointsLedger.fields.add(new RelationField({
        name: "couple",
        collectionId: couples.id,
        maxSelect: 1,
        required: true,
    }));
    pointsLedger.fields.add(new RelationField({
        name: "user",
        collectionId: users.id,
        maxSelect: 1,
        required: true,
    }));
    pointsLedger.fields.add(new NumberField({
        name: "delta",
        required: true,
        onlyInt: true,
    }));
    pointsLedger.fields.add(new TextField({
        name: "reason",
        required: true,
        max: 120,
    }));
    pointsLedger.fields.add(new TextField({
        name: "ref_type",
        required: false,
        max: 32,
    }));
    pointsLedger.fields.add(new TextField({
        name: "ref_id",
        required: false,
        max: 64,
    }));
    pointsLedger.fields.add(new AutodateField({
        name: "created",
        onCreate: true,
        onUpdate: false,
    }));
    app.save(pointsLedger);

    // 5. 奖励商店表 rewards
    const rewards = new Collection({
        name: "rewards",
        type: "base",
        listRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        viewRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        createRule: '@request.auth.couple != "" && @request.body.couple = @request.auth.couple',
        updateRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        deleteRule: '@request.auth.couple != "" && couple = @request.auth.couple',
    });
    rewards.fields.add(new RelationField({
        name: "couple",
        collectionId: couples.id,
        maxSelect: 1,
        required: true,
    }));
    rewards.fields.add(new TextField({
        name: "name",
        required: true,
        max: 60,
    }));
    rewards.fields.add(new TextField({
        name: "icon",
        required: false,
        max: 16,
    }));
    rewards.fields.add(new NumberField({
        name: "cost",
        required: true,
        onlyInt: true,
        min: 1,
    }));
    rewards.fields.add(new RelationField({
        name: "performer",
        collectionId: users.id,
        maxSelect: 1,
        required: false,
    }));
    rewards.fields.add(new NumberField({
        name: "valid_days",
        required: false,
        onlyInt: true,
    }));
    rewards.fields.add(new BoolField({
        name: "active",
        required: false,
    }));
    rewards.fields.add(new AutodateField({
        name: "created",
        onCreate: true,
        onUpdate: false,
    }));
    app.save(rewards);

    // 6. 券包表 coupons（兑换/使用/兑现只能走服务端 hooks）
    const coupons = new Collection({
        name: "coupons",
        type: "base",
        listRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        viewRule: '@request.auth.couple != "" && couple = @request.auth.couple',
        createRule: null,
        updateRule: null,
        deleteRule: null,
    });
    coupons.fields.add(new RelationField({
        name: "couple",
        collectionId: couples.id,
        maxSelect: 1,
        required: true,
    }));
    coupons.fields.add(new RelationField({
        name: "owner",
        collectionId: users.id,
        maxSelect: 1,
        required: true,
    }));
    coupons.fields.add(new RelationField({
        name: "performer",
        collectionId: users.id,
        maxSelect: 1,
        required: false,
    }));
    coupons.fields.add(new RelationField({
        name: "reward",
        collectionId: rewards.id,
        maxSelect: 1,
        required: false,
    }));
    coupons.fields.add(new TextField({
        name: "reward_name",
        required: true,
        max: 60,
    }));
    coupons.fields.add(new TextField({
        name: "reward_icon",
        required: false,
        max: 16,
    }));
    coupons.fields.add(new NumberField({
        name: "cost",
        required: false,
        onlyInt: true,
    }));
    coupons.fields.add(new TextField({
        name: "status",
        required: true,
        max: 16,
    }));
    coupons.fields.add(new TextField({
        name: "expires_at",
        required: false,
        max: 32,
    }));
    coupons.fields.add(new AutodateField({
        name: "created",
        onCreate: true,
        onUpdate: false,
    }));
    coupons.fields.add(new AutodateField({
        name: "updated",
        onCreate: true,
        onUpdate: true,
    }));
    app.save(coupons);
}, (app) => {
    for (const name of ["coupons", "rewards", "points_ledger", "chore_logs", "todos", "chore_templates"]) {
        try {
            app.delete(app.findCollectionByNameOrId(name));
        } catch (_) {}
    }
});
