/// <reference path="../pb_data/types.d.ts" />

// POST /api/location/report
// 上报当前用户实时位置或切换位置共享开关
routerAdd("POST", "/api/location/report", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    const coupleId = auth.getString("couple");
    if (!coupleId) {
        return e.badRequestError("尚未绑定伴侣", null);
    }

    const body = e.requestInfo().body || {};
    const hasCoords = typeof body.lat === "number" && typeof body.lng === "number" && (body.lat !== 0 || body.lng !== 0);
    const sharing = body.sharing !== false;
    const nowIso = new Date().toISOString();

    try {
        let record = null;
        try {
            record = $app.findFirstRecordByFilter(
                "user_locations",
                "user = {:uid}",
                { uid: auth.id }
            );
        } catch (_) {
            record = null;
        }

        if (!record) {
            const col = $app.findCollectionByNameOrId("user_locations");
            record = new Record(col);
            record.set("user", auth.id);
        }

        record.set("couple", coupleId);
        record.set("sharing", sharing);
        record.set("updated_at", nowIso);

        if (hasCoords) {
            record.set("lat", body.lat);
            record.set("lng", body.lng);
            record.set("city", String(body.city || "").trim().slice(0, 60));
            record.set("address", String(body.address || "").trim().slice(0, 200));
        }

        $app.save(record);

        return e.json(200, {
            id: record.id,
            couple: record.getString("couple"),
            user: record.getString("user"),
            lat: record.getFloat("lat"),
            lng: record.getFloat("lng"),
            city: record.getString("city"),
            address: record.getString("address"),
            sharing: record.getBool("sharing"),
            updated_at: record.getString("updated_at"),
        });
    } catch (err) {
        $app.logger().error("POST /api/location/report failed", "error", String(err));
        return e.internalServerError("上报位置失败", null);
    }
}, $apis.requireAuth());
