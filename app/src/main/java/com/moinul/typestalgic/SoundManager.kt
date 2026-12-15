package com.moinul.typestalgic

import android.content.Context
import android.media.*
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundManager(context: Context) {
    private val soundPool: SoundPool
    private var keyId = 0
    private var spaceId = 0
    private var bellId = 0
    private var customLoaded = false

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attrs).build()
        val res = context.resources
        val pkg = context.packageName
        val k = res.getIdentifier("key_strike", "raw", pkg)
        val s = res.getIdentifier("space_bar", "raw", pkg)
        val b = res.getIdentifier("bell_ding", "raw", pkg)
        if (k != 0 && s != 0 && b != 0) {
            keyId = soundPool.load(context, k, 1)
            spaceId = soundPool.load(context, s, 1)
            bellId = soundPool.load(context, b, 1)
            customLoaded = true
        }
    }

    fun playKey(pitch: Float = 1.0f) {
        if (customLoaded) soundPool.play(keyId, 1f, 1f, 1, 0, pitch)
        else synthClack(false)
    }

    fun playSpace() {
        if (customLoaded) soundPool.play(spaceId, 1f, 1f, 1, 0, 0.95f)
        else synthClack(true)
    }

    fun playBell() {
        if (customLoaded) soundPool.play(bellId, 1f, 1f, 1, 0, 1.0f)
        else synthBell()
    }

    private fun synthClack(isSpace: Boolean) {
        Thread {
            val sr = 22050
            val samples = (sr * (if (isSpace) 52 else 34)) / 1000
            val buf = ShortArray(samples)
            val freq = if (isSpace) 175.0 else 330.0
            for (i in 0 until samples) {
                val t = i.toDouble() / sr
                val env = exp(-t * 95.0)
                val noise = (Random.nextDouble() * 2.0 - 1.0) * 0.65
                val thump = sin(2.0 * Math.PI * freq * t) * 0.7
                buf[i] = ((noise + thump) * env * 32000).toInt().coerceIn(-32767, 32767).toShort()
            }
            playPcm(buf, sr)
        }.start()
    }

    private fun synthBell() {
        Thread {
            val sr = 22050
            val samples = (sr * 420) / 1000
            val buf = ShortArray(samples)
            for (i in 0 until samples) {
                val t = i.toDouble() / sr
                val env = exp(-t * 8.5)
                val ding = (sin(2.0 * Math.PI * 1760.0 * t) * 0.6 + sin(2.0 * Math.PI * 3520.0 * t) * 0.3) * env
                buf[i] = (ding * 24000).toInt().coerceIn(-32767, 32767).toShort()
            }
            playPcm(buf, sr)
        }.start()
    }

    private fun playPcm(data: ShortArray, sr: Int) {
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(data.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(data, 0, data.size)
            track.play()
        } catch (_: Exception) {}
    }

    fun release() = soundPool.release()
}
