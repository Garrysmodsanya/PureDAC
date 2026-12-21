# PureDAC

A minimalist Android FLAC player focused on local playback and USB audio.

## Current milestone: 0.2.0

- Pick multiple local FLAC files through Android's Storage Access Framework.
- Remember granted file access and restore the local library after relaunch.
- Search the library and remove entries.
- Play a selected track with a queue built from the library.
- Previous / next track controls.
- Play / pause, seek bar, elapsed time and duration.
- Shuffle and repeat modes.
- Media3 MediaSessionService for playback that can continue outside the app, with Android media controls/notification.
- Detects whether Android reports a USB audio output device.

## Audio fidelity status

USB device detection is not proof that audio is routed exclusively to that device. This milestone uses Android/Media3's normal audio output path. Exclusive USB access, sample-rate negotiation, lossless passthrough and bit-perfect output are not yet implemented or verified. These need separate engineering and tests with the target Honor X8b and Jade JA11.

## Build

GitHub Actions builds the debug APK on pushes to `main`. The artifact is named `PureDAC-debug`.
