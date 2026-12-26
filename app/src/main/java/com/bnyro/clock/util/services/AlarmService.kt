package com.bnyro.clock.util.services

import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.IBinder
import android.os.Vibrator
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.bnyro.clock.App
import com.bnyro.clock.R
import com.bnyro.clock.domain.model.Alarm
import com.bnyro.clock.domain.model.Permission
import com.bnyro.clock.presentation.screens.alarm.AlarmActivity
import com.bnyro.clock.presentation.screens.ringing.RingingActivity
import com.bnyro.clock.ui.MainActivity
import com.bnyro.clock.util.AlarmHelper
import com.bnyro.clock.util.NotificationHelper
import com.bnyro.clock.util.Preferences
import com.bnyro.clock.util.TimeHelper
import com.bnyro.clock.util.VolumeRamp
import com.bnyro.clock.util.widgets.TextColor
import com.bnyro.clock.util.widgets.getColorValue
import kotlinx.coroutines.runBlocking

class AlarmService : Service() {
    private val notificationId = 5
    private var isPlaying = false
    private var vibrator: Vibrator? = null
    private var mediaPlayer: MediaPlayer? = null
    private var currentAlarm: Alarm? = null
    private var currentRingTime: Long? = null
    private var currentRingSnoozed = false
    private var alertScreenVisible = false

    private val timeoutHandler = Handler(Looper.getMainLooper())
    private var volumeRamp: VolumeRamp? = null

    private val alarmActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            Log.d("AlarmService", "magga")
            when (val action = intent?.getStringExtra(ACTION_EXTRA_KEY)) {
                DISMISS_ACTION -> {
                    //maybe fixes a super shitty bug that was shitty kinda D:
                    currentAlarm?.let { alarm ->
                        AlarmHelper.enqueue(this@AlarmService, alarm, skipToday = true)
                    }
                    stopSelf()
                }
                SNOOZE_ACTION -> {
                    currentAlarm?.let { alarm ->
                        AlarmHelper.snooze(this@AlarmService, alarm, currentRingTime!!, alarm.snoozeMinutes)
                    }
                    stopSelf()
                }
                ALERT_SHOWN_ACTION, ALERT_HIDDEN_ACTION -> {
                    alertScreenVisible = action == ALERT_SHOWN_ACTION
                    currentAlarm?.let {
                        startForeground(
                            notificationId,
                            createNotification(this@AlarmService, it)
                        )
                    }
                }
            }
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onCreate() {
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        ContextCompat.registerReceiver(
            this,
            alarmActionReceiver,
            IntentFilter(ALARM_INTENT_ACTION),
            ContextCompat.RECEIVER_EXPORTED
        )
        super.onCreate()
    }

    override fun onDestroy() {
        stop()
        timeoutHandler.removeCallbacksAndMessages(null)
        unregisterReceiver(alarmActionReceiver)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent): IBinder? {
        return null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getLongExtra(AlarmHelper.EXTRA_ID, -1).takeIf { it != -1L }
            ?: return START_STICKY
        val alarmRepository = (application as App).container.alarmRepository
        val alarm = runBlocking {
            alarmRepository.getAlarmById(id)
        } ?: return START_STICKY
        currentRingTime = intent?.getLongExtra(AlarmHelper.EXTRA_TRIGGER_TIME, System.currentTimeMillis())
            ?: System.currentTimeMillis()
        currentRingSnoozed = intent?.getBooleanExtra(EXTRA_SNOOZED, false) ?: false
        val notification = createNotification(this, alarm)
        startForeground(notificationId, notification)

        play(alarm)
        currentAlarm = alarm
        val alarmActivityIntent = Intent(this, AlarmActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
            putExtra(AlarmHelper.EXTRA_ID, alarm.id)
            putExtra(AlarmHelper.EXTRA_TRIGGER_TIME, currentRingTime!!)
            putExtra(EXTRA_SNOOZED, currentRingSnoozed)
        }
        startActivity(alarmActivityIntent)
        val alarmTimeoutMinutes = Preferences.instance.getInt(
            Preferences.alarmTimeoutMinutesKey,
            ALARM_TIMEOUT_MINUTES
        )
        timeoutHandler.postDelayed({
            // the alarm may have been edited or deleted while it was ringing
            val latestAlarm = runBlocking { alarmRepository.getAlarmById(alarm.id) }
            if (latestAlarm?.shouldAutoSnooze == true) {
                AlarmHelper.snooze(
                    this,
                    latestAlarm,
                    // count from now, not from when the alarm started ringing
                    System.currentTimeMillis(),
                    latestAlarm.snoozeMinutes,
                    latestAlarm.autoSnoozeCount + 1
                )
            } else {
                showMissedNotification(alarm, alarmTimeoutMinutes)
            }
            stopSelf()
        }, alarmTimeoutMinutes * 60 * 1000L)
        return START_STICKY
    }

    private fun showMissedNotification(alarm: Alarm, alarmTimeoutMinutes: Int) {
        if (Permission.NotificationPermission.hasPermission(this)) {
            val contentIntent = PendingIntent.getActivity(
                this,
                alarm.id.toInt(),
                Intent(this, MainActivity::class.java)
                    .setAction(android.provider.AlarmClock.ACTION_SHOW_ALARMS),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationManagerCompat.from(this).notify(
                alarm.id.toInt() + MISSED_ALARM_ID_OFFSET,
                NotificationCompat.Builder(
                    this,
                    NotificationHelper.MISSED_ALARM_CHANNEL
                )
                    .setSmallIcon(R.drawable.ic_notification)
                    .setSilent(true)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setContentTitle(
                        alarm.label?.takeIf { it.isNotBlank() }?.let {
                            getString(
                                R.string.named_alarm_missed,
                                it,
                                TimeHelper.millisToFormatted(this, alarm.time)
                            )
                        } ?: getString(
                            R.string.alarm_missed,
                            TimeHelper.millisToFormatted(this, alarm.time)
                        )
                    )
                    .setContentText(
                        resources.getQuantityString(
                            R.plurals.alarm_rang_for_minutes,
                            alarmTimeoutMinutes,
                            alarmTimeoutMinutes
                        )
                    )
                    .setContentIntent(contentIntent)
                    .setAutoCancel(true)
                    .build()
            )
        }
    }

    private fun play(alarm: Alarm) {
        // stop() checks to see if we are already playing.
        stop()
        if (alarm.soundEnabled) {
            val alert: Uri? = alarm.soundUri?.toUri() ?: RingtoneManager.getDefaultUri(
                RingtoneManager.TYPE_ALARM
            )
            mediaPlayer = MediaPlayer()
            mediaPlayer!!.setOnErrorListener { mp, _, _ ->
                Log.e("Media Player", "Error occurred while playing audio.")
                mp.stop()
                mp.release()
                mediaPlayer = null
                true
            }
            try {
                mediaPlayer!!.setDataSource(this, alert!!)
                startAlarm(mediaPlayer!!)
            } catch (e: Exception) {
                Log.e("Failed to play ringtone", e.message, e)
            }
        }
        /* Start the vibrator after everything is ok with the media player */
        if (alarm.vibrate) {
            val vibrationPattern = alarm.vibrationPattern.map(Int::toLong).toLongArray()
            vibrator!!.vibrate(vibrationPattern, 0)
        } else {
            vibrator!!.cancel()
        }
        isPlaying = true
    }

    private fun startAlarm(player: MediaPlayer) {
        player.isLooping = true
        player.setAudioAttributes(NotificationHelper.audioAttributes)
        player.prepare()
        player.start()
        volumeRamp = VolumeRamp(
            player,
            Preferences.instance.getInt(Preferences.alarmVolumeRampSecondsKey, 0)
        ).apply { start() }
    }
    /**
     * Stops alarm
     */
    fun stop() {
        timeoutHandler.removeCallbacksAndMessages(null)
        if (!isPlaying) return
        isPlaying = false

        volumeRamp?.cancel()
        volumeRamp = null
        // Stop audio playing
        if (mediaPlayer != null) {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        }
        NotificationManagerCompat.from(this).cancel(notificationId)
        // Stop vibrator
        vibrator?.cancel()

        val closeAlarmAlertIntent = Intent(AlarmActivity.ALARM_ALERT_CLOSE_ACTION).apply {
            putExtra(RingingActivity.ACTION_EXTRA_KEY, RingingActivity.CLOSE_ACTION)
            `package` = packageName
        }
        sendBroadcast(closeAlarmAlertIntent)
    }

    private fun createNotification(context: Context, alarm: Alarm): Notification {
        NotificationManagerCompat.from(context).cancel(
            alarm.id.toInt() + AlarmHelper.PRE_ALARM_ID_OFFSET
        )
        val alarmActivityIntent = Intent(context, AlarmActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
            .putExtra(AlarmHelper.EXTRA_ID, alarm.id)
            .putExtra(AlarmHelper.EXTRA_TRIGGER_TIME, currentRingTime!!)
            .putExtra(EXTRA_SNOOZED, currentRingSnoozed)

        val pendingIntent = PendingIntent.getActivity(
            this@AlarmService,
            0,
            alarmActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                @Suppress("DEPRECATION")
                val backgroundActivityStartMode =
                    if (Build.VERSION.SDK_INT > Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
                    } else {
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    }
                ActivityOptions.makeBasic().apply {
                    pendingIntentCreatorBackgroundActivityStartMode =
                        backgroundActivityStartMode
                }.toBundle()
            } else {
                null
            }
        )

        val dismissAlarmIntent = Intent(ALARM_INTENT_ACTION)
            .putExtra(ACTION_EXTRA_KEY, DISMISS_ACTION)
        val onDeleteIntent = getPendingIntent(dismissAlarmIntent, 1)

        val dismissIntent = Intent(ALARM_INTENT_ACTION).putExtra(ACTION_EXTRA_KEY, DISMISS_ACTION)
        val dismissAction = NotificationCompat.Action.Builder(
            null,
            getString(R.string.dismiss),
            getPendingIntent(dismissIntent, 2)
        )
        val targetAlarmTimeMs = AlarmHelper.getAlarmTime(alarm) ?: System.currentTimeMillis()

        return NotificationCompat.Builder(context, NotificationHelper.ALARM_CHANNEL).apply {
            val formattedTime = TimeHelper.formatTime(
                context,
                java.time.Instant.ofEpochMilli(targetAlarmTimeMs)
                    .atZone(java.time.ZoneId.systemDefault())
            )

            setSmallIcon(R.drawable.ic_notification)
            setContentTitle(
                alarm.label?.takeIf { it.isNotBlank() }?.let { label ->
                    context.getString(
                        R.string.ringing_named_alarm,
                        label,
                        formattedTime
                    )
                } ?: context.getString(R.string.ringing_alarm, formattedTime)
            )
            if (currentRingSnoozed) setSubText(context.getString(R.string.snoozed))
            setAutoCancel(true)
            setColorized(true)
            setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            setColor(TextColor.PrimaryDark.getColorValue(context))
            priority = NotificationCompat.PRIORITY_MAX
            foregroundServiceBehavior = FOREGROUND_SERVICE_IMMEDIATE
            setCategory(NotificationCompat.CATEGORY_ALARM)
            setContentIntent(pendingIntent)
            setSilent(alertScreenVisible)
            if (!alertScreenVisible) setFullScreenIntent(pendingIntent, true)
            if (alarm.snoozeEnabled) {
                val snoozeIntent = Intent(ALARM_INTENT_ACTION)
                    .putExtra(ACTION_EXTRA_KEY, SNOOZE_ACTION)
                addAction(
                    NotificationCompat.Action.Builder(
                        null,
                        getString(R.string.snooze),
                        getPendingIntent(snoozeIntent, 3)
                    ).build()
                )
            }
            addAction(dismissAction.build())
            setDeleteIntent(onDeleteIntent)
            setOngoing(false)
        }.build()
    }

    private fun getPendingIntent(intent: Intent, requestCode: Int): PendingIntent =
        PendingIntent.getBroadcast(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    companion object {
        const val ALARM_INTENT_ACTION = "com.bnyro.clock.ALARM_ACTION"
        const val ACTION_EXTRA_KEY = "action"
        const val EXTRA_SNOOZED = "snoozed"
        const val DISMISS_ACTION = "DISMISS"
        const val SNOOZE_ACTION = "SNOOZE"
        const val ALERT_SHOWN_ACTION = "ALERT_SHOWN"
        const val ALERT_HIDDEN_ACTION = "ALERT_HIDDEN"
        const val ALARM_TIMEOUT_MINUTES = 10
        private const val MISSED_ALARM_ID_OFFSET = 8000

    }
}