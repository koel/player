# Koel Player [![Unit Tests](https://github.com/koel/player/actions/workflows/unit.yml/badge.svg)](https://github.com/koel/player/actions/workflows/unit.yml)

![Project banner with app screenshots](https://user-images.githubusercontent.com/8056274/126907246-9fa5c3c7-6bf1-4733-b36b-7b35d2db0bf6.jpg)

The mobile app for Koel, which provides a complete mobile app experience and doesn't have the 
[limitations](https://docs.koel.dev/#mobile-support-and-limitation) of the mobile web version. 
Supports both iOS and Android.

## Download

[<img src="https://user-images.githubusercontent.com/8056274/126906876-acd3784c-c984-40e0-a7f5-6d2a8194d294.png" height=64>](https://apps.apple.com/de/app/koel-player/id1576886982?l=en)
[<img src="https://user-images.githubusercontent.com/8056274/128632258-2077abef-7d99-4299-a286-ae13a3df6dca.png" height=64>](https://play.google.com/store/apps/details?id=phanan.koel.app)

You can, of course, build the project and install the app on your own.

## Contribution

- `shared/` – Kotlin Multiplatform code (models, API, state) for both apps. Test with `./gradlew :shared:iosSimulatorArm64Test`.
- `ios/` – the SwiftUI app. Open `ios/KoelPlayer.xcodeproj` in Xcode 26+. Building it needs a JDK; set `JAVA_HOME` or install Android Studio.
- `android/` – the Jetpack Compose app. Build with `./gradlew :android:assembleDebug`.

Koel uses flutter version 3.7.12, which can be obtained by cloning the [Flutter GitHub](https://github.com/flutter/flutter) and using `git checkout 3.7.12`. The flutter/bin folder will have the flutter binaries available. 

## License

MIT.
