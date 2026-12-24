// setup.mjs - one-time cloud setup, run by SETUP_CLOUD.bat. Safe to run again (it keeps the token and the KV store).
import { spawnSync } from "node:child_process";
import { existsSync, readFileSync, writeFileSync } from "node:fs";
import { randomBytes } from "node:crypto";
import { createInterface } from "node:readline/promises";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url)); process.chdir(here);
const win = process.platform === "win32";
function run(args, { input, show = false } = {}) {
  const r = spawnSync("npx", ["wrangler", ...args], { shell: win, encoding: "utf8", input, stdio: show ? "inherit" : ["pipe", "pipe", "pipe"] });
  const out = (r.stdout ?? "") + (r.stderr ?? "");
  if (r.status !== 0) { console.error(out); throw new Error("wrangler " + args[0] + " failed"); }
  return out;
}
const rl = createInterface({ input: process.stdin, output: process.stdout });
try {
  if (!existsSync("node_modules/ical.js") || !existsSync("node_modules/wrangler")) {
    console.log("1/6 Installing...");
    if (spawnSync("npm", ["install", "--no-audit", "--no-fund"], { shell: win, stdio: "inherit" }).status !== 0) throw new Error("npm install failed");
  }
  console.log("2/6 Cloudflare sign-in (a browser page may open)");
  if (/not authenticated/i.test(run(["whoami"]))) run(["login"], { show: true });

  let toml = readFileSync("wrangler.toml", "utf8");
  if (toml.includes("PASTE_KV_NAMESPACE_ID_HERE")) {
    console.log("3/6 Creating the data store");
    const id = run(["kv", "namespace", "create", "STATUS_KV"]).match(/[0-9a-f]{32}/)?.[0];
    if (!id) throw new Error("could not read the KV id");
    toml = toml.replace("PASTE_KV_NAMESPACE_ID_HERE", id); writeFileSync("wrangler.toml", toml);
  } else console.log("3/6 Data store is ready");

  console.log("4/6 Uploading the Worker");
  const url = run(["deploy"]).match(/https:\/\/[^\s]+\.workers\.dev/)?.[0];
  if (!url) throw new Error("could not read the Worker address");

  console.log("5/6 Secrets");
  const token = existsSync(".token") ? readFileSync(".token", "utf8").trim() : randomBytes(24).toString("hex");
  writeFileSync(".token", token); run(["secret", "put", "TOKEN"], { input: token });
  const ics = (await rl.question("Paste your calendar's secret ICS link (Enter = skip / keep the old one): ")).trim();
  if (ics) { if (!/^(https|webcal):\/\//.test(ics)) throw new Error("the link must start with https:// or webcal://"); run(["secret", "put", "ICS_URL"], { input: ics }); }

  console.log("6/6 Writing Config.mc for the watch apps");
  for (const app of ["CatFace", "SpendCat"]) {
    const f = join(here, "..", app, "source", "Config.mc");
    const bg = app === "CatFace" ? "(:background) " : "";
    writeFileSync(f, `// Config.mc - written by cloud/SETUP_CLOUD.bat. Keep it private: the token opens your data.\nimport Toybox.Lang;\n\n${bg}const CLOUD_URL   = "${url}";\n${bg}const CLOUD_TOKEN = "${token}";\n`);
  }
  await new Promise((r) => setTimeout(r, 5000));
  const res = await fetch(url + "/next", { headers: { authorization: "Bearer " + token } }).catch(() => ({ ok: false, status: "nothing yet" }));
  const n = res.ok ? (await res.json()).n.length : null;
  console.log(n === null ? `The Worker answered ${res.status}. Wait a minute and run this again.` : `\nDONE. Upcoming appointments found: ${n}`);
  console.log(`Expenses for Excel: ${url}/spend.csv   (any user name, password = the text in cloud\\.token)`);
  console.log("Now build CatFace and SpendCat again (Monkey C: Build for Device) and copy the new .prg files to the watch.");
} catch (e) { console.error("\nSTOPPED: " + e.message); process.exitCode = 1; } finally { rl.close(); }
