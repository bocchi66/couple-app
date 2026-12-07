/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const emailCodes = new Collection({
        name: "email_codes",
        type: "base",
        listRule: null,
        viewRule: null,
        createRule: null,
        updateRule: null,
        deleteRule: null,
        indexes: [
            "CREATE INDEX idx_email_codes_lookup ON email_codes (email, purpose, used)",
        ],
    });
    emailCodes.fields.add(new TextField({
        name: "email",
        required: true,
        max: 120,
    }));
    emailCodes.fields.add(new TextField({
        name: "purpose",
        required: true,
        max: 24,
    }));
    emailCodes.fields.add(new TextField({
        name: "code",
        required: true,
        max: 12,
    }));
    emailCodes.fields.add(new TextField({
        name: "expires_at",
        required: true,
        max: 40,
    }));
    emailCodes.fields.add(new BoolField({
        name: "used",
        required: false,
    }));
    app.save(emailCodes);
}, (app) => {
    try {
        app.delete(app.findCollectionByNameOrId("email_codes"));
    } catch (_) {}
});
