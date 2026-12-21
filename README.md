# PureDAC

PureDAC is a local-first Android FLAC player. It does not stream music or depend on an online catalogue.

## Current milestone: 0.5.0

### Local library
- Import individual FLAC files or recursively scan a selected music folder using Android's Storage Access Framework.
- Persist folder/file access and restore the library after app relaunch.
- Read embedded title, artist, album, album artist, genre, date/year, track/disc number and duration where Android exposes them.
- Extract embedded cover art to app-private storage and display it in the library and player.
- Read FLAC STREAMINFO directly to identify source sample rate, channel count and bits per sample.
- Browse tracks, albums, artists and favorites.
- Search title, artist, album, album artist, genre and year.
- Remove tracks while keeping the active playback queue consistent.

### Playback
- Media3/ExoPlayer FLAC playback.
- Queue, previous/next, play/pause, seeking, shuffle and repeat.
- MediaSessionService for background playback and Android media controls.
- Audio focus handling, pause-on-noisy-route and local playback wake mode.

### USB audio diagnostics
- Detect USB audio output devices.
- Display the device name, ID, reported sample rates, PCM encodings and channel counts.
- Display source-file FLAC sample rate, bit depth and channel count when the stream header can be read.

## Audio fidelity: known limitations

This milestone still uses Android's standard Media3 audio output path. USB device detection and source-file FLAC metadata do **not** prove exclusive USB routing or bit-perfect playback. Exclusive USB access, sample-rate matching, output-format verification and device-specific testing remain separate work. They must be validated on the target Honor X8b and Jade JA11 before bit-perfect can be claimed.

The equalizer is intentionally not enabled; DSP should not be applied silently in a hi-fi player.

## Build and tests

GitHub Actions runs the FLAC STREAMINFO unit tests and builds a debug APK on pushes to `main`. The artifact is named `PureDAC-debug`.
