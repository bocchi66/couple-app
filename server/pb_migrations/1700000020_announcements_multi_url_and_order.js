/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    // 1. 先备份现有公告的 image_url 数据（PocketBase 不允许保留原 field id 直接更改字段类型）
    const savedUrls = {};
    try {
        const records = app.findAllRecords("announcements");
        for (const r of records) {
            const val = r.getString("image_url");
            if (val) {
                savedUrls[r.id] = val;
            }
        }
    } catch (_) {}

    // 2. 第一步：先删除旧的 URLField 类型 image_url 并保存
    const col1 = app.findCollectionByNameOrId("announcements");
    if (col1.fields.getByName("image_url")) {
        col1.fields.removeByName("image_url");
        app.save(col1);
    }

    // 3. 第二步：重新获取集合，取出已有字段对象以调整顺序，并添加新的 TextField image_url
    const col2 = app.findCollectionByNameOrId("announcements");
    const existingImages = col2.fields.getByName("images");
    const existingPublished = col2.fields.getByName("published");
    const existingPinned = col2.fields.getByName("pinned");

    if (existingImages) col2.fields.removeByName("images");
    if (existingPublished) col2.fields.removeByName("published");
    if (existingPinned) col2.fields.removeByName("pinned");

    if (existingImages) {
        col2.fields.add(existingImages);
    } else {
        col2.fields.add(new FileField({
            name: "images",
            required: false,
            maxSelect: 9,
            maxSize: 10485760,
            mimeTypes: ["image/jpeg", "image/png", "image/webp", "image/gif"],
        }));
    }

    col2.fields.add(new TextField({
        name: "image_url",
        required: false,
        max: 5000,
    }));

    if (existingPublished) {
        col2.fields.add(existingPublished);
    } else {
        col2.fields.add(new BoolField({
            name: "published",
            required: false,
        }));
    }

    if (existingPinned) {
        col2.fields.add(existingPinned);
    } else {
        col2.fields.add(new BoolField({
            name: "pinned",
            required: false,
        }));
    }

    app.save(col2);

    // 4. 第三步：回写原有 image_url 数据
    for (const id of Object.keys(savedUrls)) {
        try {
            const rec = app.findRecordById("announcements", id);
            rec.set("image_url", savedUrls[id]);
            app.save(rec);
        } catch (_) {}
    }
}, (app) => {
    const savedUrls = {};
    try {
        const records = app.findAllRecords("announcements");
        for (const r of records) {
            const val = r.getString("image_url");
            if (val) {
                const firstUrl = String(val).split(/[\r\n,，;；\s]+/).map((s) => s.trim()).find((s) => /^https?:\/\//i.test(s));
                if (firstUrl) savedUrls[r.id] = firstUrl;
            }
        }
    } catch (_) {}

    try {
        const col = app.findCollectionByNameOrId("announcements");
        if (col.fields.getByName("image_url")) {
            col.fields.removeByName("image_url");
            app.save(col);
        }

        const col2 = app.findCollectionByNameOrId("announcements");
        col2.fields.add(new URLField({
            name: "image_url",
            required: false,
        }));
        app.save(col2);

        for (const id of Object.keys(savedUrls)) {
            try {
                const rec = app.findRecordById("announcements", id);
                rec.set("image_url", savedUrls[id]);
                app.save(rec);
            } catch (_) {}
        }
    } catch (_) {}
});
