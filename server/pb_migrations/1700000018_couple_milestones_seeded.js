/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    function hasField(collection, name) {
        try {
            return Boolean(collection.fields.getByName(name));
        } catch (_) {
            return false;
        }
    }

    const couples = app.findCollectionByNameOrId("couples");
    if (!hasField(couples, "milestones_seeded")) {
        couples.fields.add(new BoolField({
            name: "milestones_seeded",
            required: false,
        }));
        app.save(couples);
    }
}, (app) => {
    try {
        const couples = app.findCollectionByNameOrId("couples");
        couples.fields.removeByName("milestones_seeded");
        app.save(couples);
    } catch (_) {}
});
