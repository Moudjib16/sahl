# Releasing

Release builds are shrunk with R8 and signed with a key that isn't in the repository.

## Locally

Put a `keystore.properties` file in the project root (it's ignored by git):

```properties
storeFile=/path/to/sahl-release.jks
storePassword=...
keyAlias=sahl
keyPassword=...
```

Then `./gradlew assembleGithubRelease` writes the signed GitHub APK to `app/build/outputs/apk/github/release/` (with the optional daily GitHub update check), and `./gradlew assembleFdroidRelease` writes the zero-network-permission F-Droid APK to `app/build/outputs/apk/fdroid/release/`. Without `keystore.properties` both builds still work, producing unsigned APKs.

## In CI

CI reads the same values from the `SAHL_KEYSTORE_BASE64`, `SAHL_KEYSTORE_PASSWORD`, `SAHL_KEY_ALIAS` and `SAHL_KEY_PASSWORD` repository secrets. Pushing a tag such as `v1.0.0` runs the tests, builds the signed APK and attaches it to a GitHub release.
