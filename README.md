# Sereno

Sereno is a minimalist Android launcher built with Kotlin and Jetpack Compose. Keep a few favorite apps and widgets on your home screen, then swipe up to search everything else.

## Features

- **Home screen** — Choose the grid size, pin and rename shortcuts, resize Android widgets, and show or hide the clock and status bar.
- **App drawer** — Search by name, browse alphabetically, or use a grid. Choose whether to show recent apps, labels, and the keyboard when the drawer opens.
- **Appearance** — Follow the system theme or choose light or dark mode. Apply an icon pack, dim the wallpaper, and adjust the drawer tint.
- **Hidden apps** — Long-press an app in the drawer to hide it. You can require authentication to open the hidden apps list. This only controls visibility inside Sereno.
- **Gestures and badges** — Swipe down for notifications or double-tap empty home space to lock the screen. Locking requires Android 9 or later and accessibility access. Notification badges require notification access. Both permissions are optional.

## Build a debug APK

Install a JDK (tested with JDK 25), Android SDK Platform 37.0 and Build Tools 36.0.0. Put the JDK's `java` and `keytool` on your `PATH`. Set `ANDROID_HOME` to your SDK directory or specify `sdk.dir` in a local `local.properties` file.

Clone the repository and run the remaining commands from its root.

~~~sh
git clone https://github.com/Tacuarita/Sereno.git
cd Sereno
~~~

### 1. Create a local debug key

The debug build expects `debug.keystore` in the repository root. Run this once per checkout if the file is missing.

~~~sh
keytool -genkeypair -keystore debug.keystore -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
~~~

Git ignores this file. Use it only for local debug builds.

### 2. Assemble the app

On macOS or Linux, use the Gradle wrapper.

~~~sh
./gradlew :app:assembleDebug
~~~

On Windows PowerShell, invoke the wrapper directly because this repository does not include `gradlew.bat`.

~~~powershell
java -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain :app:assembleDebug
~~~

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. To run local unit tests, replace `:app:assembleDebug` with `:app:testDebugUnitTest`.

If Robolectric reports a missing JAR with `%20` in the path on Windows, run this in a fresh PowerShell session and retry the test command. It uses the short path to your existing Maven cache when Windows short names are available.

~~~powershell
$repo = cmd /c 'for %I in ("%USERPROFILE%\.m2\repository") do @echo %~sI'
$env:JAVA_TOOL_OPTIONS = "$env:JAVA_TOOL_OPTIONS -Dmaven.repo.local=$repo"
~~~

### 3. Try Sereno

Connect a device with USB debugging enabled or start an emulator running Android 7.0 (API 24) or later. With Android SDK Platform Tools on your `PATH`, run the following command.

~~~sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
~~~

Open **Settings → Apps → Default apps → Home app** and select **Sereno**. Press Home, then swipe up to open the drawer. To switch back, choose your previous launcher in the same menu.
