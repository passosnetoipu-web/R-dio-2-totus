package com.example.audio

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.example.data.model.AudioOutputInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AudioOutputMonitor(private val context: Context) {

    private val audioManager = context.getSystemService(AudioManager::class.java)

    private val _outputs = MutableStateFlow<List<AudioOutputInfo>>(emptyList())
    val outputs: StateFlow<List<AudioOutputInfo>> = _outputs.asStateFlow()

    private val _activeOutput = MutableStateFlow(
        AudioOutputInfo(id = -1, name = "Alto-falante do aparelho", typeLabel = "Interno", isExternal = false)
    )
    val activeOutput: StateFlow<AudioOutputInfo> = _activeOutput.asStateFlow()

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refresh()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refresh()
        }
    }

    init {
        refresh()
        runCatching {
            audioManager?.registerAudioDeviceCallback(deviceCallback, Handler(Looper.getMainLooper()))
        }
    }

    fun refresh() {
        val devices = runCatching {
            audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
        }.getOrDefault(emptyArray())

        val mapped = devices.mapNotNull { info ->
            when (info.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> AudioOutputInfo(
                    id = info.id,
                    name = info.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth A2DP",
                    typeLabel = "Bluetooth",
                    isExternal = true
                )
                AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER -> AudioOutputInfo(
                    id = info.id,
                    name = info.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Áudio Bluetooth LE",
                    typeLabel = "Bluetooth LE",
                    isExternal = true
                )
                AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_ACCESSORY -> AudioOutputInfo(
                    id = info.id,
                    name = info.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Interface de Áudio USB",
                    typeLabel = "USB",
                    isExternal = true
                )
                AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_LINE_ANALOG -> AudioOutputInfo(
                    id = info.id,
                    name = "Saída P2 / Cabo Auxiliar",
                    typeLabel = "Cabo",
                    isExternal = true
                )
                AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC -> AudioOutputInfo(
                    id = info.id,
                    name = "Saída HDMI",
                    typeLabel = "HDMI",
                    isExternal = true
                )
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> AudioOutputInfo(
                    id = info.id,
                    name = "Alto-falante do aparelho",
                    typeLabel = "Interno",
                    isExternal = false
                )
                else -> null
            }
        }.distinctBy { "${it.typeLabel}:${it.name}" }

        _outputs.value = mapped.ifEmpty {
            listOf(
                AudioOutputInfo(
                    id = -1,
                    name = "Alto-falante do aparelho",
                    typeLabel = "Interno",
                    isExternal = false
                )
            )
        }

        // Priority: Bluetooth > USB > Wired > HDMI > Built-in speaker
        val preferred = _outputs.value.firstOrNull { it.typeLabel.startsWith("Bluetooth") }
            ?: _outputs.value.firstOrNull { it.typeLabel == "USB" }
            ?: _outputs.value.firstOrNull { it.typeLabel == "Cabo" }
            ?: _outputs.value.firstOrNull { it.typeLabel == "HDMI" }
            ?: _outputs.value.first()

        _activeOutput.value = preferred
    }

    fun getMediaStreamVolumePercent(): Float {
        val am = audioManager ?: return 0.7f
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        return (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
    }

    fun setMediaStreamVolumePercent(percent: Float) {
        val am = audioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (percent.coerceIn(0f, 1f) * max).toInt()
        runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0) }
    }

    fun openBluetoothSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openSoundSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_SOUND_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun release() {
        runCatching { audioManager?.unregisterAudioDeviceCallback(deviceCallback) }
    }
}
