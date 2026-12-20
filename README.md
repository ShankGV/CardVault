# CardVault

Minimal, offline Android card vault focused on secure storage and fast copy/paste.

## Build from a phone

1. Create a new GitHub repository.
2. Upload the contents of this folder to the repository's `main` branch.
3. Open **Actions → Build CardVault APK → Run workflow**.
4. When the workflow finishes, open the run and download the **CardVault-debug-apk** artifact.
5. Extract the APK and install it on your Android phone.

The repository workflow builds the debug APK in GitHub Actions; no Android Studio is required on your phone.

## Product scope

- Local card storage
- One-tap copy for card fields
- Statement date stored as reference only
- Biometric/device credential unlock
- Screenshot protection
- Encrypted local preferences
- No Internet permission
- No accounts, cloud sync, analytics, ads, payment reminders, or notifications

## Important

This is a development build. Before storing real card credentials, perform a security review and test the complete release build. The current implementation uses AndroidX Security Crypto encrypted preferences and biometric/device credential authentication.
