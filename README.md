# NfcPoc — Android Digital Wallet POC

Android-only React Native proof of concept for secure mobile wallet storage. Demonstrates how card display metadata and encrypted payment credentials are stored separately, using hardware-backed encryption on supported devices.

**Demo only** — no real payments, no bank or payment-network integration, and no tap-to-pay at physical terminals.

## Features

### Digital Wallet
- Provision a test card (card number, expiry, CVV, bank, Visa/Mastercard)
- View card list and default card
- Card details (bank, last 4 digits, status, encrypted file path)
- Set default, suspend, resume, and remove cards locally

### Secure Storage
- AES-256-GCM encryption with Android Keystore
- Device security info (StrongBox / TEE / software fallback)
- Storage evidence (key alias, file path, encrypted payload preview)

### Security & UX
- **Screenshot protection** on sensitive screens, with a privacy notice on capture attempts
- **Safe area insets** for status bar and navigation/gesture bar (`react-native-safe-area-context`)
- **Two-layer storage** — Room DB for display metadata; per-token encrypted files for provisioning payloads
- PAN and CVV are never stored in Room; only last 4 digits are persisted for UI

## Out of scope (not implemented)

| Item | Reason |
|------|--------|
| **HCE (Host Card Emulation)** | Phone-to-terminal tap-to-pay; blocked on payment-network / issuer / certification dependencies |
| **TSP / issuer API** | Refresh card, real tokenization, server sync |
| **iOS wallet** | Android-only POC |

## Architecture

```
┌─────────────────────────────────────────────────────────┐
│  React Native UI (WalletScreen, SecureStorageScreen)    │
└────────────────────────┬────────────────────────────────┘
                         │ Turbo Modules
┌────────────────────────▼────────────────────────────────┐
│  NativeWallet          │  NativeSecureStorage           │
│  WalletService         │  SecureStorageService          │
└────────┬───────────────┴──────────────┬─────────────────┘
         │                              │
  Layer 1│ Room (CardEntity)            │ Single encrypted file
  Layer 2│ token_{id}.enc per card      │ secure_payload.enc
         │                              │
         └──────────┬───────────────────┘
                    │ Android Keystore (AES-256-GCM)
                    │ StrongBox → TEE → hard fail (release)
                    │ Debug builds: software fallback allowed
```

### Native packages

| Package | Purpose |
|---------|---------|
| `com.wallet` | Room DB, provisioning files, wallet keystore, `WalletService` |
| `com.securestorage` | Standalone encrypt/decrypt demo, storage evidence |
| `com.nfcpoc` | App entry (`MainActivity`, `MainApplication`) |

### Turbo Module specs

Codegen specs live in `src/native/specs/`:
- `NativeWallet.ts`
- `NativeSecureStorage.ts`

## Tech stack

- React Native **0.79.5** (New Architecture enabled)
- TypeScript
- Android: Kotlin, Room 2.6, KSP, Android Keystore
- `react-native-capture-protection` — screenshot blocking
- `react-native-safe-area-context` — safe area insets

## Prerequisites

- Node.js >= 18
- Yarn 1.x
- [React Native Android environment](https://reactnative.dev/docs/set-up-your-environment) (JDK, Android SDK, emulator or device)
- Physical Android device recommended for StrongBox / TEE testing

## Getting started

```sh
# Install dependencies
yarn install

# Start Metro
yarn start

# Run on Android (separate terminal)
yarn android
```

## Build release APK

For hardware-backed keystore testing (no debug software fallback):

```sh
cd android
./gradlew :app:assembleRelease
```

APK output:

```
android/app/build/outputs/apk/release/app-release.apk
```

Debug build (allows software keystore fallback on emulators):

```sh
cd android
./gradlew :app:assembleDebug
```

## Verify storage on device (adb)

```sh
# List app files (encrypted payloads)
adb shell run-as com.nfcpoc ls -la files/
adb shell run-as com.nfcpoc ls -la files/provisioning/

# Secure storage demo file
adb shell run-as com.nfcpoc xxd files/secure_payload.enc | head
```

## Project structure

```
src/
  screens/           WalletScreen, SecureStorageScreen
  wallet/            TypeScript API wrapper for NativeWallet
  secure-storage/    TypeScript API wrapper for NativeSecureStorage
  capture-protection/  Screenshot hook + constants
  components/        TopToast
  native/specs/      Turbo Module codegen specs

android/app/src/main/java/
  com/wallet/        Wallet native implementation
  com.securestorage/ Secure storage native implementation
  com/nfcpoc/        MainActivity, MainApplication
```

## Scripts

| Command | Description |
|---------|-------------|
| `yarn start` | Start Metro bundler |
| `yarn android` | Build and run on Android |
| `yarn test` | Run Jest tests |
| `yarn lint` | ESLint |

## Testing

```sh
yarn test
```

## Security notes

- **Release builds** require hardware-backed keystore (StrongBox or TEE). Software-only keys fail provisioning.
- **Debug builds** may use a software keystore fallback when hardware is unavailable (e.g. emulator).
- Decrypted provisioning data is shown in the Secure Storage demo for learning; in production HCE, decryption stays in native code and credentials are not exposed to JavaScript.
- Card numbers entered in the provision form are used only to derive last 4 digits and generate a fake local payload — they are not sent to any server.

## License

Private — internal POC.
