// cloud/worker.js — Cloudflare Worker: data pipe for the Garmin watch
//
//   GET  /next                 → {"n":[["title", start epoch], ...]}  next 5 appointments, read from your own calendar's ICS link
//   POST /spend  {id,t,c,a}    → stores one expense (from the SpendCat widget)
//   GET  /spend.csv?m=2026-12  → that month's expenses, opens in Excel (browser asks: any user name, password = token)
//   GET|PUT /status            → old status store for Facewatch (push_status.py)
//   GET  /lunch?lat=..&lon=..  → top-3 nearby restaurants (needs secret GOOGLE_PLACES_KEY)
//
// Setup: double-click SETUP_CLOUD.bat. Secrets: TOKEN, ICS_URL (several links: separate with a space).
import ICAL from "ical.js";

const BKK = 7 * 3600;                                   // Bangkok, no daylight saving
const json = (o, status = 200) => new Response(JSON.stringify(o), { status, headers: { "content-type": "application/json", "cache-control": "no-store" } });

function allowed(request, url, env) {
  if (!env.TOKEN) return false;
  const h = request.headers.get("authorization") ?? "";
  if (h === "Bearer " + env.TOKEN) return true;
  if (h.startsWith("Basic ")) { try { return atob(h.slice(6)).split(":").slice(1).join(":") === env.TOKEN; } catch { return false; } }
  return ["/status", "/lunch"].includes(url.pathname) && url.searchParams.get("token") === env.TOKEN;    // older watch apps
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url), path = url.pathname, method = request.method;
    if (!allowed(request, url, env))
      return new Response("forbidden", { status: 401, headers: path === "/spend.csv" ? { "www-authenticate": 'Basic realm="SpendCat"' } : {} });

    if (path === "/next" && method === "GET") return json({ n: await nextEvents(env, Math.floor(Date.now() / 1000)) });
    if (path === "/spend" && method === "POST") return addSpend(request, env);
    if (path === "/spend.csv" && method === "GET") return spendCsv(url, env);
    if (path === "/lunch") return lunch(url, env);
    if (path === "/status" && method === "PUT") {
      const body = await request.text();
      try { JSON.parse(body); } catch { return new Response("bad json", { status: 400 }); }
      await env.STATUS_KV.put("status", body);
      return new Response("ok");
    }
    if (path === "/status" && method === "GET")
      return new Response((await env.STATUS_KV.get("status")) ?? "{}", { headers: { "content-type": "application/json", "cache-control": "no-store" } });
    return new Response("not found", { status: 404 });
  },
};

// ---- /next : appointments ----
async function nextEvents(env, now) {
  const links = (env.ICS_URL ?? "").split(/\s+/).filter(Boolean);
  if (!links.length) return [];
  const saved = await env.STATUS_KV.get("ics", "json");           // [[title, epoch], ...] for 7 days, refreshed every 10 minutes
  let list = saved?.list;
  if (!saved || now - saved.at > 600) {
    try {
      const texts = await Promise.all(links.map(async (l) => {
        const r = await fetch(l.replace(/^webcal:/, "https:"));
        if (!r.ok) throw new Error("calendar " + r.status);
        return r.text();
      }));
      list = texts.flatMap((t) => readIcs(t, now - 3600, now + 7 * 86400)).sort((a, b) => a[1] - b[1]).slice(0, 60);
      await env.STATUS_KV.put("ics", JSON.stringify({ at: now, list }));
    } catch (e) { console.log(String(e)); list ??= []; }          // calendar down: keep the last good list
  }
  return list.filter((e) => e[1] > now - 300).slice(0, 5);
}

const clean = (s) => (s ?? "").replace(/[^\x20-\x7E\u0E01-\u0E3A\u0E40-\u0E59]/g, "").replace(/\s+/g, " ").trim().slice(0, 28) || "Busy";

export function readIcs(text, from, to) {
  // keep only events that can matter, so big calendars stay fast
  const t = text.replace(/\r?\n[ \t]/g, "");
  const day = new Date((from - 86400) * 1000).toISOString().slice(0, 10).replace(/-/g, "");
  const zones = t.match(/BEGIN:VTIMEZONE[\s\S]*?END:VTIMEZONE/g) ?? [];
  const events = (t.match(/BEGIN:VEVENT[\s\S]*?END:VEVENT/g) ?? []).filter((e) => {
    const rule = e.match(/\nRRULE[^\n]*/)?.[0];
    if (rule) { const u = rule.match(/UNTIL=(\d{8})/); return !u || u[1] >= day; }
    return (e.match(/\nDTSTART[^:\n]*:(\d{8})/)?.[1] ?? "0") >= day || /\nRECURRENCE-ID/.test(e);
  });
  const cal = new ICAL.Component(ICAL.parse(["BEGIN:VCALENDAR", "VERSION:2.0", ...zones, ...events, "END:VCALENDAR"].join("\r\n").replace(/\r?\n/g, "\r\n")));
  for (const z of cal.getAllSubcomponents("vtimezone")) ICAL.TimezoneService.register(z);
  const all = cal.getAllSubcomponents("vevent").map((c) => new ICAL.Event(c));
  const moved = all.filter((e) => e.isRecurrenceException());
  const epoch = (time) => time.zone === ICAL.Timezone.localTimezone ? time.toUnixTime() - BKK : time.toUnixTime();     // no zone given = Bangkok
  const out = [], done = new Set();
  const add = (item, start) => {
    if (start.isDate) return;                                      // all-day entries are not appointments
    if (item.component.getFirstPropertyValue("status") === "CANCELLED") return;
    const e = epoch(start), key = item.uid + e;
    if (e >= from && e <= to && !done.has(key)) { done.add(key); out.push([clean(item.summary), e]); }
  };
  for (const ev of all) {
    if (ev.isRecurrenceException()) continue;
    if (!ev.isRecurring()) { add(ev, ev.startDate); continue; }
    for (const m of moved) if (m.uid === ev.uid) ev.relateException(m);
    const it = ev.iterator();
    for (let n = 0, next; n < 8000 && (next = it.next()); n++) {
      const e = epoch(next);
      if (e > to + 7 * 86400) break;
      if (e < from - 7 * 86400) continue;
      const d = ev.getOccurrenceDetails(next);
      add(d.item, d.startDate);
    }
  }
  return out;
}

// ---- /spend : expenses, one KV record each, so the same tap sent twice is stored once ----
async function addSpend(request, env) {
  let b; try { b = await request.json(); } catch { return json({ error: "bad json" }, 400); }
  const t = Number(b.t), a = Number(b.a), c = String(b.c ?? "").replace(/[^a-z]/g, "").slice(0, 12), id = String(b.id ?? "").replace(/[^0-9a-z-]/gi, "").slice(0, 24);
  if (!Number.isFinite(t) || t < 1.7e9 || !Number.isFinite(a) || a === 0 || Math.abs(a) > 1e6 || !c || !id) return json({ error: "bad entry" }, 400);
  const d = new Date((t + BKK) * 1000).toISOString();
  await env.STATUS_KV.put(`spend:${d.slice(0, 7)}:${id}`, "", { metadata: { d: d.slice(0, 10), h: d.slice(11, 16), c, a, id } });
  return json({ ok: 1 });
}

const TH = { food: "ข้าว", coffee: "กาแฟ", travel: "เดินทาง", shop: "ของใช้", cat: "แมว", other: "อื่นๆ" };
async function spendCsv(url, env) {
  const m = url.searchParams.get("m") ?? new Date(Date.now() + BKK * 1000).toISOString().slice(0, 7);
  if (!/^\d{4}-\d{2}$/.test(m)) return new Response("use ?m=2026-12", { status: 400 });
  const rows = []; let cursor;
  do { const l = await env.STATUS_KV.list({ prefix: `spend:${m}:`, cursor }); rows.push(...l.keys.map((k) => k.metadata)); cursor = l.list_complete ? null : l.cursor; } while (cursor);
  rows.sort((x, y) => (x.d + x.h).localeCompare(y.d + y.h));
  const csv = "\uFEFFวันที่,เวลา,หมวด,บาท,รหัสรายการ\r\n" + rows.map((r) => [r.d, r.h, TH[r.c] ?? r.c, r.a, r.id].join(",")).join("\r\n") + "\r\n";
  return new Response(csv, { headers: { "content-type": "text/csv; charset=utf-8", "content-disposition": `attachment; filename="spend_${m}.csv"`, "cache-control": "no-store" } });
}

// ---- /lunch : popular restaurants within 800 m, scored by rating x log(reviews) ----
function haversine(la1, lo1, la2, lo2) {
  const R = 6371000, rad = (x) => (x * Math.PI) / 180;
  const a = Math.sin(rad(la2 - la1) / 2) ** 2 +
            Math.cos(rad(la1)) * Math.cos(rad(la2)) * Math.sin(rad(lo2 - lo1) / 2) ** 2;
  return Math.round(2 * R * Math.asin(Math.sqrt(a)));
}

async function lunch(url, env) {
  const lat = parseFloat(url.searchParams.get("lat"));
  const lon = parseFloat(url.searchParams.get("lon"));
  if (!isFinite(lat) || !isFinite(lon)) return new Response("bad coords", { status: 400 });
  const r = await fetch("https://places.googleapis.com/v1/places:searchNearby", {
    method: "POST",
    headers: {
      "content-type": "application/json",
      "X-Goog-Api-Key": env.GOOGLE_PLACES_KEY,
      "X-Goog-FieldMask": "places.displayName,places.rating,places.userRatingCount,places.location,places.primaryTypeDisplayName",
    },
    body: JSON.stringify({
      includedTypes: ["restaurant"],
      maxResultCount: 20,
      rankPreference: "POPULARITY",
      languageCode: "en",
      locationRestriction: { circle: { center: { latitude: lat, longitude: lon }, radius: 800 } },
    }),
  });
  if (!r.ok) return new Response("places error " + r.status, { status: 502 });
  const places = (await r.json()).places ?? [];
  const out = places
    .filter((p) => p.rating && p.userRatingCount >= 5)
    .map((p) => {
      let name = (p.displayName?.text ?? "").replace(/[^\x20-\x7E]/g, "").trim();   // watch fonts: ASCII only
      if (!name) name = p.primaryTypeDisplayName?.text ?? "Restaurant";
      return {
        n: name.slice(0, 24),
        d: haversine(lat, lon, p.location.latitude, p.location.longitude),
        r: Math.round(p.rating * 10) / 10,
        s: p.rating * Math.log(p.userRatingCount + 1),
      };
    })
    .sort((a, b) => b.s - a.s)
    .slice(0, 3)
    .map(({ s, ...rest }) => rest);
  return new Response(JSON.stringify({ p: out }), {
    headers: { "content-type": "application/json", "cache-control": "no-store" },
  });
}
