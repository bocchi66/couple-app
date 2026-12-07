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
    if (!hasField(couples, "home_title")) {
        couples.fields.add(new TextField({
            name: "home_title",
            required: false,
            max: 24,
        }));
        app.save(couples);
    }
}, (app) => {
    try {
        const couples = app.findCollectionByNameOrId("couples");
        couples.fields.removeByName("home_title");
        app.save(couples);
    } catch (_) {}
});
