---
name: deploy
description: >-
  Commit pending Android work, bump versionName/versionCode in
  app/build.gradle.kts, push the branch and open a PR. Merging to main makes
  GitHub Actions build and publish the android-vX.Y.Z release. Use when the
  user says /deploy, deploy, deploy android, "commit and push", or asks to
  ship/release (Thai: ดีพลอย, อัปเดตขึ้นโปรด).
---

# Deploy (Android — ctk-apps)

Run end-to-end without asking for confirmation of each step.

Backend / web live in https://github.com/chatethakhun/st-achievement — do not
rebuild API or bump web versions from this repo.

## 1. Inspect

In parallel:

- `git status`
- `git diff` and `git diff --staged`
- `git log -5 --oneline`
- `git status -sb` (ahead/behind)

Do not commit secrets (`.env`, credentials, keystores, `local.properties`).

## Version component

When bumping, choose **major**, **minor**, or **patch** from the pending diff. Do not ask. If the user already named a version (`2.0.0`) or a component (“minor”), use that.

Read the latest matching tag: `git tag -l "android-v*" --sort=-v:refname`. If none exist, the version stays **`1.0.0`**. That first tag is the baseline; do not bump it.

Otherwise take `MAJOR.MINOR.PATCH` from the tag and apply exactly one step:

- **major** → `MAJOR+1.0.0`
- **minor** → `MAJOR.MINOR+1.0`
- **patch** → `MAJOR.MINOR.PATCH+1`

Use the highest component that fits. Major wins over minor, minor over patch.

**major** — existing users or already-shipped clients break:

- Removed or renamed a screen or setting people already use
- API request or response change that the current build cannot call
- Auth, storage, or saved-data change that invalidates sessions or local data

**minor** — new behavior, and the previous release still works:

- New screen, flow, or user-facing feature
- New setting, filter, or action

**patch** — same behavior:

- Bug fix
- Layout, spacing, copy, or translation
- Refactor or dependency bump that does not change behavior
- Workflow, docs, or deploy-only edits

In the report, name the component and the reason in one sentence.

## 2. Version bump (before commit)

1. Read latest tag: `git tag -l "android-v*" --sort=-v:refname`
2. Choose major, minor, or patch with **Version component**
3. Compute `versionCode = major*10000 + minor*100 + patch` (same as `.github/workflows/android-release.yml`)
4. Update defaults in `app/build.gradle.kts`:

```kotlin
versionCode = (findProperty("versionCode") as String?)?.toIntOrNull() ?: <CODE>
versionName = (findProperty("versionName") as String?) ?: "<X.Y.Z>"
```

## 3. Commit (if dirty)

Follow the repo git commit protocol (status/diff/log, PowerShell-safe message, no secrets). Include the bumped `app/build.gradle.kts`.

If the working tree is clean aside from the version bump, still commit the bump.

## 4. Push branch

```powershell
git push -u origin HEAD
```

No force-push. No `--no-verify`. No amend unless normal amend rules apply.

## 5. Release

Do **not** push a tag. Releases are automatic:

- Opening a PR runs `.github/workflows/android-build.yml` (compiles the release build).
- Merging to `main` runs `.github/workflows/android-release.yml`, which reads the
  `versionName` default from `app/build.gradle.kts`, builds the signed APK and creates
  the `android-vX.Y.Z` tag and GitHub Release. If that tag already exists the run is
  skipped, so every PR that should ship must carry the version bump from step 2.

Open the PR (`gh pr create`) and merge only when the user asks; watch the release run
after the merge. A manual `android-vX.Y.Z` tag push still triggers the same release
workflow if one is ever needed.

## 6. Report

Return briefly:

- Commit hash / message (or “nothing to commit”)
- Branch push result
- Whether `versionName` / `versionCode` were bumped (new values, major/minor/patch + reason)
- PR link, and after a merge whether the Android Release run succeeded and published `android-vX.Y.Z`
