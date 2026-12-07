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
    let changed = false;

    if (!hasField(couples, "custom_moods")) {
        couples.fields.add(new JSONField({
            name: "custom_moods",
            required: false,
        }));
        changed = true;
    }

    if (!hasField(couples, "diary_mood_tags")) {
        couples.fields.add(new JSONField({
            name: "diary_mood_tags",
            required: false,
        }));
        changed = true;
    }

    if (!hasField(couples, "diary_weather_tags")) {
        couples.fields.add(new JSONField({
            name: "diary_weather_tags",
            required: false,
        }));
        changed = true;
    }

    if (changed) {
        app.save(couples);
    }
}, (app) => {
    try {
        const couples = app.findCollectionByNameOrId("couples");
        ["custom_moods", "diary_mood_tags", "diary_weather_tags"].forEach((name) => {
            try {
                const f = couples.fields.getByName(name);
                if (f) couples.fields.removeById(f.id);
            } catch (_) {}
        });
        app.save(couples);
    } catch (_) {}
});
