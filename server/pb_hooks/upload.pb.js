/// <reference path="../pb_data/types.d.ts" />

// POST /api/upload/sign
// 签发腾讯云 COS 预签名 PUT URL，供客户端直传图片
routerAdd("POST", "/api/upload/sign", (e) => {
    const auth = e.auth;
    if (!auth) {
        return e.unauthorizedError("请先登录", null);
    }

    const coupleId = auth.getString("couple");
    if (!coupleId) {
        return e.badRequestError("请先完成伴侣绑定后再上传图片", null);
    }

    const secretId = String($os.getenv("COS_SECRET_ID") || "").trim();
    const secretKey = String($os.getenv("COS_SECRET_KEY") || "").trim();
    const bucket = String($os.getenv("COS_BUCKET") || "").trim();
    const region = String($os.getenv("COS_REGION") || "").trim();
    const cdnDomain = String($os.getenv("COS_CDN_DOMAIN") || "").trim();

    if (!secretId || !secretKey || !bucket || !region) {
        return e.json(503, {
            code: 503,
            message: "服务端尚未配置腾讯云 COS（请在 server/.env 填写 COS_SECRET_ID / COS_SECRET_KEY / COS_BUCKET / COS_REGION）",
        });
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

    function bytesToHex(bytes) {
        let s = "";
        for (let i = 0; i < bytes.length; i++) {
            s += (bytes[i] < 16 ? "0" : "") + bytes[i].toString(16);
        }
        return s;
    }

    function hmacSha1Hex(keyStr, msgStr) {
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
        return bytesToHex(sha1Bytes(oPad.concat(inner)));
    }

    function randomToken(len) {
        const chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        let res = "";
        for (let i = 0; i < len; i++) {
            res += chars.charAt(Math.floor(Math.random() * chars.length));
        }
        return res;
    }

    const body = e.requestInfo().body || {};
    const rawExt = String(body.ext || "jpg").trim().toLowerCase();
    const ext = ["jpg", "jpeg", "png", "webp"].includes(rawExt) ? rawExt : "jpg";
    const contentType = ext === "png" ? "image/png" : ext === "webp" ? "image/webp" : "image/jpeg";

    const now = new Date();
    const yyyy = now.getFullYear();
    const mm = String(now.getMonth() + 1).padStart(2, "0");
    const objectKey = `${coupleId}/${yyyy}/${mm}/${randomToken(24)}.${ext}`;

    const cosHost = `${bucket}.cos.${region}.myqcloud.com`;
    const startTs = Math.floor(Date.now() / 1000) - 60;
    const endTs = startTs + 3600;
    const qKeyTime = `${startTs};${endTs}`;

    const signKey = hmacSha1Hex(secretKey, qKeyTime);
    const httpString = `put\n/${objectKey}\n\nhost=${cosHost}\n`;
    const sha1Http = bytesToHex(sha1Bytes(utf8Bytes(httpString)));
    const stringToSign = `sha1\n${qKeyTime}\n${sha1Http}\n`;
    const signature = hmacSha1Hex(signKey, stringToSign);

    const uploadUrl = `https://${cosHost}/${objectKey}`
        + `?q-sign-algorithm=sha1`
        + `&q-ak=${encodeURIComponent(secretId)}`
        + `&q-sign-time=${encodeURIComponent(qKeyTime)}`
        + `&q-key-time=${encodeURIComponent(qKeyTime)}`
        + `&q-header-list=host`
        + `&q-url-param-list=`
        + `&q-signature=${signature}`;

    const cleanCdn = cdnDomain.replace(/^https?:\/\//, "").replace(/\/+$/, "");
    const publicBase = cleanCdn ? `https://${cleanCdn}` : `https://${cosHost}`;
    const publicUrl = `${publicBase}/${objectKey}`;

    return e.json(200, {
        key: objectKey,
        upload_url: uploadUrl,
        public_url: publicUrl,
        content_type: contentType,
    });
}, $apis.requireAuth());
