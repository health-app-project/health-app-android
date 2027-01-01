# health-app-android

A personal health app for Android 9 or later. Open **About** from the home screen to see the app and Rust core versions.

## Build and check

```sh
git clone --recurse-submodules https://github.com/health-app-project/health-app-android.git
cd health-app-android
```

For an existing clone, run `git submodule update --init --recursive`.

Use JDK 25, [Android SDK Platform 37.0](https://developer.android.com/about/versions/17/setup-sdk), Build Tools 36.0.0 and Android NDK `28.2.13676358`. Install the NDK side by side in the SDK and set `ANDROID_HOME` to the SDK location. Use an SDK path without spaces and install Perl with its core modules and Make to build SQLCipher and OpenSSL from source.

Install [Rustup](https://rustup.rs/) and put its Cargo bin directory on `PATH`. Running Cargo in `health-core` selects the pinned Rust toolchain and installs the four Android targets.

```sh
(cd health-core && cargo --version &&
  cargo install --locked --version 4.1.2 cargo-ndk &&
  cargo install --locked --version 0.31.2 --features cli --bin uniffi-bindgen uniffi)
```

Gradle builds the Rust library from the submodule and generates the Kotlin bindings. Start an emulator or connect an Android device before installing the app.

```sh
./gradlew check
./gradlew installDebug
```

Run the Android Keystore, encrypted database, and synthetic Health Connect import tests on a connected emulator with `./gradlew connectedDebugAndroidTest`.

## Health Connect

Grant the desired read permissions from the home screen. The app refreshes the last 30 local calendar days, including today, whenever it returns to the foreground. With history permission it also imports older data on the first successful import of each type and covers missed days after a longer gap.

Distances are split using recorded outdoor and indoor cycling sessions. A ride without a cycling session and other sports remain in the non-cycling total. Both distances keep their previous values if exercise sessions cannot be read.

After changing `design/tokens.json`, run `./gradlew generateDesignTokens` and commit the regenerated files with the tokens.

## License

[GNU Affero General Public License v3.0](LICENSE)
