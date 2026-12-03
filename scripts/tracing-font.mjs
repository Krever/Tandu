// Builds the font that draws the letters of the Letter Tracing sheets.
//
//   node scripts/tracing-font.mjs          Build the font again.
//   node scripts/tracing-font.mjs --check  Fail if the font is out of date.
//
// The font is Andika Bold (SIL, OFL), a font made for children who learn to
// read and write: one-storey a and g, and clearly different I, l and 1. The
// script cuts it down to the Latin letters of the app languages. Thus every
// printer prints the same letter shapes.
//
// The build needs `uv` (https://docs.astral.sh/uv/). The check does not.
import { execFileSync } from "node:child_process";
import { createHash } from "node:crypto";
import fs from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const outDir = path.join(root, "fonts");
const cacheDir = path.join(root, "node_modules/.cache/tracing-font");
const fontFile = path.join(outDir, "tracing.woff2");
const manifestFile = path.join(outDir, "tracing.txt");
const licenseFile = path.join(outDir, "Andika-OFL.txt");

const sources = {
  font: "https://github.com/google/fonts/raw/main/ofl/andika/Andika-Bold.ttf",
  license: "https://github.com/google/fonts/raw/main/ofl/andika/OFL.txt",
};

// Basic Latin, Latin-1 Supplement and Latin Extended-A: the letters of all
// app languages (Polish, German, Spanish, French) and of most names.
const unicodes = "U+0020-007E,U+00A0-017F";

async function manifest() {
  const data = await fs.readFile(fontFile).catch(() => null);
  const hash = data ? createHash("sha256").update(data).digest("hex") : "missing";
  return `# tracing.woff2 sha256 ${hash}\n# ${sources.font}\n${unicodes}\n`;
}

if (process.argv.includes("--check")) {
  const current = await fs.readFile(manifestFile, "utf8").catch(() => "");
  if (current !== (await manifest())) {
    console.error("Tracing font is out of date. Run: npm run fonts:tracing");
    process.exit(1);
  }
  console.log("Tracing font is up to date.");
  process.exit(0);
}

async function download(name, url) {
  const file = path.join(cacheDir, name);
  try {
    await fs.access(file);
    return file;
  } catch {
    // Not in the cache.
  }
  const res = await fetch(url);
  if (!res.ok) throw new Error(`Download failed (${res.status}): ${url}`);
  const data = Buffer.from(await res.arrayBuffer());
  // Write to a temporary file first. An interrupted download must not leave
  // a cut-off file in the cache.
  await fs.writeFile(`${file}.part`, data);
  await fs.rename(`${file}.part`, file);
  return file;
}

await fs.mkdir(outDir, { recursive: true });
await fs.mkdir(cacheDir, { recursive: true });
const src = await download("Andika-Bold.ttf", sources.font);
execFileSync(
  "uvx",
  ["--from", "fonttools[woff]", "pyftsubset", src, `--unicodes=${unicodes}`, "--flavor=woff2", "--layout-features=*", `--output-file=${fontFile}`],
  { stdio: ["ignore", "inherit", "inherit"] },
);
await fs.copyFile(await download("OFL.txt", sources.license), licenseFile);
await fs.writeFile(manifestFile, await manifest());
console.log(`Tracing font built: ${(await fs.stat(fontFile)).size} bytes.`);
