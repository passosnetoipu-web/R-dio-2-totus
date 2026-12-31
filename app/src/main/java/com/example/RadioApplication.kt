package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.audio.AudioOutputMonitor
import com.example.audio.AudioRecorderManager
import com.example.audio.DjVoiceEngine
import com.example.data.db.RadioDatabase
import com.example.data.db.RadioPreferences
import com.example.data.repository.RadioRepository
import com.example.service.RadioController

class RadioApplication : Application() {

    lateinit var database: RadioDatabase
        private set
    lateinit var preferences: RadioPreferences
        private set
    lateinit var repository: RadioRepository
        private set
    lateinit var djVoiceEngine: DjVoiceEngine
        private set
    lateinit var recorderManager: AudioRecorderManager
        private set
    lateinit var outputMonitor: AudioOutputMonitor
        private set
    lateinit var controller: RadioController
        private set

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        database = RadioDatabase.getInstance(this)
        preferences = RadioPreferences(this)
        repository = RadioRepository(this, database, preferences)
        djVoiceEngine = DjVoiceEngine(this)
        recorderManager = AudioRecorderManager(this)
        outputMonitor = AudioOutputMonitor(this)
        controller = RadioController()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                MEDIA_CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val MEDIA_CHANNEL_ID = "totus_tuus_broadcast_channel"
    }
}
