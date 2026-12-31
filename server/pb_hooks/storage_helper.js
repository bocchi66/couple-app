// 对象存储自动清理辅助模块（支持腾讯云 COS / 阿里云 OSS / 七牛云 Kodo）
// 通过 require(__hooks + "/storage_helper.js") 引入

function env(name) {
    return String($os.getenv(name) || "").trim();
}

function stripSchemeAndSlash(domain) {
    return String(domain || "").trim().replace(/^https?:\/\//i, "").replace(/\/+$/, "");
}

function utf8Bytes(str) {
    const bytes = [];
    for (let i = 0; i < str.length; i++) {
        let c = str.charCodeAt(i);
        if (c < 0x80) {
            bytes.push(c);
        } else if (c < 0x800) {
            bytes.push(0xc0 | (c >> 6), 0x80 | (c & 0x3f));
        } else if (c >= 0xd800 && c <= 0xdbff && i + 1 < str.length) {
            const c2 = str.charCodeAt(++i);
            const cp = 0x10000 + (((c & 0x3ff) << 10) | (c2 & 0x3ff));
            bytes.push(
                0xf0 | (cp >> 18),
                0x80 | ((cp >> 12) & 0x3f),
                0x80 | ((cp >> 6) & 0x3f),
                0x80 | (cp & 0x3f)
            );
        } else {
            bytes.push(0xe0 | (c >> 12), 0x80 | ((c >> 6) & 0x3f), 0x80 | (c & 0x3f));
        }
    }
    return bytes;
}

function bytesToHex(bytes) {
    let s = "";
    for (let i = 0; i < bytes.length; i++) {
        s += (bytes[i] < 16 ? "0" : "") + (bytes[i] & 0xff).toString(16);
    }
    return s;
}

function bytesToBase64(bytes) {
    const chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
    let out = "";
    for (let i = 0; i < bytes.length; i += 3) {
        const b0 = bytes[i] & 0xff;
        const hasB1 = i + 1 < bytes.length;
        const hasB2 = i + 2 < bytes.length;
        const b1 = hasB1 ? (bytes[i + 1] & 0xff) : 0;
        const b2 = hasB2 ? (bytes[i + 2] & 0xff) : 0;
        const triple = (b0 << 16) | (b1 << 8) | b2;
        out += chars.charAt((triple >>> 18) & 0x3f);
        out += chars.charAt((triple >>> 12) & 0x3f);
        out += hasB1 ? chars.charAt((triple >>> 6) & 0x3f) : "=";
        out += hasB2 ? chars.charAt(triple & 0x3f) : "=";
    }
    return out;
}

function sha1Bytes(msgBytes) {
    function rotl(n, s) {
        return (n << s) | (n >>> (32 - s));
    }
    const words = [];
    for (let i = 0; i < msgBytes.length; i++) {
        words[i >>> 2] = (words[i >>> 2] || 0) | ((msgBytes[i] & 0xff) << (24 - (i % 4) * 8));
    }
    const bitLen = msgBytes.length * 8;
    words[bitLen >>> 5] = (words[bitLen >>> 5] || 0) | (0x80 << (24 - (bitLen % 32)));
    words[(((bitLen + 64) >>> 9) << 4) + 15] = bitLen;

    let h0 = 0x67452301;
    let h1 = 0xefcdab89;
    let h2 = 0x98badcfe;
    let h3 = 0x10325476;
    let h4 = 0xc3d2e1f0;
    const w = new Array(80);

    for (let i = 0; i < words.length; i += 16) {
        for (let t = 0; t < 16; t++) {
            w[t] = words[i + t] || 0;
        }
        for (let t = 16; t < 80; t++) {
            w[t] = rotl(w[t - 3] ^ w[t - 8] ^ w[t - 14] ^ w[t - 16], 1);
        }
        let a = h0;
        let b = h1;
        let c = h2;
        let d = h3;
        let f0 = h4;
        for (let t = 0; t < 80; t++) {
            let f, k;
            if (t < 20) {
                f = (b & c) | ((~b) & d);
                k = 0x5a827999;
            } else if (t < 40) {
                f = b ^ c ^ d;
                k = 0x6ed9eba1;
            } else if (t < 60) {
                f = (b & c) | (b & d) | (c & d);
                k = 0x8f1bbcdc;
            } else {
                f = b ^ c ^ d;
                k = 0xca62c1d6;
            }
            const temp = (rotl(a, 5) + f + f0 + k + w[t]) | 0;
            f0 = d;
            d = c;
            c = rotl(b, 30);
            b = a;
            a = temp;
        }
        h0 = (h0 + a) | 0;
        h1 = (h1 + b) | 0;
        h2 = (h2 + c) | 0;
        h3 = (h3 + d) | 0;
        h4 = (h4 + f0) | 0;
    }

    const out = [];
    for (const h of [h0, h1, h2, h3, h4]) {
        out.push((h >>> 24) & 0xff, (h >>> 16) & 0xff, (h >>> 8) & 0xff, h & 0xff);
    }
    return out;
}

function hmacSha1Bytes(keyStr, msgStr) {
    let keyBytes = utf8Bytes(keyStr);
    if (keyBytes.length > 64) {
        keyBytes = sha1Bytes(keyBytes);
    }
    const oPad = new Array(64);
    const iPad = new Array(64);
    for (let i = 0; i < 64; i++) {
        const kb = i < keyBytes.length ? keyBytes[i] : 0;
        oPad[i] = kb ^ 0x5c;
        iPad[i] = kb ^ 0x36;
    }
    const inner = sha1Bytes(iPad.concat(utf8Bytes(msgStr)));
    return sha1Bytes(oPad.concat(inner));
}

function hmacSha1Hex(keyStr, msgStr) {
    return bytesToHex(hmacSha1Bytes(keyStr, msgStr));
}

function sha256Bytes(msgBytes) {
    const K = [
        0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
        0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
        0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
        0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
        0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
        0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
        0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
        0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2,
    ];
    function rotr(n, s) {
        return (n >>> s) | (n << (32 - s));
    }

    const words = [];
    for (let i = 0; i < msgBytes.length; i++) {
        words[i >>> 2] = (words[i >>> 2] || 0) | ((msgBytes[i] & 0xff) << (24 - (i % 4) * 8));
    }
    const bitLen = msgBytes.length * 8;
    words[bitLen >>> 5] = (words[bitLen >>> 5] || 0) | (0x80 << (24 - (bitLen % 32)));
    words[(((bitLen + 64) >>> 9) << 4) + 15] = bitLen;

    let h0 = 0x6a09e667;
    let h1 = 0xbb67ae85;
    let h2 = 0x3c6ef372;
    let h3 = 0xa54ff53a;
    let h4 = 0x510e527f;
    let h5 = 0x9b05688c;
    let h6 = 0x1f83d9ab;
    let h7 = 0x5be0cd19;
    const w = new Array(64);

    for (let i = 0; i < words.length; i += 16) {
        for (let t = 0; t < 16; t++) {
            w[t] = words[i + t] || 0;
        }
        for (let t = 16; t < 64; t++) {
            const s0 = rotr(w[t - 15], 7) ^ rotr(w[t - 15], 18) ^ (w[t - 15] >>> 3);
            const s1 = rotr(w[t - 2], 17) ^ rotr(w[t - 2], 19) ^ (w[t - 2] >>> 10);
            w[t] = (w[t - 16] + s0 + w[t - 7] + s1) | 0;
        }
        let a = h0, b = h1, c = h2, d = h3, e0 = h4, f0 = h5, g = h6, h = h7;
        for (let t = 0; t < 64; t++) {
            const S1 = rotr(e0, 6) ^ rotr(e0, 11) ^ rotr(e0, 25);
            const ch = (e0 & f0) ^ ((~e0) & g);
            const temp1 = (h + S1 + ch + K[t] + w[t]) | 0;
            const S0 = rotr(a, 2) ^ rotr(a, 13) ^ rotr(a, 22);
            const maj = (a & b) ^ (a & c) ^ (b & c);
            const temp2 = (S0 + maj) | 0;

            h = g;
            g = f0;
            f0 = e0;
            e0 = (d + temp1) | 0;
            d = c;
            c = b;
            b = a;
            a = (temp1 + temp2) | 0;
        }
        h0 = (h0 + a) | 0;
        h1 = (h1 + b) | 0;
        h2 = (h2 + c) | 0;
        h3 = (h3 + d) | 0;
        h4 = (h4 + e0) | 0;
        h5 = (h5 + f0) | 0;
        h6 = (h6 + g) | 0;
        h7 = (h7 + h) | 0;
    }

    const out = [];
    for (const v of [h0, h1, h2, h3, h4, h5, h6, h7]) {
        out.push((v >>> 24) & 0xff, (v >>> 16) & 0xff, (v >>> 8) & 0xff, v & 0xff);
    }
    return out;
}

function hmacSha256Bytes(keyBytes, msgBytes) {
    let k = keyBytes.slice();
    if (k.length > 64) {
        k = sha256Bytes(k);
    }
    const oPad = new Array(64);
    const iPad = new Array(64);
    for (let i = 0; i < 64; i++) {
        const kb = i < k.length ? k[i] : 0;
        oPad[i] = kb ^ 0x5c;
        iPad[i] = kb ^ 0x36;
    }
    const inner = sha256Bytes(iPad.concat(msgBytes));
    return sha256Bytes(oPad.concat(inner));
}

function rfc3986Encode(str) {
    return encodeURIComponent(str).replace(/[!'()*]/g, (ch) => {
        return "%" + ch.charCodeAt(0).toString(16).toUpperCase();
    });
}

function parseUrlArray(raw) {
    if (!raw) return [];
    if (Array.isArray(raw)) {
        return raw.map((x) => String(x || "").trim()).filter(Boolean);
    }
    const str = String(raw).trim();
    if (!str || str === "null") return [];
    if (str.startsWith("[")) {
        try {
            const parsed = JSON.parse(str);
            if (Array.isArray(parsed)) {
                return parsed.map((x) => String(x || "").trim()).filter(Boolean);
            }
        } catch (_) {
            return [];
        }
    }
    return [str];
}

function expandMediaUrls(rawUrls) {
    const list = parseUrlArray(rawUrls);
    const seen = new Set();
    const out = [];
    for (let i = 0; i < list.length; i++) {
        const item = list[i];
        const liveIdx = item.indexOf("#live=");
        if (liveIdx >= 0) {
            const cover = item.slice(0, liveIdx).trim();
            const video = item.slice(liveIdx + 6).trim();
            if (cover && !seen.has(cover)) {
                seen.add(cover);
                out.push(cover);
            }
            if (video && /^https?:\/\//i.test(video) && !seen.has(video)) {
                seen.add(video);
                out.push(video);
            }
        } else if (!seen.has(item)) {
            seen.add(item);
            out.push(item);
        }
    }
    return out;
}

function diffRemovedUrls(oldRaw, newRaw) {
    const oldExpanded = expandMediaUrls(oldRaw);
    const newSet = new Set(expandMediaUrls(newRaw));
    return oldExpanded.filter((u) => !newSet.has(u));
}

function getManagedHostsAndProvider() {
    const provider = (env("STORAGE_PROVIDER") || "tencent").toLowerCase();
    const hosts = [];
    let bucket = "";
    if (provider === "tencent" || provider === "cos") {
        bucket = env("COS_BUCKET");
        const region = env("COS_REGION");
        const cdn = stripSchemeAndSlash(env("COS_CDN_DOMAIN"));
        if (bucket && region) hosts.push(`${bucket}.cos.${region}.myqcloud.com`.toLowerCase());
        if (cdn) hosts.push(cdn.toLowerCase());
    } else if (provider === "aliyun" || provider === "oss") {
        bucket = env("OSS_BUCKET");
        const endpoint = stripSchemeAndSlash(env("OSS_ENDPOINT"));
        const cdn = stripSchemeAndSlash(env("OSS_CDN_DOMAIN"));
        if (bucket && endpoint) {
            const ossHost = endpoint.startsWith(`${bucket}.`) ? endpoint : `${bucket}.${endpoint}`;
            hosts.push(ossHost.toLowerCase());
        }
        if (cdn) hosts.push(cdn.toLowerCase());
    } else if (provider === "qiniu" || provider === "kodo") {
        bucket = env("QINIU_BUCKET");
        const region = env("QINIU_REGION");
        const pub = stripSchemeAndSlash(env("QINIU_PUBLIC_DOMAIN"));
        const s3 = stripSchemeAndSlash(env("QINIU_S3_ENDPOINT"));
        if (pub) hosts.push(pub.toLowerCase());
        if (s3) hosts.push(s3.toLowerCase());
        if (region) hosts.push(`s3.${region}.qiniucs.com`.toLowerCase());
    }
    return { provider, bucket, hosts };
}

function extractManagedObjectKey(rawUrl) {
    const url = String(rawUrl || "").trim();
    if (!url || !/^https?:\/\//i.test(url)) return null;
    const match = /^https?:\/\/([^\/?#]+)([^?#]*)/i.exec(url);
    if (!match) return null;
    const host = match[1].toLowerCase();
    let pathname = match[2] || "";
    try {
        pathname = decodeURIComponent(pathname);
    } catch (_) {}

    const { bucket, hosts } = getManagedHostsAndProvider();
    if (hosts.length === 0 || hosts.indexOf(host) === -1) {
        return null;
    }

    let key = pathname.replace(/^\/+/, "");
    if (bucket && key.startsWith(`${bucket}/`)) {
        key = key.slice(bucket.length + 1);
    }
    if (!key || key.indexOf("..") !== -1) {
        return null;
    }
    return key;
}

function isObjectKeyStillReferenced(app, objectKey) {
    const targets = [
        { col: "diaries", filter: "images ~ {:k}" },
        { col: "diaries", filter: "voice_url ~ {:k}" },
        { col: "diary_comments", filter: "images ~ {:k}" },
        { col: "pins", filter: "images ~ {:k}" },
        { col: "bucket_items", filter: "images ~ {:k}" },
        { col: "chore_logs", filter: "photo ~ {:k}" },
        { col: "users", filter: "avatar_key ~ {:k}" },
    ];
    for (let i = 0; i < targets.length; i++) {
        const t = targets[i];
        try {
            const rows = app.findRecordsByFilter(t.col, t.filter, "", 1, 0, { k: objectKey });
            if (rows && rows.length > 0) {
                return true;
            }
        } catch (_) {}
    }
    return false;
}

function buildSignedDeleteUrl(objectKey) {
    const provider = (env("STORAGE_PROVIDER") || "tencent").toLowerCase();

    if (provider === "tencent" || provider === "cos") {
        const secretId = env("COS_SECRET_ID");
        const secretKey = env("COS_SECRET_KEY");
        const bucket = env("COS_BUCKET");
        const region = env("COS_REGION");
        if (!secretId || !secretKey || !bucket || !region) return null;

        const cosHost = `${bucket}.cos.${region}.myqcloud.com`;
        const startTs = Math.floor(Date.now() / 1000) - 60;
        const endTs = startTs + 3600;
        const qKeyTime = `${startTs};${endTs}`;

        const signKey = hmacSha1Hex(secretKey, qKeyTime);
        const httpString = `delete\n/${objectKey}\n\nhost=${cosHost}\n`;
        const sha1Http = bytesToHex(sha1Bytes(utf8Bytes(httpString)));
        const stringToSign = `sha1\n${qKeyTime}\n${sha1Http}\n`;
        const signature = hmacSha1Hex(signKey, stringToSign);

        return `https://${cosHost}/${objectKey}`
            + `?q-sign-algorithm=sha1`
            + `&q-ak=${encodeURIComponent(secretId)}`
            + `&q-sign-time=${encodeURIComponent(qKeyTime)}`
            + `&q-key-time=${encodeURIComponent(qKeyTime)}`
            + `&q-header-list=host`
            + `&q-url-param-list=`
            + `&q-signature=${signature}`;
    }

    if (provider === "aliyun" || provider === "oss") {
        const accessKeyId = env("OSS_ACCESS_KEY_ID");
        const accessKeySecret = env("OSS_ACCESS_KEY_SECRET");
        const bucket = env("OSS_BUCKET");
        const endpoint = stripSchemeAndSlash(env("OSS_ENDPOINT"));
        if (!accessKeyId || !accessKeySecret || !bucket || !endpoint) return null;

        const ossHost = endpoint.startsWith(`${bucket}.`) ? endpoint : `${bucket}.${endpoint}`;
        const expires = Math.floor(Date.now() / 1000) + 3600;
        const stringToSign = `DELETE\n\n\n${expires}\n/${bucket}/${objectKey}`;
        const signature = bytesToBase64(hmacSha1Bytes(accessKeySecret, stringToSign));

        return `https://${ossHost}/${objectKey}`
            + `?OSSAccessKeyId=${encodeURIComponent(accessKeyId)}`
            + `&Expires=${expires}`
            + `&Signature=${encodeURIComponent(signature)}`;
    }

    if (provider === "qiniu" || provider === "kodo") {
        const accessKey = env("QINIU_ACCESS_KEY");
        const secretKey = env("QINIU_SECRET_KEY");
        const bucket = env("QINIU_BUCKET");
        const region = env("QINIU_REGION");
        const s3Endpoint = stripSchemeAndSlash(env("QINIU_S3_ENDPOINT"));
        if (!accessKey || !secretKey || !bucket || !region) return null;

        const s3Host = s3Endpoint || `s3.${region}.qiniucs.com`;
        const now = new Date();
        const yyyy = now.getUTCFullYear();
        const mm = String(now.getUTCMonth() + 1).padStart(2, "0");
        const dd = String(now.getUTCDate()).padStart(2, "0");
        const hh = String(now.getUTCHours()).padStart(2, "0");
        const mi = String(now.getUTCMinutes()).padStart(2, "0");
        const ss = String(now.getUTCSeconds()).padStart(2, "0");
        const dateStamp = `${yyyy}${mm}${dd}`;
        const amzDate = `${dateStamp}T${hh}${mi}${ss}Z`;
        const credentialScope = `${dateStamp}/${region}/s3/aws4_request`;

        const queryParams = [
            ["X-Amz-Algorithm", "AWS4-HMAC-SHA256"],
            ["X-Amz-Credential", `${accessKey}/${credentialScope}`],
            ["X-Amz-Date", amzDate],
            ["X-Amz-Expires", "3600"],
            ["X-Amz-SignedHeaders", "host"],
        ].sort((a, b) => (a[0] < b[0] ? -1 : a[0] > b[0] ? 1 : 0));

        const canonicalQuery = queryParams
            .map(([k, v]) => `${rfc3986Encode(k)}=${rfc3986Encode(v)}`)
            .join("&");

        const canonicalUri = `/${bucket}/${objectKey}`;
        const canonicalHeaders = `host:${s3Host}\n`;
        const canonicalRequest = `DELETE\n${canonicalUri}\n${canonicalQuery}\n${canonicalHeaders}\nhost\nUNSIGNED-PAYLOAD`;
        const canonicalHash = bytesToHex(sha256Bytes(utf8Bytes(canonicalRequest)));
        const stringToSign = `AWS4-HMAC-SHA256\n${amzDate}\n${credentialScope}\n${canonicalHash}`;

        const kDate = hmacSha256Bytes(utf8Bytes(`AWS4${secretKey}`), utf8Bytes(dateStamp));
        const kRegion = hmacSha256Bytes(kDate, utf8Bytes(region));
        const kService = hmacSha256Bytes(kRegion, utf8Bytes("s3"));
        const kSigning = hmacSha256Bytes(kService, utf8Bytes("aws4_request"));
        const signature = bytesToHex(hmacSha256Bytes(kSigning, utf8Bytes(stringToSign)));

        return `https://${s3Host}${canonicalUri}?${canonicalQuery}&X-Amz-Signature=${signature}`;
    }

    return null;
}

function deleteObjectByKey(app, objectKey) {
    const deleteUrl = buildSignedDeleteUrl(objectKey);
    if (!deleteUrl) return;
    try {
        const res = $http.send({
            url: deleteUrl,
            method: "DELETE",
            timeout: 8,
        });
        if (res.statusCode >= 200 && res.statusCode < 300) return;
        if (res.statusCode === 404) return;
        app.logger().warn("storage cleanup DELETE non-2xx", "key", objectKey, "status", res.statusCode, "raw", res.raw);
    } catch (err) {
        app.logger().warn("storage cleanup DELETE exception", "key", objectKey, "error", String(err));
    }
}

function cleanupUrls(app, rawUrls) {
    const expanded = expandMediaUrls(rawUrls);
    if (expanded.length === 0) return;

    const keys = [];
    const seenKeys = new Set();
    for (let i = 0; i < expanded.length; i++) {
        const key = extractManagedObjectKey(expanded[i]);
        if (key && !seenKeys.has(key)) {
            seenKeys.add(key);
            keys.push(key);
        }
    }

    for (let i = 0; i < keys.length; i++) {
        const key = keys[i];
        if (!isObjectKeyStillReferenced(app, key)) {
            deleteObjectByKey(app, key);
        }
    }
}

function auditCosImageSync(app, objectKey) {
    const provider = (env("STORAGE_PROVIDER") || "tencent").toLowerCase();
    if (provider !== "tencent" && provider !== "cos") {
        return { ok: true, passed: true, skipped: true };
    }

    const secretId = env("COS_SECRET_ID");
    const secretKey = env("COS_SECRET_KEY");
    const bucket = env("COS_BUCKET");
    const region = env("COS_REGION");
    if (!secretId || !secretKey || !bucket || !region) {
        return { ok: true, passed: true, skipped: true };
    }

    const cosHost = `${bucket}.cos.${region}.myqcloud.com`;
    const startTs = Math.floor(Date.now() / 1000) - 60;
    const endTs = startTs + 3600;
    const qKeyTime = `${startTs};${endTs}`;

    const signKey = hmacSha1Hex(secretKey, qKeyTime);
    const httpString = `get\n/${objectKey}\nci-process=sensitive-content-recognition\nhost=${cosHost}\n`;
    const sha1Http = bytesToHex(sha1Bytes(utf8Bytes(httpString)));
    const stringToSign = `sha1\n${qKeyTime}\n${sha1Http}\n`;
    const signature = hmacSha1Hex(signKey, stringToSign);

    const auditUrl = `https://${cosHost}/${objectKey}`
        + `?ci-process=sensitive-content-recognition`
        + `&q-sign-algorithm=sha1`
        + `&q-ak=${encodeURIComponent(secretId)}`
        + `&q-sign-time=${encodeURIComponent(qKeyTime)}`
        + `&q-key-time=${encodeURIComponent(qKeyTime)}`
        + `&q-header-list=host`
        + `&q-url-param-list=ci-process`
        + `&q-signature=${signature}`;

    try {
        const res = $http.send({
            url: auditUrl,
            method: "GET",
            timeout: 10,
        });

        if (res.statusCode === 403) {
            deleteObjectByKey(app, objectKey);
            return {
                ok: true,
                passed: false,
                skipped: false,
                message: "图片未通过内容安全审核，已拦截上传",
            };
        }

        if (res.statusCode >= 200 && res.statusCode < 300) {
            const rawXml = String(res.raw || "");
            const hitResult = /<Result>\s*[12]\s*<\/Result>/i.test(rawXml);
            const hitFlag = /<HitFlag>\s*[12]\s*<\/HitFlag>/i.test(rawXml);
            if (hitResult || hitFlag) {
                deleteObjectByKey(app, objectKey);
                return {
                    ok: true,
                    passed: false,
                    skipped: false,
                    message: "图片包含违法违规或敏感信息，已拦截上传",
                };
            }
            return { ok: true, passed: true, skipped: false, message: "" };
        }

        app.logger().warn("COS sync audit non-2xx", "key", objectKey, "status", res.statusCode, "raw", res.raw);
        return { ok: false, passed: true, skipped: true };
    } catch (err) {
        app.logger().warn("COS sync audit exception", "key", objectKey, "error", String(err));
        return { ok: false, passed: true, skipped: true };
    }
}

module.exports = {
    parseUrlArray,
    expandMediaUrls,
    diffRemovedUrls,
    extractManagedObjectKey,
    cleanupUrls,
    auditCosImageSync,
};
