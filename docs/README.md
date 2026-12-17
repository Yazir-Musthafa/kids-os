# Kids OS (Android 14)

Kids OS is a custom Android 14 OS image whose sole Home application is **Kids UI Launcher** (`com.kidsos.launcher`), built from source inside the AOSP tree. It unifies approved apps, curated offline learning content (Videos, Games, Library), school assignments (**My Tasks**), parent controls, and teacher oversight into a single child-safe environment.

---

## Pinned Versions & Build Matrix

| Component | Pinned Version / Value |
|---|---|
| AOSP Branch / Tag | `android-14.0.0_r67` (`AP2A`, Android 14 API 34) |
| Target Architecture | `x86_64` Emulator (`sdk_phone64_x86_64` base; Cuttlefish fallback) |
| Lunch String | `kidsos_x86_64-ap2a-userdebug` |
| OS Display Branding | `ro.build.display.id = KidsOS 1.0`, `ro.product.model = Kids OS` |
| Build Host | Ubuntu 22.04 LTS (`x86_64`), 300 GB+ free disk, 16 GB+ RAM |
| JDK | OpenJDK 17 |
| Kotlin (Standalone Gradle) | `2.0.21` (AOSP builds via Soong toolchain) |
| Android Gradle Plugin (Standalone) | `8.7.3` (`compileSdk 34`, `targetSdk 34`, `minSdk 29`) |
| Bootanimation Generator | Python 3 + Pillow (`ZIP_STORED`, 720×1280 @ 24 fps) |

---

## Repository Layout

```text
kids-os/
  aosp-overlay/
    device/kids/kidsos_x86_64/
      AndroidProducts.mk
      BoardConfig.mk
      kidsos_x86_64.mk
      bootanimation/
        generate_bootanimation.py
        bootanimation.zip
      overlay/frameworks/base/core/res/res/values/config.xml
    packages/apps/KidsLauncher/
      Android.bp
      build.gradle.kts
      settings.gradle.kts
      gradle.properties
      privapp-permissions-com.kidsos.launcher.xml
      default-permissions-com.kidsos.launcher.xml
      src/main/... (Kotlin MVVM + offline JSON + resources)
      src/test/... (JVM unit tests)
      src/androidTest/... (UIAutomator instrumentation tests)
  scripts/
    setup_aosp.sh
    apply_overlay.sh
    build_os.sh
    run_os.sh
    test_os.sh
    extract.sh
  docs/
    README.md
    TESTING.md
```

---

## End-to-End Build Workflow (Ubuntu 22.04 x86_64)

### 1. Setup AOSP Android 14
```bash
./scripts/setup_aosp.sh
```
This checks disk/RAM, installs Ubuntu 22.04 build packages, installs `repo`, runs `repo init` for `android-14.0.0_r67`, and runs `repo sync -c -j8`.

### 2. Apply Kids OS Overlay
```bash
./scripts/apply_overlay.sh
```
Idempotently `rsync`s `aosp-overlay/*` into `$AOSP_DIR` (`~/aosp-android-14` by default) and regenerates `bootanimation.zip` if Pillow is present.

### 3. Build Kids OS
```bash
./scripts/build_os.sh
```
Sources `build/envsetup.sh`, runs `lunch kidsos_x86_64-ap2a-userdebug`, builds with `m -j$(nproc)`, and logs to `build.log`.

To also build the on-device instrumentation test APK inside AOSP:
```bash
cd "$AOSP_DIR" && source build/envsetup.sh && lunch kidsos_x86_64-ap2a-userdebug && m KidsLauncherTests
```

### 4. Boot & Test the OS
```bash
./scripts/run_os.sh
```
In a second terminal:
```bash
adb install -r "$AOSP_DIR/out/target/product/kidsos_x86_64/testcases/KidsLauncherTests/x86_64/KidsLauncherTests.apk"
./scripts/test_os.sh
```

### 5. Extract Artifacts (Last Step)
```bash
./scripts/extract.sh
```
Populates `./dist/` with:
- `KidsLauncher.apk` (exact `/system/priv-app/KidsLauncher/KidsLauncher.apk` built in Kids OS)
- `kidsos-images.zip` (`system.img`, `vendor.img`, `userdata.img`, `ramdisk.img`, `kernel`, `config.ini`)
- `build-info.txt` (AOSP tag, git hashes, date, APK SHA-256)
- `KidsLauncher-standalone.apk` (debug-signed APK for stock Android devices with reduced enforcement)

---

## Security Design
- **No hardcoded secrets:** Parent and Teacher PINs are created on first use and stored as salted PBKDF2-HMAC-SHA256 (`10,000` iterations, 16-byte `SecureRandom` salt) hashes verified via constant-time `MessageDigest.isEqual`.
- **No network permissions:** `android.permission.INTERNET` is omitted from `AndroidManifest.xml`; all curated content runs offline.
- **OS-level kiosk enforcement:** `KidsLauncher` builds with `privileged: true`, `certificate: "platform"`, `platform_apis: true`, whitelisted `privapp-permissions` (`STATUS_BAR`, `PACKAGE_USAGE_STATS`, `MANAGE_APP_OPS_MODES`, `MANAGE_DEVICE_ADMINS`, `MANAGE_PROFILE_AND_DEVICE_OWNERS`, `LOCK_DEVICE`, `MANAGE_ROLE_HOLDERS`), removes `Launcher3`/`QuickStep`, and auto-enrolls `KidsDeviceAdminReceiver` at runtime without manual `adb` provisioning.
