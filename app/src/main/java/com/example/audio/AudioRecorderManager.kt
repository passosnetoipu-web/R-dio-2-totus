package com.example.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RecordingResult(
    val file: File,
    val durationMs: Long
)

class AudioRecorderManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startTimeMs: Long = 0L
    private var meterJob: Job? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    private val _waveform = MutableStateFlow<List<Float>>(List(28) { 0.08f })
    val waveform: StateFlow<List<Float>> = _waveform.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun startRecording(): Boolean {
        if (_isRecording.value) return false
        _errorMessage.value = null

        val dir = File(context.filesDir, "recordings").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(dir, "totus_locucao_$stamp.m4a")
        currentFile = outFile

        return try {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            startTimeMs = System.currentTimeMillis()
            _isRecording.value = true
            _elapsedMs.value = 0L
            _waveform.value = List(28) { 0.08f }
            startMeterPolling()
            true
        } catch (e: Exception) {
            _errorMessage.value = "Falha ao acessar o microfone: ${e.localizedMessage ?: "verifique as permissões"}"
            cleanup(deleteFile = true)
            false
        }
    }

    fun stopRecording(): RecordingResult? {
        if (!_isRecording.value) return null
        val file = currentFile
        val elapsed = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)
        meterJob?.cancel()
        meterJob = null
        return try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            _isRecording.value = false
            _elapsedMs.value = elapsed
            currentFile = null
            if (file != null && file.exists() && file.length() > 0L) {
                RecordingResult(file = file, durationMs = elapsed)
            } else {
                _errorMessage.value = "Gravação muito curta ou vazia."
                file?.delete()
                null
            }
        } catch (_: Exception) {
            _errorMessage.value = "Gravação interrompida antes do mínimo necessário."
            cleanup(deleteFile = true)
            null
        }
    }

    fun cancelRecording() {
        cleanup(deleteFile = true)
    }

    private fun startMeterPolling() {
        meterJob?.cancel()
        meterJob = scope.launch {
            while (isActive && _isRecording.value) {
                _elapsedMs.value = System.currentTimeMillis() - startTimeMs
                val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                val normalized = (amp / 22000f).coerceIn(0.06f, 1.0f)
                _waveform.value = (_waveform.value.drop(1) + normalized)
                delay(90L)
            }
        }
    }

    private fun cleanup(deleteFile: Boolean) {
        meterJob?.cancel()
        meterJob = null
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
        _isRecording.value = false
        _elapsedMs.value = 0L
        if (deleteFile) {
            runCatching { currentFile?.delete() }
        }
        currentFile = null
    }

    fun release() {
        cleanup(deleteFile = _isRecording.value)
    }
}
