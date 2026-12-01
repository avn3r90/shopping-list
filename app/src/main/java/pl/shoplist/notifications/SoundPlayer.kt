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
    private var dingSoundId: Int = 0
    private var loaded = false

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
                    pool.setOnLoadCompleteListener { _, _, status ->
                        if (status == 0) loaded = true
                    }
                    dingSoundId = pool.load(context, R.raw.ding, 1)
                }
        }
    }

    fun play() {
        when (sessionPreferences.state.value.notificationMode) {
            NotificationMode.SILENT -> return
            NotificationMode.VIBRATION -> vibrateShort()
            NotificationMode.SOUND -> {
                if (!loaded) return
                runCatching {
                    soundPool?.play(dingSoundId, 0.85f, 0.85f, 1, 0, 1.0f)
                }
            }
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
        loaded = false
    }
}
