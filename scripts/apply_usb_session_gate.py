#!/usr/bin/env python3
"""Apply a small USB-session race fix to the archived PUREDAC project before CI builds."""
from pathlib import Path
import sys

if len(sys.argv) != 2:
    raise SystemExit("usage: apply_usb_session_gate.py <project-dir>")

project = Path(sys.argv[1])
manager_path = project / "app/src/main/kotlin/dev/puredac/app/audio/UsbDacManagerImpl.kt"
source_path = project / "app/src/main/kotlin/dev/puredac/app/audio/StrictUsbOutputSource.kt"

for path in (manager_path, source_path):
    if not path.is_file():
        raise SystemExit(f"Required source file not found: {path}")

manager = manager_path.read_text(encoding="utf-8")
source = source_path.read_text(encoding="utf-8")

if "withUsbSessionGate" in manager and "openLocked(request)" in source:
    print("USB session gate already applied.")
    raise SystemExit(0)

old = "import kotlinx.coroutines.launch\nimport kotlinx.coroutines.withContext\n"
new = (
    "import kotlinx.coroutines.launch\n"
    "import kotlinx.coroutines.withContext\n"
    "import java.util.concurrent.atomic.AtomicBoolean\n"
    "import java.util.concurrent.locks.ReentrantLock\n"
    "import kotlin.concurrent.withLock\n"
)
if old not in manager:
    raise SystemExit("Could not find coroutine imports in UsbDacManagerImpl.kt")
manager = manager.replace(old, new, 1)

old = "    val activeVolumeFlow: StateFlow<DacVolume?> = _activeVolume.asStateFlow()\n"
new = old + (
    "\n"
    "    // Prevent duplicate permission broadcasts from probing the same DAC concurrently.\n"
    "    private val probeInProgress = AtomicBoolean(false)\n"
    "\n"
    "    // Serialize short USB open/probe transactions with the Media3 output open.\n"
    "    private val usbSessionGate = ReentrantLock()\n"
    "\n"
    "    internal fun <T> withUsbSessionGate(block: () -> T): T =\n"
    "        usbSessionGate.withLock(block)\n"
)
if old not in manager:
    raise SystemExit("Could not find activeVolumeFlow field")
manager = manager.replace(old, new, 1)

old = """            } else {
                scanDevices()
                onDeviceChanged?.invoke()
                scope.launch { probeActiveDevice() }
            }
            onResult(granted)
"""
new = """            } else {
                scanDevices()
                onDeviceChanged?.invoke()
                // UsbDac.hotplug emits PermissionGranted for this same USB broadcast.
                // Let that single event trigger the probe instead of starting a duplicate here.
            }
            onResult(granted)
"""
if old not in manager:
    raise SystemExit("Could not find newly-granted permission branch")
manager = manager.replace(old, new, 1)

old = "override suspend fun probeActiveDevice(): DacStateSnapshot = withContext(Dispatchers.IO) {"
new = """override suspend fun probeActiveDevice(): DacStateSnapshot {
        if (!probeInProgress.compareAndSet(false, true)) return _state.value
        return try {
            withContext(Dispatchers.IO) {
"""
if old not in manager:
    raise SystemExit("Could not find probeActiveDevice signature")
manager = manager.replace(old, new, 1)

needle = """        try {
            UsbDac.open(appContext, raw, config).use { session ->
"""
replacement = """        try {
            usbSessionGate.withLock {
                // Re-check after acquiring the gate: playback may have opened while this probe waited.
                if (isStreamActive) return@withLock
                UsbDac.open(appContext, raw, config).use { session ->
"""
if needle not in manager:
    raise SystemExit("Could not find UsbDac.open probe block")
manager = manager.replace(needle, replacement, 1)

needle = """                )
            }
        } catch (ex: DacException) {
"""
replacement = """                )
                }
            }
        } catch (ex: DacException) {
"""
if needle not in manager:
    raise SystemExit("Could not find end of USB probe block")
manager = manager.replace(needle, replacement, 1)

needle = """        _state.value
    }

    internal fun bindActiveVolume("""
replacement = """        _state.value
            }
        } finally {
            probeInProgress.set(false)
        }
    }

    internal fun bindActiveVolume("""
if needle not in manager:
    raise SystemExit("Could not find end of probeActiveDevice")
manager = manager.replace(needle, replacement, 1)

old = "override fun open(request: StreamRequest): OpenedOutput {"
new = """override fun open(request: StreamRequest): OpenedOutput =
        dacManager.withUsbSessionGate { openLocked(request) }

    private fun openLocked(request: StreamRequest): OpenedOutput {
"""
if old not in source:
    raise SystemExit("Could not find StrictUsbOutputSource.open signature")
source = source.replace(old, new, 1)

manager_path.write_text(manager, encoding="utf-8")
source_path.write_text(source, encoding="utf-8")
print("Applied USB session gate and permission-probe de-duplication.")
