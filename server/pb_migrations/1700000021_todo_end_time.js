/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
    const todos = app.findCollectionByNameOrId("todos");
    if (!todos.fields.getByName("end_time")) {
        todos.fields.add(new TextField({
            name: "end_time",
            required: false,
            max: 20,
        }));
        app.save(todos);
    }
}, (app) => {
    try {
        const todos = app.findCollectionByNameOrId("todos");
        todos.fields.removeByName("end_time");
        app.save(todos);
    } catch (_) {}
});
