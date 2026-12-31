/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const comments = app.findCollectionByNameOrId("diary_comments");
    if (!comments.fields.getByName("reply_to_name")) {
        comments.fields.add(new TextField({
            name: "reply_to_name",
            required: false,
            max: 60,
        }));
        app.save(comments);
    }
}, (app) => {
    try {
        const comments = app.findCollectionByNameOrId("diary_comments");
        comments.fields.removeByName("reply_to_name");
        app.save(comments);
    } catch (_) {}
});
