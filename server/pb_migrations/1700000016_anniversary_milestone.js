/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    function hasField(collection, name) {
        try {
            return Boolean(collection.fields.getByName(name));
        } catch (_) {
            return false;
        }
    }

    const anniversaries = app.findCollectionByNameOrId("anniversaries");
    if (!hasField(anniversaries, "is_milestone")) {
        anniversaries.fields.add(new BoolField({
            name: "is_milestone",
            required: false,
        }));
        app.save(anniversaries);
    }
}, (app) => {
    try {
        const anniversaries = app.findCollectionByNameOrId("anniversaries");
        anniversaries.fields.removeByName("is_milestone");
        app.save(anniversaries);
    } catch (_) {}
});
