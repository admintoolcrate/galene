package cc.toolcrate.galene.playback

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import cc.toolcrate.galene.GaleneApp
import cc.toolcrate.galene.MainActivity
import cc.toolcrate.galene.R
import cc.toolcrate.galene.sound.minutesLeft
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch

/**
 * Keeps the noise going with the screen locked or another app open, and gives it the usual
 * media controls: the notification, the lock screen, headphone and car buttons. Previous and
 * next switch sound. It exists only while something is playing or paused.
 */
class PlaybackService : Service() {
    private val scope = MainScope()
    private lateinit var session: MediaSessionCompat
    private lateinit var wakeLock: PowerManager.WakeLock
    private val playback get() = (application as GaleneApp).playback
    private var noisyRegistered = false
    /** Commands waiting for the last sound to be read: don't go away before they've run. */
    private var pending = 0

    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) playback.becomingNoisy()
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "galene:playing")
            .apply { setReferenceCounted(false) }
        session = MediaSessionCompat(this, "Galene").apply {
            setSessionActivity(openApp())
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() = playback.play()
                override fun onPause() = playback.pause()
                override fun onStop() = playback.stop()
                override fun onSkipToNext() = playback.nextSound()
                override fun onSkipToPrevious() = playback.previousSound()
                override fun onCustomAction(action: String, extras: android.os.Bundle?) {
                    if (action == ACTION_STOP) playback.stop()
                }
            })
            isActive = true
        }
        // Redrawn only when something shown changes: once a minute with the timer, not every second.
        scope.launch { playback.state.distinctUntilChangedBy { Triple(it.status, it.sound, subtitle(it)) }.collect(::render) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Always foreground first: Android requires it soon after startForegroundService.
        goForeground(playback.state.value)
        val action = intent?.action
        pending++
        playback.whenLoaded {
            pending--
            when (action) {
                ACTION_PLAY -> playback.play()
                ACTION_PAUSE -> playback.pause()
                ACTION_TOGGLE -> playback.toggle()
                ACTION_STOP -> playback.stop()
                ACTION_NEXT -> playback.nextSound()
                ACTION_PREVIOUS -> playback.previousSound()
            }
            if (playback.state.value.status == Status.Stopped) finish()
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Swiping the app away leaves the noise playing (that's the point); a paused one goes.
        if (playback.state.value.status != Status.Playing) playback.stop()
    }

    override fun onDestroy() {
        scope.cancel()
        if (noisyRegistered) unregisterReceiver(noisy)
        if (wakeLock.isHeld) wakeLock.release()
        session.isActive = false
        session.release()
        super.onDestroy()
    }

    // Galene asks for no notification permission: a media-session notification is exempt from it
    // (Android 13 and later), and the service's own notification needs none.
    @SuppressLint("NotificationPermission")
    private fun render(state: PlayerState) {
        val playing = state.status == Status.Playing
        // The CPU must stay awake to keep making noise with the screen off.
        if (playing && !wakeLock.isHeld) wakeLock.acquire(12 * 60 * 60 * 1000L)
        if (!playing && wakeLock.isHeld) wakeLock.release()
        if (playing && !noisyRegistered) {
            ContextCompat.registerReceiver(
                this, noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            noisyRegistered = true
        }
        if (!playing && noisyRegistered) {
            unregisterReceiver(noisy); noisyRegistered = false
        }

        session.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, state.sound.label)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, getString(R.string.app_name))
                .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE, subtitle(state))
                .build(),
        )
        session.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setState(
                    when (state.status) {
                        Status.Playing -> PlaybackStateCompat.STATE_PLAYING
                        Status.Paused -> PlaybackStateCompat.STATE_PAUSED
                        Status.Stopped -> PlaybackStateCompat.STATE_STOPPED
                    },
                    PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN, 1f,
                )
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_PLAY_PAUSE or PlaybackStateCompat.ACTION_STOP or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS,
                )
                .addCustomAction(ACTION_STOP, getString(R.string.stop), R.drawable.ic_stop)
                .build(),
        )

        if (state.status == Status.Stopped) {
            if (pending == 0) finish()
        } else {
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(state))
        }
    }

    private fun subtitle(state: PlayerState): String = when {
        state.fadingOut -> getString(R.string.status_fading)
        state.status == Status.Paused -> getString(R.string.status_paused)
        state.timerLeftMs > 0 -> minutesLeft(state.timerLeftMs).let {
            resources.getQuantityString(R.plurals.status_stops_in_minutes, it, it)
        }
        else -> getString(R.string.status_playing)
    }

    private fun goForeground(state: PlayerState) {
        try {
            ServiceCompat.startForeground(
                this, NOTIFICATION_ID, notification(state),
                if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
            )
        } catch (e: RuntimeException) {
            // Started from the background where Android doesn't allow it: nothing to show.
            stopSelf()
        }
    }

    private fun finish() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun notification(state: PlayerState): Notification {
        val playing = state.status == Status.Playing && !state.fadingOut
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(state.sound.label)
            .setContentText(subtitle(state))
            .setContentIntent(openApp())
            .setDeleteIntent(command(ACTION_STOP))
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setOngoing(state.status == Status.Playing)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .addAction(R.drawable.ic_previous, getString(R.string.previous_sound), command(ACTION_PREVIOUS))
            .addAction(
                if (playing) R.drawable.ic_pause else R.drawable.ic_play,
                getString(if (playing) R.string.pause else R.string.play),
                command(if (playing) ACTION_PAUSE else ACTION_PLAY),
            )
            .addAction(R.drawable.ic_next, getString(R.string.next_sound), command(ACTION_NEXT))
            .addAction(R.drawable.ic_stop, getString(R.string.stop), command(ACTION_STOP))
            .setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setMediaSession(session.sessionToken)
                    .setShowActionsInCompactView(1, 3),
            )
            .build()
    }

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun command(action: String): PendingIntent = PendingIntent.getService(
        this, action.hashCode(), Intent(this, PlaybackService::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.channel_playing), NotificationManager.IMPORTANCE_LOW).apply {
                description = getString(R.string.channel_playing_description)
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            },
        )
    }

    companion object {
        private const val CHANNEL = "playing"
        private const val NOTIFICATION_ID = 1
        const val ACTION_PLAY = "cc.toolcrate.galene.PLAY"
        const val ACTION_PAUSE = "cc.toolcrate.galene.PAUSE"
        const val ACTION_TOGGLE = "cc.toolcrate.galene.TOGGLE"
        const val ACTION_STOP = "cc.toolcrate.galene.STOP"
        const val ACTION_NEXT = "cc.toolcrate.galene.NEXT"
        const val ACTION_PREVIOUS = "cc.toolcrate.galene.PREVIOUS"
    }
}
