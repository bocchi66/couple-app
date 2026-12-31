// 微信小程序与高德地图辅助模块（通过 require(__hooks + "/wechat_helper.js") 引入）

const WX_TOKEN_STORE_KEY = "wx_access_token_cache";

function env(name) {
    return String($os.getenv(name) || "").trim();
}

function isWxPlaceholderEmail(email) {
    return /^wx_[a-f0-9]+@wx\.local$/i.test(String(email || "").trim());
}

function serializeUser(record) {
    if (!record) return null;
    const email = record.getString("email");
    return {
        id: record.id,
        email: email,
        nickname: record.getString("nickname"),
        avatar: record.getString("avatar"),
        avatar_key: record.getString("avatar_key"),
        couple: record.getString("couple"),
        birthday: record.getString("birthday"),
        birthday_lunar: record.getBool("birthday_lunar"),
        wx_openid_bound: Boolean(record.getString("wx_openid")),
        is_wx_placeholder_email: isWxPlaceholderEmail(email),
    };
}

function buildQueryString(params) {
    const parts = [];
    const keys = Object.keys(params || {});
    for (let i = 0; i < keys.length; i++) {
        const k = keys[i];
        const v = params[k];
        if (v === undefined || v === null || v === "") continue;
        parts.push(encodeURIComponent(k) + "=" + encodeURIComponent(String(v)));
    }
    return parts.join("&");
}

function parseJsonSafe(raw) {
    if (!raw) return null;
    try {
        return JSON.parse(raw);
    } catch (_) {
        return null;
    }
}

function truncateText(str, maxLen) {
    const s = String(str || "").replace(/\s+/g, " ").trim();
    if (!s) return "";
    if (s.length <= maxLen) return s;
    return s.slice(0, Math.max(0, maxLen - 1)) + "…";
}

function getAccessToken(app, forceRefresh) {
    const appId = env("WX_APP_ID");
    const appSecret = env("WX_APP_SECRET");
    if (!appId || !appSecret) {
        return { ok: false, reason: "wechat_not_configured" };
    }

    if (!forceRefresh) {
        try {
            const cached = app.store().get(WX_TOKEN_STORE_KEY);
            if (cached && cached.token && cached.expiresAt && cached.expiresAt > Date.now() + 300 * 1000) {
                return { ok: true, token: cached.token };
            }
        } catch (_) {}
    }

    try {
        const qs = buildQueryString({
            grant_type: "client_credential",
            appid: appId,
            secret: appSecret,
        });
        const res = $http.send({
            url: `https://api.weixin.qq.com/cgi-bin/token?${qs}`,
            method: "GET",
            timeout: 8,
        });
        const data = parseJsonSafe(res.raw);
        if (res.statusCode >= 200 && res.statusCode < 300 && data && data.access_token) {
            const expiresIn = Number(data.expires_in) || 7200;
            try {
                app.store().set(WX_TOKEN_STORE_KEY, {
                    token: data.access_token,
                    expiresAt: Date.now() + expiresIn * 1000,
                });
            } catch (_) {}
            return { ok: true, token: data.access_token };
        }
        return {
            ok: false,
            reason: "wechat_token_failed",
            errcode: data && data.errcode,
            errmsg: data && data.errmsg,
        };
    } catch (err) {
        return { ok: false, reason: "wechat_token_error", error: String(err) };
    }
}

function jscode2session(code) {
    const appId = env("WX_APP_ID");
    const appSecret = env("WX_APP_SECRET");
    if (!appId || !appSecret) {
        return { ok: false, reason: "wechat_not_configured" };
    }

    try {
        const qs = buildQueryString({
            appid: appId,
            secret: appSecret,
            js_code: code,
            grant_type: "authorization_code",
        });
        const res = $http.send({
            url: `https://api.weixin.qq.com/sns/jscode2session?${qs}`,
            method: "GET",
            timeout: 8,
        });
        const data = parseJsonSafe(res.raw);
        if (res.statusCode >= 200 && res.statusCode < 300 && data && data.openid) {
            return {
                ok: true,
                openid: String(data.openid),
                unionid: data.unionid ? String(data.unionid) : "",
                session_key: data.session_key ? String(data.session_key) : "",
            };
        }
        return {
            ok: false,
            reason: "jscode2session_failed",
            errcode: data && data.errcode,
            errmsg: (data && data.errmsg) || "微信登录校验失败",
        };
    } catch (err) {
        return { ok: false, reason: "jscode2session_error", errmsg: String(err) };
    }
}

const LOCAL_SENSITIVE_PATTERNS = [
    "特3456书yuuo莞6543李zxcz蒜7782法fgnv级",
    "完2347全dfji试3726测asad感3847知qwez到",
    "冰毒",
    "海洛因",
    "摇头丸",
    "大麻",
    "毒品交易",
    "办假证",
    "假发票",
    "枪支弹药",
    "代孕",
    "洗钱",
    "网络赌博",
    "六合彩",
    "裸聊",
    "约炮",
    "招嫖",
    "色情网站",
    "邪教",
    "法轮功",
    "翻墙软件",
];

function hasLocalSensitiveWords(text) {
    const lower = String(text || "").toLowerCase();
    for (let i = 0; i < LOCAL_SENSITIVE_PATTERNS.length; i++) {
        if (lower.indexOf(LOCAL_SENSITIVE_PATTERNS[i].toLowerCase()) !== -1) {
            return true;
        }
    }
    return false;
}

function msgSecCheck(app, openid, content, scene) {
    const text = String(content || "").trim();
    if (!text) {
        return { ok: true, passed: true, skipped: true };
    }

    if (hasLocalSensitiveWords(text)) {
        return {
            ok: true,
            passed: false,
            suggest: "risky",
            label: 20001,
            skipped: false,
        };
    }

    let tokenRes = getAccessToken(app, false);
    if (!tokenRes.ok) {
        return { ok: true, passed: true, skipped: true, reason: tokenRes.reason };
    }

    function callWechatCheck(token) {
        const hasOpenid = Boolean(String(openid || "").trim());
        const payload = hasOpenid
            ? {
                content: text,
                version: 2,
                scene: Number(scene) || 2,
                openid: String(openid).trim(),
            }
            : {
                content: text,
            };
        const res = $http.send({
            url: `https://api.weixin.qq.com/wxa/msg_sec_check?access_token=${encodeURIComponent(token)}`,
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload),
            timeout: 8,
        });
        return { res, data: parseJsonSafe(res.raw), hasOpenid };
    }

    try {
        let attempt = callWechatCheck(tokenRes.token);
        let data = attempt.data;
        if (data && (data.errcode === 40001 || data.errcode === 42001 || data.errcode === 40014)) {
            tokenRes = getAccessToken(app, true);
            if (tokenRes.ok) {
                attempt = callWechatCheck(tokenRes.token);
                data = attempt.data;
            }
        }

        if (data && data.errcode === 0) {
            if (data.result) {
                const suggest = String(data.result.suggest || "pass");
                return {
                    ok: true,
                    passed: suggest === "pass",
                    suggest: suggest,
                    label: data.result.label || 100,
                    skipped: false,
                };
            }
            return {
                ok: true,
                passed: true,
                suggest: "pass",
                label: 100,
                skipped: false,
            };
        }

        if (data && data.errcode === 87014) {
            return {
                ok: true,
                passed: false,
                suggest: "risky",
                label: 20001,
                skipped: false,
            };
        }

        app.logger().warn("wechat msgSecCheck unexpected response", "errcode", data && data.errcode, "errmsg", data && data.errmsg);
        return {
            ok: false,
            passed: true,
            skipped: true,
            errcode: data && data.errcode,
            errmsg: data && data.errmsg,
        };
    } catch (err) {
        app.logger().warn("wechat msgSecCheck exception", "error", String(err));
        return { ok: false, passed: true, skipped: true, error: String(err) };
    }
}

function sendSubscribeMessage(app, targetUserId, templateId, data, page) {
    if (!targetUserId || !templateId) {
        return { ok: false, reason: "missing_target_or_template" };
    }

    let openid = "";
    try {
        const user = app.findRecordById("users", targetUserId);
        openid = user.getString("wx_openid");
    } catch (_) {
        return { ok: false, reason: "user_not_found" };
    }
    if (!openid) {
        return { ok: false, reason: "user_not_wx_bound" };
    }

    const tokenRes = getAccessToken(app);
    if (!tokenRes.ok) {
        return tokenRes;
    }

    try {
        const state = env("WX_SUBSCRIBE_MINIPROGRAM_STATE") || "formal";
        const payload = {
            touser: openid,
            template_id: templateId,
            page: page || "pages/home/index",
            miniprogram_state: state,
            lang: "zh_CN",
            data: data || {},
        };
        const res = $http.send({
            url: `https://api.weixin.qq.com/cgi-bin/message/subscribe/send?access_token=${encodeURIComponent(tokenRes.token)}`,
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload),
            timeout: 8,
        });
        const resp = parseJsonSafe(res.raw);
        if (resp && resp.errcode === 0) {
            return { ok: true };
        }
        return {
            ok: false,
            errcode: resp && resp.errcode,
            errmsg: (resp && resp.errmsg) || res.raw,
        };
    } catch (err) {
        return { ok: false, error: String(err) };
    }
}

function resolveTemplateKeys(envName, defaults) {
    const raw = env(envName);
    if (!raw) return defaults;
    const parsed = parseJsonSafe(raw);
    if (!parsed || typeof parsed !== "object") return defaults;
    return Object.assign({}, defaults, parsed);
}

// 待办提醒模板字段默认映射（可通过 WX_SUBSCRIBE_TODO_KEYS 环境变量覆盖）
// 微信模板字段：事项主题、事项时间、截止时间、用户名、事项描述
function sendTodoSubscribeMessage(app, targetUserId, payload) {
    const tplId = env("WX_SUBSCRIBE_TODO_TPL_ID");
    if (!tplId) return { ok: false, reason: "todo_template_not_configured" };

    const keys = resolveTemplateKeys("WX_SUBSCRIBE_TODO_KEYS", {
        title: "thing1",
        itemTime: "time2",
        dueTime: "time3",
        userName: "name4",
        description: "thing5",
    });

    const data = {};
    data[keys.title] = { value: truncateText(payload.title || "新待办事项", 20) };
    if (payload.itemTime) data[keys.itemTime] = { value: String(payload.itemTime) };
    if (payload.dueTime) data[keys.dueTime] = { value: String(payload.dueTime) };
    data[keys.userName] = { value: truncateText(payload.userName || "TA", 10) };
    data[keys.description] = { value: truncateText(payload.description || "去「家」里看看吧", 20) };

    return sendSubscribeMessage(app, targetUserId, tplId, data, "pages/house/index");
}

// 纪念日提醒模板字段默认映射（可通过 WX_SUBSCRIBE_ANNIVERSARY_KEYS 环境变量覆盖）
// 微信模板字段：名称、时间、温馨提示、临近时间、农历时间
function sendAnniversarySubscribeMessage(app, targetUserId, payload) {
    const tplId = env("WX_SUBSCRIBE_ANNIVERSARY_TPL_ID");
    if (!tplId) return { ok: false, reason: "anniversary_template_not_configured" };

    const keys = resolveTemplateKeys("WX_SUBSCRIBE_ANNIVERSARY_KEYS", {
        name: "thing1",
        date: "time2",
        tip: "thing3",
        countdown: "thing4",
        lunar: "thing5",
    });

    const data = {};
    data[keys.name] = { value: truncateText(payload.name || "纪念日", 20) };
    data[keys.date] = { value: String(payload.date || "") };
    data[keys.tip] = { value: truncateText(payload.tip || "别忘了准备小惊喜哦", 20) };
    data[keys.countdown] = { value: truncateText(payload.countdown || "即将到来", 20) };
    data[keys.lunar] = { value: truncateText(payload.lunar || "公历纪念日", 20) };

    return sendSubscribeMessage(app, targetUserId, tplId, data, "pages/home/index");
}

function searchAmapPoi(options) {
    const key = env("AMAP_WEB_KEY");
    if (!key) {
        return { ok: false, status: 503, message: "未配置高德地图 WebAPI Key (AMAP_WEB_KEY)" };
    }

    const keywords = String((options && options.keywords) || "").trim();
    if (!keywords) {
        return { ok: false, status: 400, message: "请输入搜索关键词" };
    }

    const page = Math.max(1, Number(options.page) || 1);
    const pageSize = Math.min(25, Math.max(1, Number(options.pageSize) || 15));

    const params = {
        extensions: "base",
        key: key,
        keywords: keywords,
        offset: String(pageSize),
        output: "JSON",
        page: String(page),
    };
    if (options.city) params.city = String(options.city).trim();
    if (options.location) params.location = String(options.location).trim();

    const secret = env("AMAP_WEB_SECRET");
    if (secret) {
        const sortedKeys = Object.keys(params).sort();
        const rawParts = [];
        for (let i = 0; i < sortedKeys.length; i++) {
            const k = sortedKeys[i];
            if (params[k] !== undefined && params[k] !== null && params[k] !== "") {
                rawParts.push(`${k}=${params[k]}`);
            }
        }
        params.sig = $security.md5(rawParts.join("&") + secret);
    }

    try {
        const qs = buildQueryString(params);
        const res = $http.send({
            url: `https://restapi.amap.com/v3/place/text?${qs}`,
            method: "GET",
            timeout: 8,
        });
        const data = parseJsonSafe(res.raw);
        if (!data || data.status !== "1") {
            return {
                ok: false,
                status: 502,
                message: (data && data.info) || "高德地图 POI 搜索失败",
                infocode: data && data.infocode,
            };
        }

        const pois = Array.isArray(data.pois) ? data.pois : [];
        const items = pois.map((p) => {
            const loc = String(p.location || "").split(",");
            const lng = loc.length === 2 ? Number(loc[0]) : 0;
            const lat = loc.length === 2 ? Number(loc[1]) : 0;
            return {
                id: String(p.id || ""),
                name: String(p.name || ""),
                address: typeof p.address === "string" ? p.address : "",
                province: typeof p.pname === "string" ? p.pname : "",
                city: typeof p.cityname === "string" ? p.cityname : "",
                district: typeof p.adname === "string" ? p.adname : "",
                adcode: String(p.adcode || ""),
                longitude: isNaN(lng) ? 0 : lng,
                latitude: isNaN(lat) ? 0 : lat,
                type: typeof p.type === "string" ? p.type : "",
            };
        });

        return {
            ok: true,
            items: items,
            count: Number(data.count) || items.length,
        };
    } catch (err) {
        return {
            ok: false,
            status: 502,
            message: "请求高德地图服务异常",
            error: String(err),
        };
    }
}

function readMiniprogramConfig(app) {
    try {
        const rec = app.findFirstRecordByFilter("miniprogram_config", "key = 'default'");
        if (rec) {
            return {
                show_diary: Boolean(rec.getBool("show_diary")),
                diary_unavailable: Boolean(rec.getBool("diary_unavailable")),
                show_partner_card: Boolean(rec.getBool("show_partner_card")),
                show_friend_pairing: Boolean(rec.getBool("show_friend_pairing")),
                show_solo_pairing: Boolean(rec.getBool("show_solo_pairing")),
                show_map: Boolean(rec.getBool("show_map")),
                show_album: Boolean(rec.getBool("show_album")),
                show_sponsor: Boolean(rec.getBool("show_sponsor")),
                show_home: Boolean(rec.getBool("show_home")),
                show_house: Boolean(rec.getBool("show_house")),
            };
        }
    } catch (_) {}
    try {
        const list = app.findRecordsByFilter("miniprogram_config", "", "-created", 1, 0);
        if (list && list.length > 0) {
            return {
                show_diary: Boolean(list[0].getBool("show_diary")),
                diary_unavailable: Boolean(list[0].getBool("diary_unavailable")),
                show_partner_card: Boolean(list[0].getBool("show_partner_card")),
                show_friend_pairing: Boolean(list[0].getBool("show_friend_pairing")),
                show_solo_pairing: Boolean(list[0].getBool("show_solo_pairing")),
                show_map: Boolean(list[0].getBool("show_map")),
                show_album: Boolean(list[0].getBool("show_album")),
                show_sponsor: Boolean(list[0].getBool("show_sponsor")),
                show_home: Boolean(list[0].getBool("show_home")),
                show_house: Boolean(list[0].getBool("show_house")),
            };
        }
    } catch (_) {}
    return {
        show_diary: false,
        diary_unavailable: true,
        show_partner_card: false,
        show_friend_pairing: false,
        show_solo_pairing: false,
        show_map: false,
        show_album: false,
        show_sponsor: false,
        show_home: false,
        show_house: false,
    };
}

function readMiniprogramShowDiary(app) {
    return readMiniprogramConfig(app).show_diary;
}

module.exports = {
    env,
    isWxPlaceholderEmail,
    serializeUser,
    getAccessToken,
    jscode2session,
    msgSecCheck,
    sendSubscribeMessage,
    sendTodoSubscribeMessage,
    sendAnniversarySubscribeMessage,
    searchAmapPoi,
    readMiniprogramConfig,
    readMiniprogramShowDiary,
};
