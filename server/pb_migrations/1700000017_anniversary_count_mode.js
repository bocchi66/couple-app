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
    if (!hasField(anniversaries, "count_mode")) {
        anniversaries.fields.add(new TextField({
            name: "count_mode",
            required: false,
            max: 20,
        }));
        app.save(anniversaries);
    }
}, (app) => {
    try {
        const anniversaries = app.findCollectionByNameOrId("anniversaries");
        anniversaries.fields.removeByName("count_mode");
        app.save(anniversaries);
    } catch (_) {}
});
