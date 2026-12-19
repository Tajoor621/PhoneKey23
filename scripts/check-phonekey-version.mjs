// Require a new versionCode relative to the nearest reachable production tag.
import { execFileSync } from "node:child_process";
import { readFileSync } from "node:fs";

const path = "phonekey/app/build.gradle.kts";
const semverTag = /^v\d+\.\d+\.\d+$/;
const git = (...args) => execFileSync("git", args, { encoding: "utf8", stdio: ["ignore", "pipe", "pipe"] }).trim();
function version(text) {
  const code = /^\s*versionCode\s*=\s*(\d+)\s*$/m.exec(text)?.[1];
  const name = /^\s*versionName\s*=\s*"(\d+\.\d+\.\d+)"\s*$/m.exec(text)?.[1];
  if (!code || !name || !Number.isSafeInteger(Number(code)) || Number(code) <= 0)
    throw new Error("Cannot read a valid versionCode and versionName.");
  return { code: Number(code), name };
}
try {
  const current = version(readFileSync(path, "utf8"));
  const heading = /^##\s+(\d+\.\d+\.\d+)\b/m.exec(readFileSync("CHANGELOG.md", "utf8"))?.[1];
  if (heading !== current.name) throw new Error("versionName must match the latest CHANGELOG version.");
  const atHead = git("tag", "--points-at", "HEAD").split("\n").filter(tag => semverTag.test(tag));
  if (atHead.some(tag => tag !== "v" + current.name)) throw new Error("Release tag does not match versionName.");
  // Find the closest release in ancestry, excluding debug/QA tags and the release being built.
  const tagList = git("tag", "--merged", "HEAD").split("\n").filter(tag => semverTag.test(tag) && !atHead.includes(tag));
  const tags = tagList.flatMap(tag => ({ tag, distance: Number(git("rev-list", "--count", `${tag}..HEAD`)) }));
  tags.sort((a, b) => a.distance - b.distance || b.tag.localeCompare(a.tag, undefined, { numeric: true }));
  if (tags.length) {
    const last = tags[0].tag;
    const previous = version(git("show", `${last}:${path}`));
    if (current.code <= previous.code) throw new Error(`versionCode must increase relative to ${last} (${previous.code}).`);
    console.log(`Version ${current.name} (${current.code}) exceeds ${last} (${previous.code}); CHANGELOG matches.`);
  } else {
    console.log("No preceding production tag; CHANGELOG matches.");
  }
} catch (error) {
  console.error(error instanceof Error ? error.message : String(error));
  process.exitCode = 1;
}
