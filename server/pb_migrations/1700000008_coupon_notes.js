/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    function hasField(collection, name) {
        try {
            return Boolean(collection.fields.getByName(name));
        } catch (_) {
            return false;
        }
    }

    const coupons = app.findCollectionByNameOrId("couples".replace("couples", "coupons"));
    let changed = false;

    if (!hasField(coupons, "use_note")) {
        coupons.fields.add(new TextField({ name: "use_note", required: false, max: 200 }));
        changed = true;
    }
    if (!hasField(coupons, "reply_note")) {
        coupons.fields.add(new TextField({ name: "reply_note", required: false, max: 200 }));
        changed = true;
    }
    if (!hasField(coupons, "fulfilled_at")) {
        coupons.fields.add(new TextField({ name: "fulfilled_at", required: false, max: 32 }));
        changed = true;
    }

    if (changed) {
        app.save(coupons);
    }
}, (app) => {
    try {
        const coupons = app.findCollectionByNameOrId("coupons");
        for (const f of ["use_note", "reply_note", "fulfilled_at"]) {
            coupons.fields.removeByName(f);
        }
        app.save(coupons);
    } catch (_) {}
});
