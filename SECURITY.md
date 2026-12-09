# Security Policy

## Supported Versions

Security updates and bug fixes are provided for the latest release line of **Sundial** (`com.studio.sundial`):

| Version | Supported |
| :--- | :---: |
| `1.0.x` | Yes |
| `< 1.0.0` | No |

---

## Offline-First Privacy & Security Guarantees

Sundial is architected from the ground up to keep your schedule, tasks, notes, and focus telemetry strictly private on your Android device:

1. **Zero Network Telemetry & No Cloud Accounts:** Sundial does not declare `INTERNET` permission for user tracking, analytics, crash beacons, or third-party ad SDKs.
2. **Local-Only Persistence:** All tasks, projects, Pomodoro sessions, time blocks, and botanical growth records live exclusively inside your app's private Android sandbox (`SundialDatabase` via Room SQLite and `sundial_user_preferences` via Jetpack DataStore).
3. **Biometric & Device-Credential Privacy Gate:** Users can enable App Lock (`BiometricPrompt` supporting Strong/Weak Biometrics and Device PIN/Pattern/Password) to re-lock Sundial automatically whenever the app moves to the background.
4. **Stealth Mode Redaction:** One-tap Stealth Mode and the Reports Privacy Eye toggle mask sensitive task titles, project labels, and telemetry values on-screen and inside exported PNG report posters.
5. **Least-Privilege Android Permissions:** Export and backup flows rely exclusively on scoped `MediaStore` and Storage Access Framework (`CreateDocument` / `OpenDocument`)—never requesting broad `READ_EXTERNAL_STORAGE` or `READ_MEDIA_*` permissions.

---

## Reporting a Vulnerability

If you discover a security vulnerability (such as a privacy leak, biometric lock bypass, intent injection, or backup deserialization flaw), **please do not open a public GitHub issue**.

Instead, report it privately:

1. Use **GitHub Security Advisories** (**Security → Advisories → Report a vulnerability**) on this repository.
2. Include:
   - Affected Sundial version and Android API level.
   - Clear reproduction steps or proof-of-concept.
   - Expected vs. actual security impact.

We aim to acknowledge private reports within **72 hours** and publish a coordinated fix and advisory as soon as a patch is verified.

---

## Verifying Official Release APKs (SHA-256)

Every official GitHub Release artifact (`Sundial-vX.Y.Z-release.apk`) is signed and verified with `apksigner` inside CI before publication. Before sideloading an APK, verify both its integrity and signing certificate digest:

```bash
# 1. Verify APK v2/v3 signature and print signing certificate SHA-256 fingerprint
apksigner verify --print-certs Sundial-v1.0.0-release.apk

# 2. Compute file SHA-256 checksum (Linux / macOS)
sha256sum Sundial-v1.0.0-release.apk
# or on macOS:
shasum -a 256 Sundial-v1.0.0-release.apk
```

Only install APKs whose `Signer #1 certificate SHA-256 digest` matches the fingerprint published in the official release notes.
