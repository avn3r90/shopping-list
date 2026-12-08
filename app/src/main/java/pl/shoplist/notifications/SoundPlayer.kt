package pl.shoplist.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import pl.shoplist.R
import pl.shoplist.data.local.SessionPreferences

class SoundPlayer(
    private val context: Context,
    private val sessionPreferences: SessionPreferences
) {

    private var soundPool: SoundPool? = null
    private val soundIds = mutableMapOf<NotificationSound, Int>()
    private val loadedSampleIds = mutableSetOf<Int>()

    init {
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            soundPool = SoundPool.Builder()
                .setMaxStreams(3)
                .setAudioAttributes(attrs)
                .build()
                .also { pool ->
                    pool.setOnLoadCompleteListener { _, sampleId, status ->
                        if (status == 0) loadedSampleIds.add(sampleId)
                    }
                    soundIds[NotificationSound.DING] = pool.load(context, R.raw.ding, 1)
                    soundIds[NotificationSound.CLICK] = pool.load(context, R.raw.click, 1)
                    soundIds[NotificationSound.WHISTLE] = pool.load(context, R.raw.whistle, 1)
                    soundIds[NotificationSound.POP] = pool.load(context, R.raw.pop, 1)
                    soundIds[NotificationSound.CHIME] = pool.load(context, R.raw.chime, 1)
                }
        }
    }

    fun play() {
        when (sessionPreferences.state.value.notificationMode) {
            NotificationMode.SILENT -> return
            NotificationMode.VIBRATION -> vibrateShort()
            NotificationMode.SOUND -> {
                playSound(sessionPreferences.state.value.notificationSound)
            }
        }
    }

    fun playPreview(sound: NotificationSound) {
        playSound(sound)
    }

    private fun playSound(sound: NotificationSound) {
        val sampleId = soundIds[sound] ?: return
        if (sampleId !in loadedSampleIds) return
        runCatching {
            soundPool?.play(sampleId, 0.85f, 0.85f, 1, 0, 1.0f)
        }
    }

    private fun vibrateShort() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return
            vibrator.vibrate(VibrationEffect.createOneShot(35L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    fun release() {
        runCatching { soundPool?.release() }
        soundPool = null
        soundIds.clear()
        loadedSampleIds.clear()
    }
}
