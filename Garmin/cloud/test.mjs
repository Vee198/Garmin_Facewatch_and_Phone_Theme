// node test.mjs - checks the calendar reader and the expense store without touching the internet
import assert from "node:assert/strict";
import worker, { readIcs } from "./worker.js";
const at = (d, h, m = 0) => Date.UTC(2026, 11, d, h - 7, m) / 1000;
const ICS = `BEGIN:VCALENDAR
VERSION:2.0
BEGIN:VTIMEZONE
TZID:SE Asia Standard Time
BEGIN:STANDARD
DTSTART:16010101T000000
TZOFFSETFROM:+0700
TZOFFSETTO:+0700
END:STANDARD
END:VTIMEZONE
BEGIN:VEVENT
UID:a
DTSTART;TZID=SE Asia Standard Time:20261223T140000
SUMMARY:ประชุมงบ 🎉 ปี 70
END:VEVENT
BEGIN:VEVENT
UID:b
DTSTART:20261223T020000Z
SUMMARY:UTC call
END:VEVENT
BEGIN:VEVENT
UID:c
DTSTART;TZID=SE Asia Standard Time:20250101T100000
RRULE:FREQ=WEEKLY;BYDAY=WE,FR
EXDATE;TZID=SE Asia Standard Time:20261225T100000
SUMMARY:Weekly
END:VEVENT
BEGIN:VEVENT
UID:c
RECURRENCE-ID;TZID=SE Asia Standard Time:20261223T100000
DTSTART;TZID=SE Asia Standard Time:20261223T160000
SUMMARY:Weekly moved
END:VEVENT
BEGIN:VEVENT
UID:d
DTSTART;VALUE=DATE:20261224
SUMMARY:All day
END:VEVENT
BEGIN:VEVENT
UID:e
DTSTART:20261224T090000
STATUS:CANCELLED
SUMMARY:Cancelled
END:VEVENT
BEGIN:VEVENT
UID:f
DTSTART:20261224T090000
SUMMARY:Floating
END:VEVENT
BEGIN:VEVENT
UID:g
DTSTART:20200101T090000Z
SUMMARY:Old
END:VEVENT
END:VCALENDAR`.replace(/\n/g, "\r\n");
const got = readIcs(ICS, at(22, 21), at(29, 21)).sort((a, b) => a[1] - b[1]);
assert.deepEqual(got, [["UTC call", at(23, 9)], ["ประชุมงบ ปี 70", at(23, 14)], ["Weekly moved", at(23, 16)], ["Floating", at(24, 9)]]);

const kv = new Map();
const env = { TOKEN: "secret", ICS_URL: "webcal://x/y.ics", STATUS_KV: {
  get: async (k, t) => { const v = kv.get(k)?.v ?? null; return v && t === "json" ? JSON.parse(v) : v; },
  put: async (k, v, o) => void kv.set(k, { v, metadata: o?.metadata }),
  list: async ({ prefix }) => ({ keys: [...kv].filter(([k]) => k.startsWith(prefix)).map(([name, o]) => ({ name, metadata: o.metadata })), list_complete: true }) } };
const call = (p, o = {}, auth = "Bearer secret") => worker.fetch(new Request("https://w" + p, { ...o, headers: auth ? { authorization: auth } : {} }), env);
globalThis.fetch = async () => new Response(ICS); Date.now = () => at(22, 21) * 1000;
assert.equal((await call("/next", {}, "")).status, 401);
assert.equal((await call("/next?token=secret", {}, "")).status, 401);
assert.equal((await call("/status?token=secret", {}, "")).status, 200);
assert.equal((await worker.fetch(new Request("https://w/status?token=undefined"), {})).status, 401);
assert.equal((await (await call("/next")).json()).n.length, 4);
globalThis.fetch = async () => new Response("", { status: 500 }); Date.now = () => at(23, 10) * 1000;
assert.deepEqual((await (await call("/next")).json()).n.map((e) => e[0]), ["ประชุมงบ ปี 70", "Weekly moved", "Floating"]);
const e = { id: "1-1", t: at(22, 12, 30), c: "cat", a: 350 };
for (let i = 0; i < 2; i++) assert.equal((await call("/spend", { method: "POST", body: JSON.stringify(e) })).status, 200);
assert.equal((await call("/spend", { method: "POST", body: '{"a":"x"}' })).status, 400);
const csv = await (await call("/spend.csv?m=2026-12", {}, "Basic " + btoa("me:secret"))).text();
assert.ok(csv.includes("2026-12-22,12:30,แมว,350,1-1")); assert.equal(csv.trim().split("\r\n").length, 2);
console.log("cloud tests passed");
