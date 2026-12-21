# PureDAC audio engine roadmap

## Goal
Provide honest, format-aware local playback and a dedicated USB Audio path for Android. Never label a track bit-perfect unless the output path and negotiated USB format are verified.

## Hardware target
- Phone: Honor X8b, Android 14 (must be tested on-device).
- DAC: JadeAudio JA11.
- JA11 target ceiling: PCM up to 384 kHz / 32-bit and DSD DoP128. Native DSD and DSD256+ are outside this DAC's stated capability.

## Architecture
1. **Library and container inspection**
   - Identify container and codec independently (e.g. M4A may contain AAC or ALAC).
   - Read source sample rate, channel count, bit depth and codec where available.
   - Preserve source URI permissions and existing library data.
2. **Decoder layer**
   - Keep decoding separate from output.
   - Baseline PCM: FLAC, WAV, AIFF, ALAC, APE, WavPack, TAK, TTA where decoder support and licensing permit.
   - Lossy formats remain optional convenience support.
   - DSD: DSF/DFF decoder feeding DoP framing; no claim of native DSD on JA11.
3. **USB output layer**
   - Enumerate USB devices and request permission with Android USB Host API.
   - Parse UAC1/UAC2 descriptors and endpoint alternate settings.
   - Negotiate only formats actually advertised by the device.
   - Stream PCM without Android mixer/resampling when exclusive USB access is available.
   - DSD DoP64/DoP128 only when the device advertises a compatible PCM carrier rate and the stream is validated.
4. **Truthful diagnostics**
   - Show source format separately from negotiated USB output format.
   - Distinguish detected, supported, negotiated, streaming and verified states.
   - If direct USB is unavailable, fall back only with a clear "system output / not bit-perfect" label.

## Delivery gates
- Gate A: automated parser tests for UAC descriptors, supported rates, channel counts, bit depths and DoP framing.
- Gate B: Android build + unit tests pass.
- Gate C: USB permission, connect/disconnect and error recovery tested on Honor X8b + JA11.
- Gate D: verify actual stream format using device-side USB diagnostics or external measurement; Android API acceptance alone is insufficient.
- Gate E: playback test matrix across 44.1/48/88.2/96/176.4/192/352.8/384 kHz and 16/24/32-bit PCM, plus DoP64/DoP128 where supported.

## Explicit non-goals
- Do not claim all formats are playable merely because a file extension is recognized.
- Do not claim bit-perfect from source metadata, AudioDeviceInfo capability lists, or a successful Android preferred-mixer request alone.
- Do not promise DSD Native, DSD256 or DSD512 through JA11.
- Do not remove the existing Media3 path until the USB path has passed device tests.
