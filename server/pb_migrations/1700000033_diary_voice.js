/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const diaries = app.findCollectionByNameOrId("diaries");
    let changed = false;

    if (!diaries.fields.getByName("voice_url")) {
        diaries.fields.add(new TextField({
            name: "voice_url",
            required: false,
            max: 500,
        }));
        changed = true;
    }

    if (!diaries.fields.getByName("voice_duration")) {
        diaries.fields.add(new NumberField({
            name: "voice_duration",
            required: false,
            min: 0,
        }));
        changed = true;
    }

    if (changed) {
        app.save(diaries);
    }
}, (app) => {
    try {
        const diaries = app.findCollectionByNameOrId("diaries");
        diaries.fields.removeByName("voice_url");
        diaries.fields.removeByName("voice_duration");
        app.save(diaries);
    } catch (_) {}
});
