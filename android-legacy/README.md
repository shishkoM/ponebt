# PhoneBridge Legacy (Android 4.4+)

Separate Android companion prototype targeting minSdk 19. It is isolated from the macOS PhoneBridge build.

## Current scope

Version 0.1.0 is a diagnostic APK, not yet a call-audio bridge. It reports:
- device model, Android release, SDK and build fingerprint;
- Bluetooth state and paired devices;
- audio mode, SCO and speakerphone state;
- telephony call state and permission availability;
- whether an AudioRecord using VOICE_CALL can be initialized.

The report is saved as phonebridge-legacy-diagnostic.txt in the app-specific external files directory.

## Important limitation

Successful AudioRecord initialization does not prove that Android 4.4 permits a normal third-party app to capture cellular call uplink/downlink. Android's public Bluetooth APIs also do not generally let an ordinary app turn the phone into an HFP Audio Gateway for the Mac. This diagnostic is intended to establish what this Qin firmware permits before implementing audio transport.

No call audio is recorded or transmitted by this diagnostic build.

## Build

Run gradle assembleDebug from this directory. The APK is app/build/outputs/apk/debug/app-debug.apk.
