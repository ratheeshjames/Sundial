package com.studio.sundial.domain.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.studio.sundial.data.preferences.AmbientTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Self-contained offline multi-channel AudioTrack PCM synthesizer generating and mixing
 * all 13 ambient soundscapes in real time without bundled MP3 files or network access.
 */
@Singleton
class ProceduralAmbientAudioEngine @Inject constructor() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var synthJob: Job? = null
    private var audioTrack: AudioTrack? = null

    @Volatile
    private var trackVolumes: FloatArray = FloatArray(AmbientTrack.entries.size)

    @Volatile
    private var masterVolume: Float = 0.7f

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _activeTrackCount = MutableStateFlow(0)
    val activeTrackCount: StateFlow<Int> = _activeTrackCount.asStateFlow()

    fun updateMix(
        volumes: Map<AmbientTrack, Float>,
        master: Float,
        autoStartWhenActive: Boolean = true
    ) {
        val next = FloatArray(AmbientTrack.entries.size)
        var activeCount = 0
        AmbientTrack.entries.forEachIndexed { idx, track ->
            val v = if (track == AmbientTrack.NONE) 0f else (volumes[track] ?: 0f).coerceIn(0f, 1f)
            next[idx] = v
            if (v > 0.005f) activeCount++
        }
        trackVolumes = next
        masterVolume = master.coerceIn(0f, 1f)
        _activeTrackCount.value = activeCount

        if (activeCount == 0 || masterVolume <= 0.005f) {
            stop()
        } else if (autoStartWhenActive && !_isPlaying.value) {
            start()
        }
    }

    fun start() {
        if (_isPlaying.value) return
        if (_activeTrackCount.value == 0 || masterVolume <= 0.005f) return

        val minBufBytes = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBufBytes <= 0) return

        val bufferSizeBytes = (minBufBytes * 2).coerceAtLeast(CHUNK_SAMPLES * 2)
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSizeBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        audioTrack = track
        _isPlaying.value = true

        synthJob = scope.launch {
            val state = SynthState()
            val pcmBuffer = ShortArray(CHUNK_SAMPLES)
            try {
                track.play()
                while (isActive && _isPlaying.value) {
                    val vols = trackVolumes
                    val master = masterVolume
                    renderChunk(pcmBuffer, vols, master, state)
                    val written = track.write(pcmBuffer, 0, pcmBuffer.size, AudioTrack.WRITE_BLOCKING)
                    if (written < 0) break
                }
            } catch (_: Throwable) {
                // Gracefully stop if audio focus or device hardware disconnects
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.release()
                }
                if (audioTrack === track) {
                    audioTrack = null
                }
                _isPlaying.value = false
            }
        }
    }

    fun stop() {
        _isPlaying.value = false
        synthJob?.cancel()
        synthJob = null
        audioTrack?.let { track ->
            runCatching {
                track.pause()
                track.flush()
                track.release()
            }
        }
        audioTrack = null
    }

    fun release() {
        stop()
    }

    /**
     * Renders a seamless procedural PCM buffer mixing all active ambient channels.
     * Exposed internally so JVM unit tests can verify non-silent multi-channel DSP output.
     */
    internal fun renderChunk(
        output: ShortArray,
        volumes: FloatArray,
        master: Float,
        state: SynthState
    ) {
        val sampleRateD = SAMPLE_RATE.toDouble()
        for (i in output.indices) {
            val t = state.sampleIndex / sampleRateD
            val white = state.rng.nextFloat() * 2f - 1f
            val pink = state.nextPink(white)
            val brown = state.nextBrown(white)
            var mixed = 0f

            // 1. TIC_TAC — Mechanical escapement pendular tick/tock (1 Hz)
            val vTic = volumes[AmbientTrack.TIC_TAC.ordinal]
            if (vTic > 0.005f) {
                val secPhase = state.sampleIndex % SAMPLE_RATE
                val isTick = (state.sampleIndex / SAMPLE_RATE) % 2L == 0L
                if (secPhase < 700) {
                    val env = exp(-secPhase / 95.0).toFloat()
                    val freq = if (isTick) 2150.0 else 1680.0
                    val click = (sin(2.0 * PI * freq * secPhase / sampleRateD).toFloat() * 0.7f + white * 0.3f) * env
                    mixed += click * 0.55f * vTic
                }
            }

            // 2. COUNTDOWN — Crisp quartz sub-second double pulse
            val vCount = volumes[AmbientTrack.COUNTDOWN.ordinal]
            if (vCount > 0.005f) {
                val subPhase = state.sampleIndex % (SAMPLE_RATE / 2)
                if (subPhase < 420) {
                    val env = exp(-subPhase / 55.0).toFloat()
                    val tone = sin(2.0 * PI * 3200.0 * subPhase / sampleRateD).toFloat()
                    mixed += tone * env * 0.35f * vCount
                }
            }

            // 3. WIND_WITH_CRICKETS — Filtered breeze + rhythmic 4.3kHz cricket stridulation
            val vCrickets = volumes[AmbientTrack.WIND_WITH_CRICKETS.ordinal]
            if (vCrickets > 0.005f) {
                val windLfo = (0.55 + 0.45 * sin(2.0 * PI * 0.14 * t)).toFloat()
                val windBed = state.lpWindCrickets(pink, 0.06f) * windLfo * 0.45f
                val chirpCycle = (t % 1.35)
                val chirpGate = if (chirpCycle < 0.24) {
                    val pulse = sin(2.0 * PI * 28.0 * chirpCycle).coerceAtLeast(0.0)
                    (pulse * sin(PI * chirpCycle / 0.24)).toFloat()
                } else 0f
                val cricket = (sin(2.0 * PI * 4280.0 * t) + 0.4 * sin(2.0 * PI * 4620.0 * t)).toFloat() * chirpGate * 0.14f
                mixed += (windBed + cricket) * vCrickets
            }

            // 4. CLASS_ROOM — Warm indoor room tone + soft pencil scratch rustles
            val vClass = volumes[AmbientTrack.CLASS_ROOM.ordinal]
            if (vClass > 0.005f) {
                val roomTone = state.lpClassroom(brown, 0.08f) * 0.32f
                val scratch = if (state.rng.nextFloat() < 0.0012f) {
                    state.classScratchEnv = 0.28f
                    0f
                } else {
                    state.classScratchEnv *= 0.994f
                    white * state.classScratchEnv * 0.25f
                }
                mixed += (roomTone + scratch) * vClass
            }

            // 5. WILDERNESS — Woodland canopy pink breeze + sparse gentle birdsong glides
            val vWild = volumes[AmbientTrack.WILDERNESS.ordinal]
            if (vWild > 0.005f) {
                val canopy = state.lpWilderness(pink, 0.11f) * (0.5f + 0.35f * sin(2.0 * PI * 0.09 * t).toFloat()) * 0.38f
                val birdCycle = t % 4.8
                val bird = if (birdCycle in 0.2..0.52) {
                    val norm = (birdCycle - 0.2) / 0.32
                    val freq = 2300.0 + 750.0 * sin(PI * norm)
                    val env = sin(PI * norm).toFloat()
                    sin(2.0 * PI * freq * birdCycle).toFloat() * env * 0.11f
                } else 0f
                mixed += (canopy + bird) * vWild
            }

            // 6. STREAM — Babbling brook water modulation + soft resonant bubbles
            val vStream = volumes[AmbientTrack.STREAM.ordinal]
            if (vStream > 0.005f) {
                val ripple = (0.65 + 0.35 * sin(2.0 * PI * 0.65 * t) * cos(2.0 * PI * 1.13 * t)).toFloat()
                val brook = state.lpStream(pink, 0.22f) * ripple * 0.48f
                if (state.rng.nextFloat() < 0.0005f) {
                    state.bubbleEnv = 0.22f
                    state.bubbleFreq = 780f + state.rng.nextFloat() * 640f
                }
                state.bubbleEnv *= 0.9965f
                val bubble = sin(2.0 * PI * state.bubbleFreq * t).toFloat() * state.bubbleEnv * 0.3f
                mixed += (brook + bubble) * vStream
            }

            // 7. OCEAN_SHORE — Slow 0.11 Hz surf wave swell & receding foam
            val vOcean = volumes[AmbientTrack.OCEAN_SHORE.ordinal]
            if (vOcean > 0.005f) {
                val waveRaw = 0.5 + 0.5 * sin(2.0 * PI * 0.11 * t - 0.5 * sin(2.0 * PI * 0.11 * t))
                val waveEnv = (0.18 + 0.82 * waveRaw * waveRaw).toFloat()
                val foam = state.lpOcean(pink * 0.7f + brown * 0.5f, 0.05f + 0.24f * waveEnv)
                mixed += foam * waveEnv * 0.62f * vOcean
            }

            // 8. RAIN — Full-spectrum textured rainfall + stochastic high-freq droplets
            val vRain = volumes[AmbientTrack.RAIN.ordinal]
            if (vRain > 0.005f) {
                val sheet = state.lpRain(pink, 0.36f) * 0.45f
                val drop = if (state.rng.nextFloat() < 0.0045f) (white * 0.42f) else 0f
                mixed += (sheet + drop) * vRain
            }

            // 9. CAFE — Warm mid-low ambient chatter bed + distant soft porcelain clinks
            val vCafe = volumes[AmbientTrack.CAFE.ordinal]
            if (vCafe > 0.005f) {
                val chatterLfo = (0.7 + 0.3 * sin(2.0 * PI * 0.37 * t) * sin(2.0 * PI * 0.81 * t)).toFloat()
                val murmur = state.lpCafe(brown * 0.65f + pink * 0.35f, 0.14f) * chatterLfo * 0.5f
                if (state.rng.nextFloat() < 0.00018f) {
                    state.clinkEnv = 0.25f
                }
                state.clinkEnv *= 0.9975f
                val clink = (sin(2.0 * PI * 2950.0 * t) * 0.6 + sin(2.0 * PI * 4410.0 * t) * 0.4).toFloat() * state.clinkEnv * 0.22f
                mixed += (murmur + clink) * vCafe
            }

            // 10. BONFIRE — Deep hearth rumble + warm crackling ember pops
            val vFire = volumes[AmbientTrack.BONFIRE.ordinal]
            if (vFire > 0.005f) {
                val rumble = state.lpFire(brown, 0.05f) * (0.7f + 0.3f * sin(2.0 * PI * 0.55 * t).toFloat()) * 0.65f
                val crackle = if (state.rng.nextFloat() < 0.0014f) {
                    (state.rng.nextFloat() * 2f - 1f) * 0.72f
                } else 0f
                mixed += (rumble + crackle) * vFire
            }

            // 11. LIBRARY — Ultra-quiet warm room stillness + rare page turn swish
            val vLib = volumes[AmbientTrack.LIBRARY.ordinal]
            if (vLib > 0.005f) {
                val stillness = state.lpLibrary(brown, 0.035f) * 0.26f
                if (state.rng.nextFloat() < 0.00009f) {
                    state.pageEnv = 0.32f
                }
                state.pageEnv *= 0.9985f
                val pageSwish = pink * state.pageEnv * 0.28f
                mixed += (stillness + pageSwish) * vLib
            }

            // 12. WIND — Sweeping dual-LFO resonant air currents
            val vWind = volumes[AmbientTrack.WIND.ordinal]
            if (vWind > 0.005f) {
                val gust = (0.35 + 0.65 * (0.5 + 0.5 * sin(2.0 * PI * 0.08 * t + 0.7 * sin(2.0 * PI * 0.03 * t)))).toFloat()
                val cutoff = 0.03f + 0.14f * gust
                val air = state.lpWind(pink, cutoff) * gust * 0.62f
                mixed += air * vWind
            }

            // Soft-clip mixed output smoothly via tanh to avoid harsh digital clipping
            val fadeGain = if (state.sampleIndex < FADE_IN_SAMPLES) {
                state.sampleIndex.toFloat() / FADE_IN_SAMPLES.toFloat()
            } else {
                1f
            }
            val scaled = tanh((mixed * master * fadeGain * 1.15f).toDouble()).toFloat()
            output[i] = (scaled * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            state.sampleIndex++
        }
    }

    internal class SynthState(val rng: Random = Random(0x501D1A1)) {
        var sampleIndex: Long = 0L

        // Paul Kellet Pink Noise filter taps
        private var b0 = 0f
        private var b1 = 0f
        private var b2 = 0f
        private var b3 = 0f
        private var b4 = 0f
        private var b5 = 0f
        private var b6 = 0f

        // Brown noise integrator
        private var brownLast = 0f

        // Per-channel 1-pole low-pass filter states
        private var lpWindCricketsState = 0f
        private var lpClassroomState = 0f
        private var lpWildernessState = 0f
        private var lpStreamState = 0f
        private var lpOceanState = 0f
        private var lpRainState = 0f
        private var lpCafeState = 0f
        private var lpFireState = 0f
        private var lpLibraryState = 0f
        private var lpWindState = 0f

        // Transient impulse envelopes
        var classScratchEnv = 0f
        var bubbleEnv = 0f
        var bubbleFreq = 920f
        var clinkEnv = 0f
        var pageEnv = 0f

        fun nextPink(white: Float): Float {
            b0 = 0.99886f * b0 + white * 0.0555179f
            b1 = 0.99332f * b1 + white * 0.0750759f
            b2 = 0.96900f * b2 + white * 0.1538520f
            b3 = 0.86650f * b3 + white * 0.3104856f
            b4 = 0.55000f * b4 + white * 0.5329522f
            b5 = -0.7616f * b5 - white * 0.0168980f
            val pink = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362f) * 0.11f
            b6 = white * 0.115926f
            return pink
        }

        fun nextBrown(white: Float): Float {
            brownLast = (brownLast + 0.02f * white) / 1.02f
            return brownLast * 3.2f
        }

        fun lpWindCrickets(x: Float, alpha: Float): Float {
            lpWindCricketsState += alpha * (x - lpWindCricketsState)
            return lpWindCricketsState
        }

        fun lpClassroom(x: Float, alpha: Float): Float {
            lpClassroomState += alpha * (x - lpClassroomState)
            return lpClassroomState
        }

        fun lpWilderness(x: Float, alpha: Float): Float {
            lpWildernessState += alpha * (x - lpWildernessState)
            return lpWildernessState
        }

        fun lpStream(x: Float, alpha: Float): Float {
            lpStreamState += alpha * (x - lpStreamState)
            return lpStreamState
        }

        fun lpOcean(x: Float, alpha: Float): Float {
            lpOceanState += alpha * (x - lpOceanState)
            return lpOceanState
        }

        fun lpRain(x: Float, alpha: Float): Float {
            lpRainState += alpha * (x - lpRainState)
            return lpRainState
        }

        fun lpCafe(x: Float, alpha: Float): Float {
            lpCafeState += alpha * (x - lpCafeState)
            return lpCafeState
        }

        fun lpFire(x: Float, alpha: Float): Float {
            lpFireState += alpha * (x - lpFireState)
            return lpFireState
        }

        fun lpLibrary(x: Float, alpha: Float): Float {
            lpLibraryState += alpha * (x - lpLibraryState)
            return lpLibraryState
        }

        fun lpWind(x: Float, alpha: Float): Float {
            lpWindState += alpha * (x - lpWindState)
            return lpWindState
        }
    }

    companion object {
        const val SAMPLE_RATE = 44_100
        private const val CHUNK_SAMPLES = 2_048
        private const val FADE_IN_SAMPLES = 4_410 // 100ms smooth ramp
    }
}
