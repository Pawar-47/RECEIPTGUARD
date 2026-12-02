# Releasing ReceiptGuard

The application is released from this repository: every push builds it, and a version tag
builds, signs and attaches the artifacts to a GitHub release. The Play Console upload is a
draft, so nothing reaches testers until it is published there by hand.

## Version numbers

Two properties in `gradle.properties` carry the version, and the release workflow overrides
both from the tag it builds:

```properties
receiptguard.versionCode=1
receiptguard.versionName=1.0.0
```

`versionCode` must grow with every upload to the Play Console. Tagging `v1.1.0` sets the name
to `1.1.0` and the code to the workflow run number, which only ever grows.

## Signing, once per machine

The key is never in the repository: `.gitignore` keeps `keystore.properties` and every
`*.jks` and `*.keystore` file out of it.

```bash
keytool -genkeypair -v \
  -keystore receiptguard-release.jks \
  -alias receiptguard \
  -keyalg RSA -keysize 4096 -validity 10000
```

Then write `keystore.properties` at the project root:

```properties
storeFile=../receiptguard-release.jks
storePassword=…
keyAlias=receiptguard
keyPassword=…
```

`./gradlew assembleRelease bundleRelease` then produces a signed APK and AAB. Without that file the
release is unsigned, and on CI a throwaway development key is generated for the run instead: the APK it
signs installs on a device for testing, but Play only accepts the real key. Keep that key and its
passwords somewhere safe and private: an app already in Play keeps working only while it is signed with
the same key, and Play will not accept a replacement key for an existing listing.

## Signing on CI

Add four repository secrets (Settings → Secrets and variables → Actions):

| Secret | Value |
| --- | --- |
| `RECEIPTGUARD_KEYSTORE_BASE64` | the key file, `base64 < receiptguard-release.jks` |
| `RECEIPTGUARD_STORE_PASSWORD` | the store password |
| `RECEIPTGUARD_KEY_ALIAS` | `receiptguard` |
| `RECEIPTGUARD_KEY_PASSWORD` | the key password |

The Release workflow writes them into the runner's own `keystore.properties` and deletes it with
the runner. Without the secrets it generates a throwaway key for that run instead, so the APK still
installs, and it says so in the log.

The workflow sets up JDK 17 and Gradle exactly as `Debug build and tests` does, so the release is
configured on the same toolchain as every other build.

For the Play upload, add one more secret, `RECEIPTGUARD_PLAY_SERVICE_ACCOUNT`: the JSON of a
Google Cloud service account that has been granted access to ReceiptGuard in the Play Console
(Users and permissions → Invite new users → App permissions → Release to production). Without
it the bundle simply stays in the run's artifacts.

## Cutting a release

Either path works, and neither needs a build or a tag made by hand:

- **A tag.** Any tag is published as its own release — `alpha` becomes `alpha`, `v1.1.0` becomes
  `v1.1.0` — so tagging is all it takes, and the version name drops a leading `v`.
- **A push to `main`.** Every push publishes its own release, `v<receiptguard.versionName>+<run
  number>`, with a fresh APK and AAB, using the run number as the version code, so the newest
  signed build is always a new entry on the Releases page.

The Release workflow builds once, in the same job that decides, and then:

- `gh release create` makes the release and attaches the APK and AAB with generated notes; when the
  release already exists its artifacts are replaced instead;
- the bundle is uploaded to Play as a **draft** on the `production` track when a service account is
  configured;
- the APK and AAB are also left as the `receiptguard-<tag>` artifact on the run.

Both paths can be re-run by hand from the Actions tab.

## Before the first Play upload

The listing needs these, all once:

- The app itself created in the Play Console, with the package name `com.receiptguard`.
- A privacy policy URL — publish `docs/PRIVACY_POLICY.md` somewhere public.
- The Data safety form, drawn from `docs/PLAY_DATA_SAFETY.md`.
- A content rating, the target audience, and the store listing (icon, screenshots, description).
- The three Pro products, described in the README; the app reads its records without them.

## What each workflow does

| Workflow | Trigger | Result |
| --- | --- | --- |
| `android.yml` | every push to `main` and every pull request | `Debug build and tests`; on a pull request also `Release build (minified)` |
| `release.yml` | every push to `main`, every tag, or by hand | the version check, then one minified release, published with its APK and AAB, and uploaded to Play as a draft |
