package com.iankaranja.loop.reminder

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.iankaranja.loop.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint

// Foreground service so the OS doesn't kill this mid-loop the moment Loop
// is backgrounded -- an escalating medication alarm has to keep sounding
// regardless of whether the app is in the foreground, which is exactly
// what a plain background coroutine or WorkManager job cannot guarantee.
@AndroidEntryPoint
class AlarmSoundService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private val timeoutHandler = Handler(Looper.getMainLooper())
    private val timeoutRunnable = Runnable { stopSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val soundUriString = intent?.getStringExtra(EXTRA_SOUND_URI)

        startForeground(NOTIFICATION_ID, buildForegroundNotification())
        startLooping(soundUriString)

        // Hard cap so a genuinely ignored alarm can't drain the battery or
        // loop indefinitely -- 5 minutes matches the proposal's stated
        // safety limit, not an arbitrary number.
        timeoutHandler.postDelayed(timeoutRunnable, FIVE_MINUTES_MILLIS)

        return START_NOT_STICKY
    }

    private fun startLooping(soundUriString: String?) {
        // Falls back to the system's default alarm sound if the task has
        // no custom sound set -- Phase 6's custom-sound picker is what
        // populates soundUri, but a task shouldn't be unable to alarm at
        // all just because that step hasn't happened yet.
        val soundUri = soundUriString?.let { Uri.parse(it) }
            ?: Settings.System.DEFAULT_ALARM_ALERT_URI

        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            setDataSource(this@AlarmSoundService, soundUri)
            isLooping = true
            prepare()
            start()
        }
    }

    private fun buildForegroundNotification(): Notification {
        return NotificationCompat.Builder(this, NotificationHelper.CHANNEL_MEDICATION)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Medication reminder")
            .setContentText("Alarm sounding -- respond to silence it")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        timeoutHandler.removeCallbacks(timeoutRunnable)
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 9001
        private const val FIVE_MINUTES_MILLIS = 5 * 60 * 1000L
        private const val EXTRA_SOUND_URI = "extra_sound_uri"

        fun start(context: Context, taskId: Long, soundUri: String?) {
            val intent = Intent(context, AlarmSoundService::class.java).apply {
                putExtra(EXTRA_SOUND_URI, soundUri)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AlarmSoundService::class.java))
        }
    }
}
