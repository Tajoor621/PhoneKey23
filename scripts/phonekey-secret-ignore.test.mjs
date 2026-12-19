import test from "node:test";
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";

test("G20: private profiles and signing artifacts are ignored at both project levels", () => {
  for (const dir of ["", "phonekey/", "nested/", "phonekey/nested/"]) {
    for (const name of ["disposable.conf", "local.properties", "test.jks", "test.keystore", "test.p12", "profiles.json", "profiles-export.json", "phonekey-profiles-export.json", ".env"]) {
      const path = dir + name;
      assert.equal(spawnSync("git", ["check-ignore", "--quiet", "--no-index", "--", path]).status, 0, `${path} must be ignored`);
    }
  }
});
