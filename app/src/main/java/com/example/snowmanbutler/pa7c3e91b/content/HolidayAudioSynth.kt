package com.example.snowmanbutler.pa7c3e91b.content

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.util.Log
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal enum class AudioAnchorId {
    TREE_MUSIC_BOX,
    TREE_BELLS,
    SNOWMAN_VOICE,
}

internal data class SpatialAudioAnchor(
    val id: AudioAnchorId,
    val position: Vector3,
    val refDistance: Float = 1.2f,
    val maxDistance: Float = 6.5f,
    val rolloff: Float = 1.15f,
)

/**
 * Procedural audio synthesizer for the Christmas MR experience.
 * Audio playback is anchored to spatial entity nodes (tree, bells, snowman) with
 * distance-attenuation parameters, ready for drop-in replacement with spatialized
 * audio tracks (music box, bells, snowman voice).
 */
internal class HolidayAudioSynth(private val appContext: Context) {
    private val sampleRate = 22050
    private var musicBoxJob: Job? = null
    private var singingJob: Job? = null
    private var miracleJob: Job? = null
    private var introJob: Job? = null
    @Volatile
    private var musicFadeOut = false
    @Volatile
    private var bgmDucked = false
    @Volatile
    private var activeMusicPlayer: MediaPlayer? = null
    @Volatile
    private var activeSingingPlayer: MediaPlayer? = null
    @Volatile
    private var activeMiraclePlayer: MediaPlayer? = null
    @Volatile
    private var listenerPosition = Vector3(0f, 1.35f, 1.65f)
    private val anchors = ConcurrentHashMap<AudioAnchorId, SpatialAudioAnchor>()

    fun registerAnchor(
        id: AudioAnchorId,
        position: Vector3,
        refDistance: Float = 1.2f,
        maxDistance: Float = 6.5f,
        rolloff: Float = 1.15f,
    ) {
        anchors[id] = SpatialAudioAnchor(id, position, refDistance, maxDistance, rolloff)
    }

    fun updateListenerPosition(position: Vector3) {
        listenerPosition = position
    }

    fun computeDistanceGain(anchorId: AudioAnchorId): Float {
        val anchor = anchors[anchorId] ?: return 1.0f
        val dx = anchor.position.x - listenerPosition.x
        val dy = anchor.position.y - listenerPosition.y
        val dz = anchor.position.z - listenerPosition.z
        val dist = sqrt(dx * dx + dy * dy + dz * dz).coerceIn(anchor.refDistance, anchor.maxDistance)
        return (anchor.refDistance / (anchor.refDistance + anchor.rolloff * (dist - anchor.refDistance)))
            .coerceIn(0.18f, 1.0f)
    }

    fun playMusicBoxLoop(scope: CoroutineScope) {
        musicBoxJob?.cancel()
        musicFadeOut = false
        musicBoxJob = scope.launch(Dispatchers.IO) {
            if (playAssetOggLoop("audio/bgm_christmas_full.ogg", AudioAnchorId.TREE_MUSIC_BOX)) {
                return@launch
            }
            if (playAssetOggLoop("audio/music_box_jingle_bells.ogg", AudioAnchorId.TREE_MUSIC_BOX)) {
                return@launch
            }
            Log.w("HolidayAudioSynth", "AUDIOTRACK_FALLBACK playMusicBoxLoop")
            var track: AudioTrack? = null
            try {
                val pcm = buildJingleBellsMusicBoxPcm()
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setLoopPoints(0, pcm.size, -1)
                track.setVolume(0.05f)
                track.play()

                // Smooth fade-in scaled by TREE_MUSIC_BOX spatial anchor attenuation
                var vol = 0.05f
                val targetVol = 0.72f * computeDistanceGain(AudioAnchorId.TREE_MUSIC_BOX)
                while (isActive && !musicFadeOut && vol < targetVol) {
                    vol = (vol + 0.08f).coerceAtMost(targetVol)
                    track.setVolume(vol)
                    delay(40)
                }
                while (isActive && !musicFadeOut) {
                    val liveTarget = 0.72f * computeDistanceGain(AudioAnchorId.TREE_MUSIC_BOX)
                    track.setVolume(liveTarget)
                    vol = liveTarget
                    delay(100)
                }
                // Smooth fade-out
                while (vol > 0.02f) {
                    vol = (vol - 0.10f).coerceAtLeast(0f)
                    track.setVolume(vol)
                    delay(35)
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun stopMusicBox() {
        musicFadeOut = true
        miracleJob?.cancel()
        try {
            activeMiraclePlayer?.stop()
            activeMiraclePlayer?.release()
        } catch (_: Throwable) {
        }
        activeMiraclePlayer = null
    }

    fun pauseAllAudio() {
        musicFadeOut = true
        bgmDucked = false
        musicBoxJob?.cancel()
        singingJob?.cancel()
        miracleJob?.cancel()
        introJob?.cancel()
        try {
            activeMusicPlayer?.stop()
            activeMusicPlayer?.release()
        } catch (_: Throwable) {
        }
        try {
            activeSingingPlayer?.stop()
            activeSingingPlayer?.release()
        } catch (_: Throwable) {
        }
        try {
            activeMiraclePlayer?.stop()
            activeMiraclePlayer?.release()
        } catch (_: Throwable) {
        }
        activeMusicPlayer = null
        activeSingingPlayer = null
        activeMiraclePlayer = null
    }

    fun playMiracleChime(scope: CoroutineScope) {
        miracleJob?.cancel()
        miracleJob = scope.launch(Dispatchers.IO) {
            if (!playAssetOggOneShot("audio/sfx_miracle_chime.ogg", AudioAnchorId.TREE_BELLS, 0.92f)) {
                playGiftUnboxChime(scope)
            }
        }
    }

    fun playMiracleChorus(scope: CoroutineScope) {
        miracleJob?.cancel()
        miracleJob = scope.launch(Dispatchers.IO) {
            bgmDucked = true
            try {
                if (!playAssetOggOneShot("audio/bgm_miracle_chorus.ogg", AudioAnchorId.TREE_MUSIC_BOX, 0.88f, isMiracle = true)) {
                    playMusicBoxLoop(scope)
                }
            } finally {
                bgmDucked = false
            }
        }
    }

    fun playMagicIntro(scope: CoroutineScope) {
        introJob?.cancel()
        introJob = scope.launch(Dispatchers.IO) {
            if (!playAssetOggOneShot("audio/sfx_magic_intro.ogg", AudioAnchorId.TREE_BELLS, 0.86f)) {
                playPlaceChime(scope)
            }
        }
    }

    fun playFunnySingingJingleBells(scope: CoroutineScope) {
        singingJob?.cancel()
        singingJob = scope.launch(Dispatchers.IO) {
            bgmDucked = true
            try {
                if (playAssetOggOneShot("audio/snowman_sing_funny.ogg", AudioAnchorId.SNOWMAN_VOICE, 0.95f)) {
                    return@launch
                }
            } finally {
                bgmDucked = false
            }
            Log.w("HolidayAudioSynth", "AUDIOTRACK_FALLBACK playFunnySingingJingleBells")
            var track: AudioTrack? = null
            try {
                val pcm = buildFunnyCartoonSingingPcm()
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setVolume(computeDistanceGain(AudioAnchorId.SNOWMAN_VOICE))
                track.play()
                delay((pcm.size * 1000L) / sampleRate + 120L)
            } catch (_: Throwable) {
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun playPlaceChime(scope: CoroutineScope) {
        scope.launch(Dispatchers.IO) {
            var track: AudioTrack? = null
            try {
                val duration = 0.36f
                val count = (sampleRate * duration).toInt()
                val pcm = ShortArray(count)
                for (i in 0 until count) {
                    val t = i.toFloat() / sampleRate
                    val f = if (t < 0.11f) 1046.5f else 1567.98f // C6 -> G6
                    val localT = if (t < 0.11f) t else (t - 0.11f)
                    val env = exp(-9.0f * localT) * (1f - exp(-90f * localT))
                    val s = sin(2.0 * PI * f * t) + 0.35 * sin(2.0 * PI * f * 2.0 * t)
                    pcm[i] = (s * env * 9000.0).toInt().coerceIn(-32767, 32767).toShort()
                }
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setVolume(computeDistanceGain(AudioAnchorId.TREE_BELLS))
                track.play()
                delay(400)
            } catch (_: Throwable) {
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun playTreeRustle(scope: CoroutineScope) {
        scope.launch(Dispatchers.IO) {
            var track: AudioTrack? = null
            try {
                val durationSec = 0.42f
                val count = (sampleRate * durationSec).toInt()
                val pcm = ShortArray(count)
                var lp = 0f
                val rng = java.util.Random()
                for (i in 0 until count) {
                    val t = i.toFloat() / sampleRate
                    val env = sin((t / durationSec) * PI).toFloat() * exp(-4.2f * t)
                    val white = rng.nextFloat() * 2f - 1f
                    lp += 0.22f * (white - lp)
                    pcm[i] = ((white - lp) * env * 4200f).toInt().coerceIn(-32767, 32767).toShort()
                }
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setVolume(computeDistanceGain(AudioAnchorId.TREE_MUSIC_BOX))
                track.play()
                delay(480)
            } catch (_: Throwable) {
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun playGiftUnboxChime(scope: CoroutineScope) {
        playToneSequence(
            scope,
            notesHz = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f, 1318.51f),
            stepSec = 0.085f,
            decay = 6.5f,
            gain = 8500f * computeDistanceGain(AudioAnchorId.TREE_BELLS),
        )
    }

    fun playBellRing(scope: CoroutineScope) {
        playToneSequence(
            scope,
            notesHz = floatArrayOf(1760f, 2093f),
            stepSec = 0.14f,
            decay = 7.5f,
            gain = 8000f * computeDistanceGain(AudioAnchorId.TREE_BELLS),
        )
    }

    fun playSnowmanVoiceChirp(scope: CoroutineScope) {
        playToneSequence(
            scope,
            notesHz = floatArrayOf(659.25f, 783.99f, 987.77f),
            stepSec = 0.095f,
            decay = 9.0f,
            gain = 7200f * computeDistanceGain(AudioAnchorId.SNOWMAN_VOICE),
        )
    }

    private fun playToneSequence(
        scope: CoroutineScope,
        notesHz: FloatArray,
        stepSec: Float,
        decay: Float,
        gain: Float,
    ) {
        scope.launch(Dispatchers.IO) {
            var track: AudioTrack? = null
            try {
                val totalSec = notesHz.size * stepSec + 0.25f
                val count = (sampleRate * totalSec).toInt()
                val mix = FloatArray(count)
                for ((idx, freq) in notesHz.withIndex()) {
                    val startSample = (idx * stepSec * sampleRate).toInt()
                    val noteLen = ((totalSec - idx * stepSec) * sampleRate).toInt()
                    for (i in 0 until noteLen) {
                        val outIdx = startSample + i
                        if (outIdx >= count) break
                        val t = i.toFloat() / sampleRate
                        val env = (1f - exp(-110f * t)) * exp(-decay * t)
                        val s = sin(2.0 * PI * freq * t) +
                            0.35 * sin(2.0 * PI * freq * 2.0 * t) +
                            0.12 * sin(2.0 * PI * freq * 3.0 * t)
                        mix[outIdx] += (s * env).toFloat() * 0.45f
                    }
                }
                val pcm = ShortArray(count) { i ->
                    (mix[i].coerceIn(-1f, 1f) * gain).toInt().coerceIn(-32767, 32767).toShort()
                }
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                delay((totalSec * 1000L).toLong() + 60L)
            } catch (_: Throwable) {
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun close() {
        musicFadeOut = true
        musicBoxJob?.cancel()
        singingJob?.cancel()
        miracleJob?.cancel()
        introJob?.cancel()
        try {
            activeMusicPlayer?.stop()
            activeMusicPlayer?.release()
        } catch (_: Throwable) {
        }
        try {
            activeSingingPlayer?.stop()
            activeSingingPlayer?.release()
        } catch (_: Throwable) {
        }
        try {
            activeMiraclePlayer?.stop()
            activeMiraclePlayer?.release()
        } catch (_: Throwable) {
        }
        activeMusicPlayer = null
        activeSingingPlayer = null
        activeMiraclePlayer = null
    }

    private fun midiToHz(midi: Int): Float = (440.0 * 2.0.pow((midi - 69) / 12.0)).toFloat()

    // Jingle Bells chorus: (MIDI note, beats)
    private fun jingleBellsNotes(octaveShift: Int): List<Pair<Int, Float>> {
        val s = octaveShift * 12
        return listOf(
            76 + s to 1f, 76 + s to 1f, 76 + s to 2f,
            76 + s to 1f, 76 + s to 1f, 76 + s to 2f,
            76 + s to 1f, 79 + s to 1f, 72 + s to 1.5f, 74 + s to 0.5f, 76 + s to 4f,
            77 + s to 1f, 77 + s to 1f, 77 + s to 1.5f, 77 + s to 0.5f,
            77 + s to 1f, 76 + s to 1f, 76 + s to 1f, 76 + s to 0.5f, 76 + s to 0.5f,
            76 + s to 1f, 74 + s to 1f, 74 + s to 1f, 76 + s to 1f, 74 + s to 2f, 79 + s to 2f,
        )
    }

    private fun buildJingleBellsMusicBoxPcm(): ShortArray {
        val beatSec = 0.27f
        val notes = jingleBellsNotes(octaveShift = 1)
        val totalSec = notes.sumOf { (it.second * beatSec).toDouble() }.toFloat()
        val totalSamples = (totalSec * sampleRate).toInt()
        val mix = FloatArray(totalSamples)

        var cursor = 0
        for ((midi, beats) in notes) {
            val durSec = beats * beatSec
            val nSamples = (durSec * sampleRate).toInt()
            val freq = midiToHz(midi)
            for (i in 0 until nSamples) {
                val idx = cursor + i
                if (idx >= totalSamples) break
                val t = i.toFloat() / sampleRate
                val env = (1f - exp(-120f * t)) * exp(-5.2f * t)
                val tone = sin(2.0 * PI * freq * t) +
                    0.35 * sin(2.0 * PI * freq * 2.0 * t) +
                    0.15 * sin(2.0 * PI * freq * 3.0 * t)
                mix[idx] += (tone * env).toFloat() * 0.42f
            }
            cursor += nSamples
        }
        return ShortArray(totalSamples) { i ->
            (mix[i].coerceIn(-1f, 1f) * 26000f).toInt().toShort()
        }
    }

    private fun buildFunnyCartoonSingingPcm(): ShortArray {
        val beatSec = 0.25f
        val notes = jingleBellsNotes(octaveShift = 1)
        val totalSec = notes.sumOf { (it.second * beatSec).toDouble() }.toFloat()
        val totalSamples = (totalSec * sampleRate).toInt()
        val pcm = ShortArray(totalSamples)

        var cursor = 0
        var phase = 0.0
        for ((idxNote, pair) in notes.withIndex()) {
            val (midi, beats) = pair
            val nSamples = (beats * beatSec * sampleRate).toInt()
            val baseFreq = midiToHz(midi) * 1.12f // bright cartoon pitch
            val wobbleDir = if (idxNote % 2 == 0) 1f else -1f
            for (i in 0 until nSamples) {
                val outIdx = cursor + i
                if (outIdx >= totalSamples) break
                val t = i.toFloat() / sampleRate
                val norm = i.toFloat() / nSamples.coerceAtLeast(1)
                val env = sin(norm * PI).toFloat().pow(0.45f)
                // Playful pitch scoop + 6.5Hz cartoon vibrato
                val scoop = 1f - 0.07f * wobbleDir * exp(-28f * t)
                val vib = 1f + 0.025f * sin(2.0 * PI * 6.5 * t).toFloat()
                val f = baseFreq * scoop * vib
                phase += 2.0 * PI * f / sampleRate
                val vocal = 0.65 * sin(phase) +
                    0.40 * sin(phase * 2.0) +
                    0.22 * sin(phase * 3.0) +
                    0.10 * sin(phase * 4.0)
                pcm[outIdx] = (vocal * env * 11500.0).toInt().coerceIn(-32767, 32767).toShort()
            }
            cursor += nSamples
        }
        return pcm
    }

    private suspend fun playAssetOggLoop(assetPath: String, anchorId: AudioAnchorId): Boolean {
        var mp: MediaPlayer? = null
        return try {
            val afd = appContext.assets.openFd(assetPath)
            mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                isLooping = true
                prepare()
                setVolume(0.05f, 0.05f)
                start()
            }
            activeMusicPlayer = mp
            var vol = 0.05f
            val targetVol = 0.78f * computeDistanceGain(anchorId)
            Log.i(
                "HolidayAudioSynth",
                "OGG_HIT asset=$assetPath anchor=$anchorId durationMs=${mp.duration} gain=${"%.2f".format(targetVol)}",
            )
            while (!musicFadeOut && vol < targetVol) {
                vol = (vol + 0.08f).coerceAtMost(targetVol)
                mp.setVolume(vol, vol)
                delay(40)
            }
            while (!musicFadeOut && mp.isPlaying) {
                val baseVol = 0.78f * computeDistanceGain(anchorId)
                val liveTarget = if (bgmDucked) 0.06f else baseVol
                if (kotlin.math.abs(liveTarget - vol) > 0.01f) {
                    mp.setVolume(liveTarget, liveTarget)
                    vol = liveTarget
                }
                delay(100)
            }
            while (vol > 0.02f) {
                vol = (vol - 0.10f).coerceAtLeast(0f)
                mp.setVolume(vol, vol)
                delay(35)
            }
            true
        } catch (t: Throwable) {
            Log.w("HolidayAudioSynth", "OGG_FALLBACK asset=$assetPath reason=${t.javaClass.simpleName}:${t.message}")
            false
        } finally {
            if (activeMusicPlayer === mp) activeMusicPlayer = null
            try {
                mp?.stop()
                mp?.release()
            } catch (_: Throwable) {
            }
        }
    }

    private suspend fun playAssetOggOneShot(
        assetPath: String,
        anchorId: AudioAnchorId,
        baseGain: Float,
        isMiracle: Boolean = false,
    ): Boolean {
        var mp: MediaPlayer? = null
        return try {
            val afd = appContext.assets.openFd(assetPath)
            mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                isLooping = false
                prepare()
                val g = (baseGain * computeDistanceGain(anchorId)).coerceIn(0.1f, 1.0f)
                setVolume(g, g)
                start()
            }
            if (anchorId == AudioAnchorId.SNOWMAN_VOICE) activeSingingPlayer = mp
            if (isMiracle) activeMiraclePlayer = mp
            val durMs = mp.duration.toLong().coerceIn(500L, 30000L)
            val initGain = (baseGain * computeDistanceGain(anchorId)).coerceIn(0.1f, 1.0f)
            Log.i(
                "HolidayAudioSynth",
                "OGG_HIT asset=$assetPath anchor=$anchorId durationMs=${mp.duration} gain=${"%.2f".format(initGain)}",
            )
            var elapsed = 0L
            while (elapsed < durMs && mp.isPlaying) {
                val g = (baseGain * computeDistanceGain(anchorId)).coerceIn(0.1f, 1.0f)
                mp.setVolume(g, g)
                delay(80)
                elapsed += 80
            }
            true
        } catch (t: Throwable) {
            Log.w("HolidayAudioSynth", "OGG_FALLBACK asset=$assetPath reason=${t.javaClass.simpleName}:${t.message}")
            false
        } finally {
            if (activeSingingPlayer === mp) activeSingingPlayer = null
            if (activeMiraclePlayer === mp) activeMiraclePlayer = null
            try {
                mp?.stop()
                mp?.release()
            } catch (_: Throwable) {
            }
        }
    }
}
