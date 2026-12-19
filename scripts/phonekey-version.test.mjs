import test from "node:test";
import assert from "node:assert/strict";
import { mkdtempSync, mkdirSync, writeFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { fileURLToPath } from "node:url";
import { spawnSync, execFileSync } from "node:child_process";

const script = fileURLToPath(new URL("./check-phonekey-version.mjs", import.meta.url));
function fixture(t) {
  const dir = mkdtempSync(join(tmpdir(), "phonekey-version-"));
  t.after(() => rmSync(dir, { recursive: true, force: true }));
  const git = (...args) => execFileSync("git", args, { cwd: dir, stdio: "ignore" });
  git("init", "-q");
  git("config", "user.name", "Test");
  git("config", "user.email", "test@localhost");
  mkdirSync(join(dir, "phonekey/app"), { recursive: true });
  const version = (code, name, notes = name) => {
    writeFileSync(join(dir, "phonekey/app/build.gradle.kts"), `versionCode = ${code}\nversionName = "${name}"\n`);
    writeFileSync(join(dir, "CHANGELOG.md"), `# Changelog\n\n## ${notes} — release\n\nTest.\n`);
  };
  const commit = () => { git("add", "."); git("commit", "-qm", "test"); };
  version(5, "1.2.0"); commit(); git("tag", "v1.2.0");
  const run = () => spawnSync(process.execPath, [script], { cwd: dir, encoding: "utf8" });
  return { version, commit, git, run };
}
test("G21 rejects an unchanged or decreased versionCode", t => {
  const f = fixture(t);
  for (const n of [4, 5]) {
    f.version(n, "1.2.1"); f.commit();
    const r = f.run(); assert.equal(r.status, 1); assert.match(r.stderr, /versionCode must increase/);
  }
});
test("G21 ignores QA tags and accepts an increment and matching changelog", t => {
  const f = fixture(t);
  f.version(6, "1.2.1"); f.commit(); f.git("tag", "debug-v1.2.1-abc123");
  assert.equal(f.run().status, 0);
  f.git("tag", "v1.2.1");
  assert.equal(f.run().status, 0, "release tag compares against its preceding release");
});
test("G21 rejects versionName not matching the current changelog", t => {
  const f = fixture(t);
  f.version(6, "1.2.1", "1.2.2"); f.commit();
  const r = f.run(); assert.equal(r.status, 1); assert.match(r.stderr, /CHANGELOG/);
});
