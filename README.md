# NEXTERM Android — Starter v0.2.0

Modern Android terminal UI with a persistent, unprivileged Android shell and a PRoot launch adapter.

## Current implementation
- Kotlin + Jetpack Compose + Material 3.
- Persistent `/system/bin/sh` session (commands share shell state such as `cd` and exported variables).
- Android / Linux mode selector.
- PRoot command construction and runtime validation.
- Session output, command history in current screen, start/stop controls.

## Important limitations
This is a **starter**, not a complete Termux replacement yet.
- The current shell is Android's app-sandbox shell, not a full Linux distribution.
- The stream-based shell is not a PTY. Programs requiring a real TTY (for example `vim`, `top`, `nano`, interactive SSH password prompts, terminal resize and Ctrl-C signal forwarding) are not fully supported.
- PRoot executable and a compatible Linux rootfs are intentionally not bundled. They must be supplied from trusted, license-compliant builds and verified before use.
- The Linux launcher expects these private app paths:
  - `filesDir/linux/bin/proot` (executable)
  - `filesDir/linux/rootfs/bin/sh`
  - `filesDir/linux/rootfs/usr/bin/env`
- This app does not provide root access. PRoot's `-0` emulates root inside the distro only; Android permissions remain unchanged.

## Build
1. Install Android Studio and JDK 17.
2. Install Android SDK Platform 35 and Android Gradle Plugin-compatible build tools.
3. Open this folder in Android Studio and allow Gradle sync.
4. Build > Build Bundle(s) / APK(s) > Build APK(s).
5. APK output: `app/build/outputs/apk/debug/app-debug.apk`.

CLI build (from this directory):

```bash
./gradlew assembleDebug
```

## PRoot runtime integration
The PRoot adapter is in `app/src/main/java/com/nexterm/app/ProotManager.kt`.
Before enabling Linux mode in a release build:
1. Build or obtain PRoot for the Android ABI(s) you explicitly support.
2. Review its upstream license and notices; preserve required notices.
3. Verify the binary's SHA-256 and provenance.
4. Install it into the private app files directory at `linux/bin/proot`, mark it executable, and install a matching rootfs at `linux/rootfs`.
5. Validate the distro's dynamic linker, ELF architecture, symlinks, `/dev`, `/proc`, `/sys` bindings and Android kernel compatibility.

Do not download and execute an arbitrary binary or rootfs URL. A production installer should use pinned HTTPS sources, a hard-coded expected SHA-256, archive path-traversal protection, free-space checks, cancellation, and atomic installation.

## Next engineering milestone
Implement a native PTY layer (JNI/NDK or a maintained terminal library), terminal escape-sequence rendering, resize and signal forwarding; then add a verified runtime installer and distro lifecycle manager. The current pipe-based shell is a development bridge only.
