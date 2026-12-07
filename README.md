# health-app-android

A minimal Android app for the personal health project. It opens to an empty screen that follows the system theme. It requires Android 9 or later.

## Build and check

Use JDK 25 and [Android SDK Platform 37.0](https://developer.android.com/about/versions/17/setup-sdk) with Build Tools 36.0.0. Set `ANDROID_HOME` to the SDK location.

```sh
./gradlew check
./gradlew installDebug
```

After changing `design/tokens.json`, run `./gradlew generateDesignTokens` and commit the regenerated files with the tokens.

## License

[GNU Affero General Public License v3.0](LICENSE)
