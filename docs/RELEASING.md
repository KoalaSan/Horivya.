# Releasing Horivya

Horivya is distributed only through GitHub Releases as a signed APK. There is no Google Play build.

## What happens on every push to `main`

The [Release workflow](../.github/workflows/release.yml) runs two jobs:

1. **Test, lint and build** — unit tests, Android Lint, the offline-manifest check, debug and instrumented-test builds.
2. **Sign and publish** (only on `main` of this repository, never for forks or pull requests):
   1. work out the version (below);
   2. check existing releases (idempotency and downgrade protection, below);
   3. decode the keystore from secrets into the runner's temporary directory and check alias and passwords;
   4. build the release APK with R8 and resource shrinking, signed with the release key;
   5. verify the APK: signature scheme v2+, not a debug certificate, application id `com.horivya.app`,
      expected `versionName`/`versionCode`, and no network-state, Wi-Fi-state, broad storage or advertising-ID
      permission (`INTERNET` is allowed for the update check);
   6. compute the SHA-256, write release notes from the commits since the previous tag;
   7. create the tag and GitHub Release with `Horivya-vX.Y.N-release.apk` and its `.sha256` file;
   8. delete the keystore from the runner.

Pull requests and other branches run [CI](../.github/workflows/ci.yml) without any secrets.

## Versioning

| | Value | Example |
| --- | --- | --- |
| versionCode | `VERSION_CODE_OFFSET + github.run_number` of the Release workflow | `42` |
| versionName | `MAJOR.MINOR.versionCode` (`1.0` today) | `1.0.42` |
| Tag | `v` + versionName | `v1.0.42` |
| APK | `Horivya-<tag>-release.apk` | `Horivya-v1.0.42-release.apk` |

- The run number grows by one for every new run of the Release workflow, so each push to `main` gets a new, higher
  version and Android can always update.
- **Reruns are idempotent.** Re-running a run keeps its run number, so it produces the same tag. If that release
  already has its APK and checksum, the job ends successfully without publishing; if a previous attempt failed after
  creating the release, the missing files are uploaded again.
- **No downgrades.** If a release with a higher version code already exists (for example an old run re-run days later),
  the job ends without publishing.
- **No version-bump commits.** Nothing is committed back to the repository, so there are no release loops.
- `versionCode` is checked to stay within Android's limit (≤ 2,100,000,000).
- Local builds need no CI variables: they are `1.0.0-dev` with versionCode `1`. You can override with
  `-Phorivya.versionCode=… -Phorivya.versionName=…` or the `HORIVYA_VERSION_CODE`/`HORIVYA_VERSION_NAME`
  environment variables. `./gradlew printVersion` shows the values.
- To start a new major or minor line, change `HORIVYA_MAJOR`/`HORIVYA_MINOR` in the workflow's environment (they
  default to 1 and 0). If the workflow file is ever renamed or recreated (run numbers restart at 1), set
  `VERSION_CODE_OFFSET` to the last published versionCode so codes keep increasing.

## Alpha releases and the 1.0.0 scheme

The builds Koala actually installs come from the
[Alpha release workflow](../.github/workflows/alpha-release.yml) on `master`: a release APK (not debuggable, minified) signed with the
persistent alpha key, keeping the `com.horivya.app.debug` application id so it updates in place and the
Google OAuth client keeps working, published as a GitHub pre-release. Publishing one is: bump `version.properties` in the repository root
(`versionCode`, `versionName`, `releaseTag`), add `docs/releases/<tag>.md`, push to `master`.
The workflow reads the version from `version.properties` and triggers on changes to it or to
`docs/releases/**`. For tested signed candidates, prefer publishing the exact candidate APK and checksum first, then reconcile metadata. The read-only release-plan job validates that an existing alpha tag has the expected title, both uploaded assets and their SHA-256 digests; it skips the signing/build/publish job entirely for a complete release. An incomplete tag or an API error fails closed, never overwriting or rebuilding it. Only a verified 404 permits a new build. See [ALPHA-CANDIDATE.md](ALPHA-CANDIDATE.md).

Until 0.0.52 the display version and the tag were the same string (`0.0.52-alpha`, tag `v0.0.52-alpha`,
versionCode 52). That cannot express 1.0.0: the update check reads the tag's last number as the versionCode, so a
`v1.0.0` tag would be code 0 and never offered over 0.0.52. Since 1.0.0 the two are separate:

| | Value | 1.0.0 example |
| --- | --- | --- |
| `versionName` | Display version: Android `versionName`, APK name, release title | `1.0.0` |
| `versionCode` | Android `versionCode`; must grow with every release | `100` |
| `releaseTag` | Git tag; its last number **is** the versionCode | `v1.0.100-alpha` |
| Release title | Exactly `Horivya <versionName>` | `Horivya 1.0.0` |
| APK | `Horivya-v<versionName>.apk` (+ `.sha256`) | `Horivya-v1.0.4.apk` |
| Notes | `docs/releases/<tag>.md`, in Spanish | `docs/releases/v1.0.100-alpha.md` |

Rules that keep updates working:

- **The tag's last number must equal `versionCode`** and be higher than every previous release
  (52 → 100 → 101 → …). The first two numbers of the tag stay `1.0` while the display version is `1.0.x`.
- **The title must stay exactly `Horivya X.Y.Z`.** Installed apps take the version they *show* in the update
  popup from the release title when it matches that shape (`ReleaseParser.displayName`), so users see 1.0.0,
  never 1.0.100-alpha. A title that does not match falls back to the tag, as old releases (`Horivya
  v0.0.52-alpha`) still do.
- Next alpha after 1.0.0, for example 1.0.1: `HORIVYA_VERSION_NAME: 1.0.1`, `HORIVYA_VERSION_CODE: '101'`,
  `HORIVYA_RELEASE_TAG: v1.0.101-alpha`, notes in `docs/releases/v1.0.101-alpha.md`. A display 1.1.0 would be
  code 110, tag `v1.0.110-alpha`, title `Horivya 1.1.0` — the tag's first numbers do not need to follow the
  display version, only its last number matters.
- The release stays a **pre-release** with the `-alpha` tag suffix: alpha-channel builds list recent releases and
  offer `-alpha` pre-releases; the suffix is what marks a pre-release as offerable to them. Since 1.0.4 the
  published build is a release build; the alpha channel is `BuildConfig.ALPHA_UPDATES`, not `DEBUG`.

## Signing

Required repository secrets (Settings → Secrets and variables → Actions):

| Secret | Content |
| --- | --- |
| `SIGNING_KEYSTORE_BASE64` | the release keystore, Base64 encoded (`base64 -w0 release.jks`) |
| `SIGNING_STORE_PASSWORD` | keystore password |
| `SIGNING_KEY_ALIAS` | key alias |
| `SIGNING_KEY_PASSWORD` | key password |

- Secrets are passed only to the steps that need them and are never printed.
- The workflow fails if any secret is missing or the key cannot be used, so an unsigned or debug-signed APK is never
  published.
- Keep the keystore backed up offline. If it is lost, existing users cannot update and would have to uninstall
  (losing data unless they exported a backup).

### Signing a release locally (optional)

Create `keystore.properties` in the project root (it is git-ignored):

```properties
storeFile=/absolute/path/to/release.jks
storePassword=…
keyAlias=…
keyPassword=…
```

then run `./gradlew :app:assembleRelease`.

## Concurrency

Release runs share one concurrency group per branch with `cancel-in-progress: false`: a release in progress always
finishes. GitHub keeps at most one run waiting; if several pushes arrive during a release, only the newest waits and
the intermediate ones are skipped. That newest run builds a commit that contains all earlier ones, so nothing is lost.

## How the app finds new releases

Installed apps with the update check turned on read the releases of `KoalaSan/Horivya.` (the default
`horivya.updateRepo`) when the app opens and every few hours in the background (a notification announces a new
version once; tapping it opens the app and the popup). Release builds read `/releases/latest` and only offer stable releases;
alpha-channel builds (`ALPHA_UPDATES`) list recent releases and also offer `-alpha` pre-releases. They offer a release when its tag's
last number (the versionCode) is higher than their own, show its release notes in the popup, and link **Download**
to the first `.apk` asset (falling back to the release page). The version named in the popup comes from the
release title when it is exactly `Horivya X.Y.Z` (so 1.0.0, not the `v1.0.100-alpha` tag that encodes code 100),
falling back to the tag for older releases. Alpha release notes live in `docs/releases/<tag>.md`; the alpha
workflow publishes them with the release so the popup shows them.
Forks set `-Phorivya.updateRepo=owner/name` (or `horivya.updateRepo` in `gradle.properties`) to check their own
releases.

## Checking a release

```bash
sha256sum -c Horivya-v1.0.42-release.apk.sha256
apksigner verify --print-certs Horivya-v1.0.42-release.apk   # compare the certificate SHA-256 with the release notes
```
