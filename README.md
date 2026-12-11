# NEXTERM Android Starter (v0.1.0)

Modern Android terminal UI starter built with Kotlin + Jetpack Compose.

## Important scope
This starter currently executes commands in Android's app sandbox using `/system/bin/sh`. It is **not yet a Linux distribution** and does not include PRoot, Ubuntu/Debian rootfs, a PTY terminal renderer, or APT. The UI and app structure are a buildable foundation. Do not label this build as a full Termux replacement.

## Build
- Android Studio Ladybug or newer
- JDK 17
- Android SDK Platform 35
- Android Gradle Plugin 8.7.3 / Kotlin 2.0.21

Open this folder in Android Studio, allow Gradle sync, then choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

Or from a machine with Gradle installed:

```bash
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Roadmap to real PRoot Linux
1. Add an Android-compatible PTY implementation and terminal emulator view (ANSI, cursor, resize, signals, UTF-8).
2. Build or obtain audited Android PRoot binaries for each supported ABI (arm64-v8a first; optionally armeabi-v7a and x86_64).
3. Package a signed bootstrap manifest and download rootfs archives from a trusted, versioned source over HTTPS.
4. Verify SHA-256 signatures/hashes before extraction; extract only into app-private storage.
5. Launch PRoot with an app-private rootfs, working directory, HOME and PATH. Never run downloaded scripts as root or request Android root.
6. Implement session lifecycle, foreground service notification for long sessions, storage SAF integration, and resource cleanup.
7. Add distro install/uninstall, backup, updates, and license notices for every bundled component.

Example PRoot invocation once a compatible binary and rootfs are installed (illustrative; paths and options must match the selected PRoot build):

```sh
proot -0 -r "$ROOTFS" -w /root \
  -b /dev -b /proc -b /sys \
  /usr/bin/env -i HOME=/root PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin \
  TERM=xterm-256color /bin/bash --login
```

## Security notes
- PRoot is user-space filesystem/process translation, not root access.
- Keep the Linux rootfs inside `filesDir`; do not extract untrusted archives to shared storage.
- Use HTTPS, checksum/signature verification, archive path traversal protection, and explicit user consent for downloads.
- Android shell commands are sandboxed. This starter does not bypass Android permissions or security boundaries.
