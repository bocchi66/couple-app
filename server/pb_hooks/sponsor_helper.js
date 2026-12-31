/// <reference path="../pb_data/types.d.ts" />

function normalizeEmail(raw) {
    return String(raw || "").trim().toLowerCase();
}

function parseBadgeList(raw) {
    const parts = String(raw || "").split(/[,，\n\r]+/);
    const seen = {};
    const list = [];
    for (let i = 0; i < parts.length; i++) {
        const item = parts[i].trim();
        if (!item || seen[item]) continue;
        seen[item] = true;
        list.push(item);
    }
    return list;
}

function formatBadgeList(list) {
    const out = [];
    const seen = {};
    for (let i = 0; i < (list || []).length; i++) {
        const item = String(list[i] || "").trim();
        if (!item || seen[item]) continue;
        seen[item] = true;
        out.push(item);
    }
    return out.join(",");
}

function findSponsorRecordsByEmail(app, rawEmail) {
    const email = normalizeEmail(rawEmail);
    if (!email) return [];

    let matched = [];
    try {
        matched = app.findRecordsByFilter(
            "sponsors",
            "email = {:email}",
            "-updated,-id",
            50,
            0,
            { email }
        ) || [];
    } catch (_) {
        matched = [];
    }
    if (matched.length > 0) return matched;

    // 兼容历史大小写不一致的数据做一次兜底比对
    try {
        const allRows = app.findRecordsByFilter("sponsors", "id != ''", "-updated,-id", 2000, 0) || [];
        for (let i = 0; i < allRows.length; i++) {
            if (normalizeEmail(allRows[i].getString("email")) === email) {
                matched.push(allRows[i]);
            }
        }
    } catch (_) {}

    return matched;
}

function getSponsorStatusByEmail(app, rawEmail) {
    const rows = findSponsorRecordsByEmail(app, rawEmail);
    const mergedBadges = [];
    const seen = {};
    for (let i = 0; i < rows.length; i++) {
        const rowBadges = parseBadgeList(rows[i].getString("badge_text"));
        for (let j = 0; j < rowBadges.length; j++) {
            const b = rowBadges[j];
            if (!seen[b]) {
                seen[b] = true;
                mergedBadges.push(b);
            }
        }
    }
    return {
        isPro: rows.length > 0,
        badges: mergedBadges,
        badgeText: mergedBadges.join(","),
    };
}

function hasSponsorByEmail(app, rawEmail) {
    return getSponsorStatusByEmail(app, rawEmail).isPro;
}

function syncUserProByEmail(app, rawEmail, removedBadgeText) {
    const email = normalizeEmail(rawEmail);
    if (!email) return { isPro: false, badgeText: "" };

    const status = getSponsorStatusByEmail(app, email);
    const sponsorBadgeSet = {};
    for (let i = 0; i < status.badges.length; i++) {
        sponsorBadgeSet[status.badges[i]] = true;
    }

    const removedSet = {};
    const prevRemovedList = parseBadgeList(removedBadgeText);
    for (let i = 0; i < prevRemovedList.length; i++) {
        if (!sponsorBadgeSet[prevRemovedList[i]]) {
            removedSet[prevRemovedList[i]] = true;
        }
    }

    let matchedUsers = [];
    try {
        matchedUsers = app.findRecordsByFilter(
            "users",
            "email = {:email}",
            "",
            20,
            0,
            { email }
        ) || [];
    } catch (_) {
        matchedUsers = [];
    }

    if (matchedUsers.length === 0) {
        try {
            const single = app.findAuthRecordByEmail("users", email);
            if (single) matchedUsers = [single];
        } catch (_) {}
    }

    let finalBadge = status.badgeText;
    for (let i = 0; i < matchedUsers.length; i++) {
        const user = matchedUsers[i];
        let changed = false;

        if (user.getBool("is_pro") !== status.isPro) {
            user.set("is_pro", status.isPro);
            changed = true;
        }

        const existingUserBadges = parseBadgeList(user.getString("badge_text"));
        const keptUserBadges = [];
        for (let j = 0; j < existingUserBadges.length; j++) {
            const b = existingUserBadges[j];
            if (!removedSet[b]) {
                keptUserBadges.push(b);
            }
        }
        // 保留用户在 users 表手动授予的铭牌，并合并 sponsors 表中的所有铭牌
        const nextFormatted = formatBadgeList(keptUserBadges.concat(status.badges));
        const currentFormatted = formatBadgeList(existingUserBadges);
        if (nextFormatted !== currentFormatted) {
            user.set("badge_text", nextFormatted);
            changed = true;
        }
        finalBadge = nextFormatted;

        if (changed) {
            app.save(user);
        }
    }

    return {
        isPro: status.isPro,
        badgeText: finalBadge,
    };
}

module.exports = {
    normalizeEmail,
    parseBadgeList,
    formatBadgeList,
    getSponsorStatusByEmail,
    hasSponsorByEmail,
    syncUserProByEmail,
};
