package br.com.crvg.newsapp.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import br.com.crvg.newsapp.R

class SoundFeedback(context: Context) : AutoCloseable {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val soundPool = SoundPool.Builder()
        .setMaxStreams(1)
        .setAudioAttributes(AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build())
        .build()
    private var soundId = 0
    private var loaded = false

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (sampleId == soundId) loaded = status == 0
        }
        soundId = soundPool.load(context, R.raw.ui_click, 1)
    }

    fun play(enabled: Boolean) {
        if (enabled && loaded && audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            soundPool.play(soundId, 0.18f, 0.18f, 1, 0, 1f)
        }
    }

    override fun close() = soundPool.release()
}
