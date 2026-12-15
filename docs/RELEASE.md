# Release and staging process

UniMate has two shipped surfaces: the Android app and the web PWA (GitHub Pages, `web/`).
Only the web PWA has a staging step. Merging to `main` publishes it to the public site.

## 1. Staging (every pull request)

`web-pr.yml` runs on every PR to `main`:

- Web unit tests, module syntax checks, esbuild bundle, manifest check.
- Browser tests (Playwright, phone viewport) against the `web/` folder.
- Version guard: a change under `web/` must bump `web/version.js`.
- Preview artifact `unimate-web-preview-<PR number>` containing the exact `web/` folder that would be published.
- On failure, `playwright-report-<PR number>` is uploaded.

To try a PR build: open the PR's Actions run, download the `unimate-web-preview-<n>` artifact, unzip it, and serve it locally with any static server (for example `npx serve .`). The app must be served over `http://localhost` or `https`, because the service worker needs a secure context.

## 2. Release checklist (merge to `main`)

Merging to `main` deploys to GitHub Pages through `pages.yml`. Before merging:

- [ ] PR checks are green (Web PR checks and Android CI).
- [ ] `web/version.js` has the new `UNIMATE_WEB_VERSION` (semver: patch for fixes, minor for features, major for breaking data changes).
- [ ] `README.md` or `docs/` mention any user-visible change.
- [ ] Data changes: the IndexedDB or localStorage migration is tested, and an old backup still imports.
- [ ] Shared fixtures (`shared/fixtures/academic.json`) and design tokens (`shared/design/tokens.json`) still pass.
- [ ] Explicit approval from the maintainer to merge. Do not use auto-merge.

After merging:

- [ ] The `Deploy UniMate Web PWA to GitHub Pages` run succeeds.
- [ ] `https://thepoo7an.github.io/Unimate/version.js` shows the new version (wait a few minutes; GitHub Pages and browsers cache aggressively, so add a query string when checking).
- [ ] Open the live site once, on a phone-sized window: the bottom navigation and dashboard load, with no error banner.

## 3. Versioning

- Web version: `web/version.js`, shown in Settings. Bumped in every PR that changes `web/`.
- Android version: `app/build.gradle.kts`. Bumped in every Android release.
- The web and Android versions are independent.

## 4. Rollback

The web PWA is static. To roll back a bad release:

1. Revert the merge commit on `main` with a new PR (`git revert -m 1 <merge sha>`), then merge it with the same approval rule.
2. The Pages workflow redeploys the previous `web/` folder automatically.
3. Service workers on user devices update within one reload. The update banner in the app prompts users to reload.

Do not force-push `main`. Do not rewrite published history.

## 5. Android

Android releases are built locally or in Android CI, not published by these workflows. The Android design source of truth is `app/src/main/java/com/thepoo7an/unimate/presentation/theme/Color.kt`. `shared/design/tokens.json` mirrors it, and `web/tests/design-parity.test.mjs` fails on any drift.

## 6. Android R8 and size

- Release builds use R8 (code shrinking, obfuscation) and resource shrinking. Keep rules are in `app/proguard-rules.pro`.
- Each CI run (`ci.yml`, job `release-size`) builds the release APK with and without R8 and writes the size comparison to the run summary. It also uploads `mapping.txt` as the `unimate-r8-mapping` artifact.
- To deobfuscate a release crash, use the `mapping.txt` from the same build with `retrace`.
- To build a non-R8 baseline locally: `./gradlew assembleRelease -Punimate.disableR8=true`.
