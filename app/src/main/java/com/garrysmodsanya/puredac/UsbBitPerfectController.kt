package com.garrysmodsanya.puredac

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.os.Build

/**
 * Uses Android 14's supported USB mixer-attribute API.
 *
 * A request is made only when the system advertises a matching BIT_PERFECT
 * PCM 16-bit mode. Media3's current FLAC path is not a verified 24/32-bit
 * bit-perfect renderer, so high-resolution tracks are deliberately not
 * labelled bit-perfect.
 */
internal data class BitPerfectReport(
    val title: String,
    val detail: String,
    val requestAccepted: Boolean = false
) {
    companion object {
        fun notRequested() = BitPerfectReport(
            title = "Bit-perfect не запрашивался",
            detail = "Подключи JA11, выбери FLAC и запусти воспроизведение. PureDAC проверит возможности USB-аудиодрайвера."
        )
    }
}

internal object UsbBitPerfectController {
    private val mediaAttributes: AudioAttributes
        get() = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

    fun request(
        context: Context,
        sampleRate: Int,
        bitDepth: Int,
        channels: Int
    ): BitPerfectReport {
        if (Build.VERSION.SDK_INT < 34) {
            return BitPerfectReport(
                "Требуется Android 14 или новее",
                "Системный API preferred mixer attributes появился в Android 14."
            )
        }

        val device = findUsbOutput(context) ?: return BitPerfectReport(
            "USB DAC не обнаружен",
            "Подключи JadeAudio JA11 напрямую к USB-C и повтори проверку."
        )

        if (sampleRate <= 0 || channels !in 1..2) {
            return BitPerfectReport(
                "Недостаточно данных о файле",
                "PureDAC не получил корректную частоту дискретизации или число каналов для текущего FLAC."
            )
        }

        if (bitDepth != 16) {
            return BitPerfectReport(
                "Hi-Res bit-perfect пока недоступен",
                "Текущий Media3-рендерер PureDAC не гарантирует передачу 24/32-bit FLAC без преобразования. Системный bit-perfect не запрашивается, чтобы не показывать ложный статус."
            )
        }

        return runCatching {
            val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val bitPerfectModes = manager.getSupportedMixerAttributes(device)
                .filter { it.mixerBehavior == android.media.AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT }

            if (bitPerfectModes.isEmpty()) {
                return BitPerfectReport(
                    "Прошивка не поддерживает BIT_PERFECT",
                    "JA11 обнаружен, но Honor/USB Audio HAL не объявил доступный системный режим bit-perfect. Это ограничение прошивки, а не самого ЦАПа."
                )
            }

            val matching = bitPerfectModes.firstOrNull { mixer ->
                val format = mixer.format
                format.sampleRate == sampleRate &&
                    format.encoding == AudioFormat.ENCODING_PCM_16BIT &&
                    format.channelCount == channels
            }

            if (matching == null) {
                val modes = bitPerfectModes.joinToString("; ") { mixer ->
                    val format = mixer.format
                    "${format.sampleRate} Hz / ${format.encoding} / ${format.channelCount} ch"
                }
                return BitPerfectReport(
                    "Нет точного системного режима",
                    "Для файла требуется $sampleRate Hz, PCM 16-bit, $channels ch. Драйвер объявил: $modes. PureDAC не будет форсировать несовместимый формат."
                )
            }

            val accepted = manager.setPreferredMixerAttributes(mediaAttributes, device, matching)
            if (!accepted) {
                return BitPerfectReport(
                    "Android отклонил запрос",
                    "Система не приняла выбранные USB mixer attributes. Воспроизведение продолжится в обычном режиме."
                )
            }

            val current = manager.getPreferredMixerAttributes(mediaAttributes, device)
            val confirmed = current != null &&
                current.mixerBehavior == android.media.AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT &&
                current.format.sampleRate == sampleRate &&
                current.format.encoding == AudioFormat.ENCODING_PCM_16BIT &&
                current.format.channelCount == channels

            if (confirmed) {
                BitPerfectReport(
                    "Системный BIT_PERFECT запрошен",
                    "Android подтвердил preferred mixer attributes: $sampleRate Hz · PCM 16-bit · $channels ch. Это подтверждает настройку HAL, но не измеряет фактический USB-поток.",
                    requestAccepted = true
                )
            } else {
                BitPerfectReport(
                    "Запрос принят, но не подтверждён чтением",
                    "Android принял запрос, однако текущие mixer attributes не совпали с ожидаемыми. Статус bit-perfect не подтверждён."
                )
            }
        }.getOrElse { error ->
            BitPerfectReport(
                "Не удалось настроить USB-аудио",
                error.message?.take(220) ?: "Android вернул неизвестную ошибку при настройке USB mixer attributes."
            )
        }
    }

    private fun findUsbOutput(context: Context): AudioDeviceInfo? {
        val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
    }
}
