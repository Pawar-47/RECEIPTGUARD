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

`./gradlew assembleRelease bundleRelease` then produces a signed APK and AAB. Without that
file the same commands still succeed and produce unsigned artifacts, which is what CI does.

Keep the key and its passwords somewhere safe and private: an app already in Play keeps working
only while it is signed with the same key, and Play will not accept a replacement key for an
existing listing.

## Signing on CI

Add four repository secrets (Settings → Secrets and variables → Actions):

| Secret | Value |
| --- | --- |
| `RECEIPTGUARD_KEYSTORE_BASE64` | the key file, `base64 < receiptguard-release.jks` |
| `RECEIPTGUARD_STORE_PASSWORD` | the store password |
| `RECEIPTGUARD_KEY_ALIAS` | `receiptguard` |
| `RECEIPTGUARD_KEY_PASSWORD` | the key password |

The Release workflow writes them into the runner's own `keystore.properties` and deletes it with
the runner. Without the secrets it warns and builds unsigned artifacts.

For the Play upload, add one more secret, `RECEIPTGUARD_PLAY_SERVICE_ACCOUNT`: the JSON of a
Google Cloud service account that has been granted access to ReceiptGuard in the Play Console
(Users and permissions → Invite new users → App permissions → Release to production). Without
it the bundle simply stays in the run's artifacts.

## Cutting a release

Nothing has to be tagged by hand: the workflow creates the tag and the release from the
version it builds.

1. Bump `receiptguard.versionName` in `gradle.properties` (and leave `versionCode`, which the
   workflow takes from its run number).
2. Merge to `main`. The Release workflow then:
   - sees that no `v<version>` release exists yet and builds it,
   - builds `assembleRelease bundleRelease` with that version,
   - uploads `receiptguard-<version>` (APK and AAB) to the run,
   - publishes the GitHub release `v<version>` with the artifacts and generated notes,
     creating the tag itself,
   - uploads the bundle to Play as a **draft** on the `production` track when a service account
     is configured.

Every later push to `main` with the same version builds nothing, because the release already
exists; a `v*` tag releases its version directly, and both paths can be re-run by hand from the
Actions tab.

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
| `android.yml` | every push to `main` and every pull request | two parallel jobs: the debug APK with the unit tests, and an unsigned release APK from `assembleRelease` |
| `release.yml` | a `v*` tag, or by hand | signed APK and AAB, a GitHub release, and a draft Play upload when a service account is configured |
