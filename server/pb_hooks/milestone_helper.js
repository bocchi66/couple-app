function pad2(n) {
    return String(n).padStart(2, "0");
}

function formatUtcDate(d) {
    return `${d.getUTCFullYear()}-${pad2(d.getUTCMonth() + 1)}-${pad2(d.getUTCDate())}`;
}

function parseUtcDate(str) {
    const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(str || "").trim());
    if (!m) return null;
    const y = Number(m[1]);
    const mo = Number(m[2]);
    const da = Number(m[3]);
    const dt = new Date(Date.UTC(y, mo - 1, da));
    if (dt.getUTCFullYear() !== y || dt.getUTCMonth() !== mo - 1 || dt.getUTCDate() !== da) {
        return null;
    }
    return { y, m: mo, d: da, utcMs: dt.getTime() };
}

function safeSolarYmd(year, month, day) {
    const maxDay = new Date(Date.UTC(year, month, 0)).getUTCDate();
    const clampedDay = Math.min(day, maxDay);
    return `${year}-${pad2(month)}-${pad2(clampedDay)}`;
}

function seedInitialMilestonesIfNeeded(dbApp, coupleRecord) {
    if (!coupleRecord) return;
    if (coupleRecord.getBool("milestones_seeded")) return;

    const startRaw = String(coupleRecord.getString("start_date") || "").trim();
    const start = parseUtcDate(startRaw);
    if (!start) return;

    let existingAnns = [];
    try {
        existingAnns = dbApp.findRecordsByFilter(
            "anniversaries",
            "couple = {:cid}",
            "-id",
            500,
            0,
            { cid: coupleRecord.id }
        ) || [];
    } catch (_) {
        existingAnns = [];
    }

    if (existingAnns.some((r) => Boolean(r.getBool("is_milestone")))) {
        coupleRecord.set("milestones_seeded", true);
        dbApp.save(coupleRecord);
        return;
    }

    const now = new Date();
    const todayUtcMs = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
    const todayStr = `${now.getFullYear()}-${pad2(now.getMonth() + 1)}-${pad2(now.getDate())}`;

    let elapsedYears = now.getFullYear() - start.y;
    if (
        now.getMonth() + 1 < start.m ||
        (now.getMonth() + 1 === start.m && now.getDate() < start.d)
    ) {
        elapsedYears -= 1;
    }
    if (elapsedYears < 0) elapsedYears = 0;

    let nextAnniversaryYear = elapsedYears + 1;
    if (elapsedYears >= 1 && safeSolarYmd(start.y + elapsedYears, start.m, start.d) === todayStr) {
        nextAnniversaryYear = elapsedYears;
    }
    nextAnniversaryYear = Math.min(Math.max(nextAnniversaryYear, 1), 100);

    const candidates = [];
    for (let yr = 1; yr <= nextAnniversaryYear; yr++) {
        candidates.push({
            title: `在一起 ${yr} 周年`,
            date: safeSolarYmd(start.y + yr, start.m, start.d),
        });
    }

    const diffDays = Math.floor((todayUtcMs - start.utcMs) / 86400000);
    const currentDays = start.utcMs > todayUtcMs ? 1 : diffDays + 1;
    const nextThousandIdx = Math.min(Math.floor((currentDays - 1) / 1000) + 1, 40);
    for (let idx = 1; idx <= nextThousandIdx; idx++) {
        const targetDays = idx * 1000;
        const targetDate = new Date(start.utcMs + (targetDays - 1) * 86400000);
        candidates.push({
            title: `在一起第 ${targetDays} 天`,
            date: formatUtcDate(targetDate),
        });
    }

    const existingDates = new Set(existingAnns.map((r) => String(r.getString("date") || "").trim()));
    const existingTitles = new Set(existingAnns.map((r) => String(r.getString("title") || "").trim()));
    const annCol = dbApp.findCollectionByNameOrId("anniversaries");

    for (const item of candidates) {
        if (existingDates.has(item.date) || existingTitles.has(item.title)) {
            continue;
        }
        const rec = new Record(annCol);
        rec.set("couple", coupleRecord.id);
        rec.set("title", item.title);
        rec.set("date", item.date);
        rec.set("is_lunar", false);
        rec.set("yearly", false);
        rec.set("is_milestone", true);
        rec.set("pinned", false);
        rec.set("sort_order", 0);
        dbApp.save(rec);
        existingDates.add(item.date);
        existingTitles.add(item.title);
    }

    coupleRecord.set("milestones_seeded", true);
    dbApp.save(coupleRecord);
}

module.exports = {
    seedInitialMilestonesIfNeeded,
};
