# Android Export Foundation

The Godot project is configured for a 1280 x 720 landscape design viewport and canvas-item scaling. These are logical design dimensions, not device-specific display assumptions. The Android package identifier is intended to be `com.superzario.game`; confirm ownership and store requirements before release.

## Local setup

1. Install a supported Godot 4.x editor build and its matching export templates.
2. Install Android Studio or the Android command-line tools, platform tools, and a JDK version supported by that Godot release.
3. Configure the Android SDK, JDK, and debug keystore paths in Godot Editor Settings on the local machine. Do not commit machine-specific paths.
4. Create an Android export preset in the editor, choose landscape orientation, and enable the required phone/tablet ARM architectures for the agreed support matrix.
5. Export a debug APK for local smoke tests. For release builds, provide a release keystore and credentials using local environment/editor configuration only.

## Signing and release

Never commit keystores, passwords, signing environment files, or signed APK/AAB outputs. Repository ignore rules exclude common keystore and Godot export outputs. Keep release credentials in a secure local secret store or CI secret manager. Document the keystore owner, backup, rotation/recovery process, package ID, version code, and supported Android range in the release system, not in this repository.

This repository currently has no Godot export preset, Android SDK configuration, signing material, reference-device record, or release APK. An APK is not considered validated until it is exported, installed, and tested on the designated reference device.