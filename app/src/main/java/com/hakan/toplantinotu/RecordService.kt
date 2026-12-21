package com.hakan.toplantinotu

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Ekran kilitliyken de kayda devam eden ön plan hizmeti. */
class RecordService : Service() {

    companion object {
        const val ACTION_START = "com.hakan.toplantinotu.START"
        const val ACTION_STOP = "com.hakan.toplantinotu.STOP"
        private const val CHANNEL = "kayit"
        private const val NOTIF_ID = 42

        @Volatile var isRecording = false
        @Volatile var startedAt = 0L
        @Volatile var lastFinishedFile: File? = null
        var onFinished: ((File) -> Unit)? = null

        fun recordingsDir(ctx: android.content.Context) =
            File(ctx.filesDir, "kayitlar").apply { mkdirs() }
    }

    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start()
            ACTION_STOP -> stop()
        }
        return START_NOT_STICKY
    }

    private fun start() {
        if (isRecording) return
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Kayıt", NotificationManager.IMPORTANCE_LOW)
        )
        val stopPi = PendingIntent.getService(
            this, 1, Intent(this, RecordService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val openPi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_FROM_NOTIFICATION, true), PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setContentTitle("Toplantı kaydediliyor")
            .setContentText("Durdurmak için Durdur'a dokun")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .setContentIntent(openPi)
            .addAction(Notification.Action.Builder(null, "Durdur", stopPi).build())
            .build()
        startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)

        val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date())
        val file = File(recordingsDir(this), "toplanti_$stamp.m4a")
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this)
        else @Suppress("DEPRECATION") MediaRecorder()
        r.setAudioSource(MediaRecorder.AudioSource.MIC)
        r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        r.setAudioChannels(1)
        r.setAudioSamplingRate(16_000)
        r.setAudioEncodingBitRate(48_000)
        r.setOutputFile(file.absolutePath)
        r.prepare()
        r.start()
        recorder = r
        currentFile = file
        startedAt = System.currentTimeMillis()
        isRecording = true
    }

    private fun stop() {
        val r = recorder
        if (r != null) {
            try { r.stop() } catch (_: Exception) { }
            r.release()
        }
        recorder = null
        isRecording = false
        val file = currentFile
        currentFile = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        if (file != null && file.length() > 0) {
            lastFinishedFile = file
            onFinished?.invoke(file)
        }
    }

    override fun onDestroy() {
        recorder?.let { try { it.stop() } catch (_: Exception) { }; it.release() }
        recorder = null
        isRecording = false
        super.onDestroy()
    }
}
