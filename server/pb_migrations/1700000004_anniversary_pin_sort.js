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
    let changed = false;

    if (!hasField(anniversaries, "pinned")) {
        anniversaries.fields.add(new BoolField({
            name: "pinned",
            required: false,
        }));
        changed = true;
    }

    if (!hasField(anniversaries, "sort_order")) {
        anniversaries.fields.add(new NumberField({
            name: "sort_order",
            required: false,
            onlyInt: true,
        }));
        changed = true;
    }

    if (changed) {
        app.save(anniversaries);
    }
}, (app) => {
    try {
        const anniversaries = app.findCollectionByNameOrId("anniversaries");
        anniversaries.fields.removeByName("pinned");
        anniversaries.fields.removeByName("sort_order");
        app.save(anniversaries);
    } catch (_) {}
});
