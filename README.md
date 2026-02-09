# gal — Simple fast Android gallery

간단한 이미지/동영상 갤러리 샘플(Compose 기반).

구성
- `app/src/main/java/com/example/gal` — 소스 코드
- 주요 파일: `MainActivity.kt`, `MediaStoreRepository.kt`, `VideoPlayerActivity.kt`

실행
1. Android Studio에서 이 폴더를 열고 Gradle 동기화 후 빌드.
2. 권한(읽기 미디어)을 부여하면 앱이 로컬 이미지를 빠르게 그리드 표시.

명령(터미널):
```bash
# If you have the Gradle wrapper (recommended):
./gradlew assembleRelease

# Or with system Gradle installed:
gradle assembleRelease
```

Generated APK path (optimized release build): `app/build/outputs/apk/release/app-release.apk`

Notes:
- The project disables ExoPlayer in favor of the platform `VideoView` to keep APK size smaller.
- Release build enables R8 code shrinking and resource shrinking; the release is signed with the debug signing config for easy testing (not for Play Store use).

- 참고: Android SDK/플러그인 버전에 따라 `build.gradle`의 AGP/Kotlin 버전을 조정 필요할 수 있음.
