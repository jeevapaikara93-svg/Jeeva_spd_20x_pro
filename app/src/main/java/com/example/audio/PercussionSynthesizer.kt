package com.example.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * High-craft PCM synthesizer producing 44.1 kHz 16-bit mono buffers for built-in
 * Indian percussion and electronic/acoustic drum sounds.
 */
object PercussionSynthesizer {
    const val SAMPLE_RATE = 44100

    fun synthesize(soundId: String): ShortArray {
        val raw: DoubleArray = when (soundId) {
            // --- Indian Percussion ---
            "tabla_na" -> modalMembrane(
                durationSec = 0.42,
                baseFreq = 392.0,
                partials = listOf(1.0 to 1.0, 2.0 to 0.58, 2.98 to 0.34, 4.02 to 0.16),
                decays = listOf(9.5, 13.0, 18.0, 24.0),
                attackMs = 2.0,
                clickAmount = 0.35
            )
            "tabla_tin" -> modalMembrane(
                durationSec = 0.55,
                baseFreq = 370.0,
                partials = listOf(1.0 to 0.9, 1.99 to 0.65, 2.97 to 0.25),
                decays = listOf(6.2, 8.5, 14.0),
                attackMs = 3.0,
                clickAmount = 0.22
            )
            "tabla_tun" -> modalMembrane(
                durationSec = 0.62,
                baseFreq = 262.0,
                partials = listOf(1.0 to 1.0, 1.52 to 0.40, 2.01 to 0.45),
                decays = listOf(5.0, 9.0, 7.5),
                attackMs = 4.0,
                clickAmount = 0.18
            )
            "tabla_ge" -> bayanGlide(
                durationSec = 0.65,
                startFreq = 165.0,
                midFreq = 72.0,
                endFreq = 92.0,
                decay = 5.2,
                warmth = 1.4
            )
            "tabla_kat" -> shortSlap(
                durationSec = 0.16,
                bodyFreq = 145.0,
                noiseMix = 0.68,
                decay = 32.0
            )
            "dholak_na" -> modalMembrane(
                durationSec = 0.36,
                baseFreq = 440.0,
                partials = listOf(1.0 to 1.0, 1.78 to 0.42, 2.64 to 0.22),
                decays = listOf(11.0, 16.0, 22.0),
                attackMs = 1.8,
                clickAmount = 0.42
            )
            "dholak_bass" -> pitchDropDrum(
                durationSec = 0.48,
                startFreq = 175.0,
                endFreq = 68.0,
                pitchDecay = 22.0,
                ampDecay = 6.8,
                drive = 1.5,
                clickAmount = 0.25
            )
            "dholak_thapi" -> shortSlap(
                durationSec = 0.20,
                bodyFreq = 290.0,
                noiseMix = 0.52,
                decay = 22.0
            )
            "dhol_bass" -> pitchDropDrum(
                durationSec = 0.62,
                startFreq = 140.0,
                endFreq = 52.0,
                pitchDecay = 16.0,
                ampDecay = 4.8,
                drive = 1.9,
                clickAmount = 0.30
            )
            "dhol_tilli" -> modalMembrane(
                durationSec = 0.28,
                baseFreq = 560.0,
                partials = listOf(1.0 to 1.0, 1.62 to 0.45, 2.42 to 0.28),
                decays = listOf(16.0, 22.0, 28.0),
                attackMs = 1.2,
                clickAmount = 0.55
            )
            "mridangam_tha" -> pitchDropDrum(
                durationSec = 0.42,
                startFreq = 150.0,
                endFreq = 65.0,
                pitchDecay = 25.0,
                ampDecay = 8.2,
                drive = 1.25,
                clickAmount = 0.30
            )
            "mridangam_nam" -> modalMembrane(
                durationSec = 0.46,
                baseFreq = 415.0,
                partials = listOf(1.0 to 1.0, 2.0 to 0.62, 3.01 to 0.38, 4.0 to 0.20),
                decays = listOf(8.5, 11.5, 15.0, 20.0),
                attackMs = 1.6,
                clickAmount = 0.38
            )
            "manjira" -> metallicBell(
                durationSec = 0.85,
                baseFreq = 2640.0,
                ratios = listOf(1.0, 1.49, 2.13, 2.86, 3.74),
                decay = 5.4
            )
            "ghungroo" -> jingleCluster(
                durationSec = 0.38,
                bursts = 5,
                baseFreq = 3800.0
            )
            "daff" -> frameDrum(
                durationSec = 0.38,
                bodyFreq = 185.0,
                jingleGain = 0.38
            )
            "chimta" -> metallicBell(
                durationSec = 0.65,
                baseFreq = 2120.0,
                ratios = listOf(1.0, 1.38, 2.27, 3.12),
                decay = 7.2
            )
            "tasha" -> snareStyleDrum(
                durationSec = 0.26,
                toneFreq = 340.0,
                toneMix = 0.55,
                noiseMix = 0.65,
                decay = 16.0
            )
            "damaru" -> doubleTapDamaru()

            // --- Acoustic & Electronic Drums ---
            "kick_acoustic" -> pitchDropDrum(
                durationSec = 0.45,
                startFreq = 155.0,
                endFreq = 50.0,
                pitchDecay = 28.0,
                ampDecay = 7.8,
                drive = 1.45,
                clickAmount = 0.42
            )
            "kick_808" -> pitchDropDrum(
                durationSec = 0.78,
                startFreq = 135.0,
                endFreq = 42.0,
                pitchDecay = 18.0,
                ampDecay = 3.8,
                drive = 1.65,
                clickAmount = 0.24
            )
            "kick_punch" -> pitchDropDrum(
                durationSec = 0.34,
                startFreq = 190.0,
                endFreq = 58.0,
                pitchDecay = 36.0,
                ampDecay = 10.5,
                drive = 1.8,
                clickAmount = 0.55
            )
            "snare_acoustic" -> snareStyleDrum(
                durationSec = 0.34,
                toneFreq = 195.0,
                toneMix = 0.52,
                noiseMix = 0.78,
                decay = 13.0
            )
            "snare_rimshot" -> snareStyleDrum(
                durationSec = 0.28,
                toneFreq = 320.0,
                toneMix = 0.65,
                noiseMix = 0.62,
                decay = 17.5
            )
            "clap_808" -> clap808()
            "tom_high" -> pitchDropDrum(
                durationSec = 0.42,
                startFreq = 250.0,
                endFreq = 155.0,
                pitchDecay = 18.0,
                ampDecay = 7.5,
                drive = 1.15,
                clickAmount = 0.28
            )
            "tom_mid" -> pitchDropDrum(
                durationSec = 0.48,
                startFreq = 185.0,
                endFreq = 112.0,
                pitchDecay = 16.0,
                ampDecay = 6.5,
                drive = 1.2,
                clickAmount = 0.25
            )
            "tom_floor" -> pitchDropDrum(
                durationSec = 0.58,
                startFreq = 128.0,
                endFreq = 72.0,
                pitchDecay = 14.0,
                ampDecay = 5.2,
                drive = 1.3,
                clickAmount = 0.24
            )
            "rim_click" -> shortWoodClick(880.0, 0.08)

            // --- Cymbals & Hats ---
            "hihat_closed" -> hiHat(durationSec = 0.11, decay = 42.0)
            "hihat_open" -> hiHat(durationSec = 0.72, decay = 5.2)
            "hihat_pedal" -> hiHat(durationSec = 0.08, decay = 55.0)
            "crash_cymbal" -> crashCymbal(durationSec = 1.35)
            "ride_cymbal" -> rideCymbal(durationSec = 1.15)

            // --- World & FX ---
            "conga_high" -> pitchDropDrum(
                durationSec = 0.34,
                startFreq = 360.0,
                endFreq = 240.0,
                pitchDecay = 26.0,
                ampDecay = 10.5,
                drive = 1.2,
                clickAmount = 0.45
            )
            "conga_low" -> pitchDropDrum(
                durationSec = 0.46,
                startFreq = 225.0,
                endFreq = 152.0,
                pitchDecay = 20.0,
                ampDecay = 7.2,
                drive = 1.2,
                clickAmount = 0.28
            )
            "bongo_high" -> pitchDropDrum(
                durationSec = 0.26,
                startFreq = 490.0,
                endFreq = 340.0,
                pitchDecay = 32.0,
                ampDecay = 13.5,
                drive = 1.15,
                clickAmount = 0.35
            )
            "cowbell" -> cowbell(durationSec = 0.42)
            "shaker" -> shaker(durationSec = 0.18)

            // --- Studio Metronome Clicks ---
            "__metro_accent" -> shortWoodClick(1680.0, 0.055)
            "__metro_tick" -> shortWoodClick(1120.0, 0.045)

            else -> pitchDropDrum(0.35, 160.0, 60.0, 24.0, 9.0, 1.3, 0.3)
        }
        return normalizeToShortArray(raw)
    }

    private fun modalMembrane(
        durationSec: Double,
        baseFreq: Double,
        partials: List<Pair<Double, Double>>,
        decays: List<Double>,
        attackMs: Double,
        clickAmount: Double
    ): DoubleArray {
        val len = (durationSec * SAMPLE_RATE).toInt()
        val out = DoubleArray(len)
        val rng = Random(42)
        val attackSamples = ((attackMs / 1000.0) * SAMPLE_RATE).toInt().coerceAtLeast(1)

        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val envAttack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            var sum = 0.0
            for (pIdx in partials.indices) {
                val (ratio, amp) = partials[pIdx]
                val dec = decays.getOrElse(pIdx) { 10.0 }
                sum += amp * sin(2.0 * PI * baseFreq * ratio * t) * exp(-dec * t)
            }
            val click = if (t < 0.015) {
                (rng.nextDouble() * 2.0 - 1.0) * clickAmount * exp(-220.0 * t)
            } else 0.0
            out[i] = envAttack * (sum + click)
        }
        return out
    }

    private fun pitchDropDrum(
        durationSec: Double,
        startFreq: Double,
        endFreq: Double,
        pitchDecay: Double,
        ampDecay: Double,
        drive: Double,
        clickAmount: Double
    ): DoubleArray {
        val len = (durationSec * SAMPLE_RATE).toInt()
        val out = DoubleArray(len)
        val rng = Random(101)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = endFreq + (startFreq - endFreq) * exp(-pitchDecay * t)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val body = sin(phase) * exp(-ampDecay * t)
            val click = if (t < 0.012) {
                (rng.nextDouble() * 2.0 - 1.0) * clickAmount * exp(-280.0 * t)
            } else 0.0
            out[i] = tanh((body + click) * drive)
        }
        return out
    }

    private fun bayanGlide(
        durationSec: Double,
        startFreq: Double,
        midFreq: Double,
        endFreq: Double,
        decay: Double,
        warmth: Double
    ): DoubleArray {
        val len = (durationSec * SAMPLE_RATE).toInt()
        val out = DoubleArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = when {
                t < 0.09 -> startFreq + (midFreq - startFreq) * (t / 0.09)
                else -> midFreq + (endFreq - midFreq) * ((t - 0.09) / (durationSec - 0.09)).coerceIn(0.0, 1.0)
            }
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val fundamental = sin(phase)
            val second = 0.28 * sin(phase * 2.0) * exp(-10.0 * t)
            out[i] = tanh((fundamental + second) * warmth) * exp(-decay * t)
        }
        return out
    }

    private fun shortSlap(
        durationSec: Double,
        bodyFreq: Double,
        noiseMix: Double,
        decay: Double
    ): DoubleArray {
        val len = (durationSec * SAMPLE_RATE).toInt()
        val out = DoubleArray(len)
        val rng = Random(77)
        var lp = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val n = rng.nextDouble() * 2.0 - 1.0
            lp = lp * 0.55 + n * 0.45
            val tone = sin(2.0 * PI * bodyFreq * t) * exp(-decay * 0.9 * t)
            val noise = lp * exp(-decay * t)
            out[i] = tanh((tone * (1.0 - noiseMix * 0.5) + noise * noiseMix) * 1.4)
        }
        return out
    }

    private fun snareStyleDrum(
        durationSec: Double,
        toneFreq: Double,
        toneMix: Double,
        noiseMix: Double,
        decay: Double
    ): DoubleArray {
        val len = (durationSec * SAMPLE_RATE).toInt()
        val out = DoubleArray(len)
        val rng = Random(202)
        var prevNoise = 0.0
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = toneFreq * (1.0 + 0.65 * exp(-45.0 * t))
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val tone = sin(phase) * exp(-decay * 1.3 * t)
            val white = rng.nextDouble() * 2.0 - 1.0
            val hp = white - 0.45 * prevNoise
            prevNoise = white
            val snareWire = hp * exp(-decay * 0.85 * t)
            out[i] = tanh((tone * toneMix + snareWire * noiseMix) * 1.35)
        }
        return out
    }

    private fun clap808(): DoubleArray {
        val len = (0.36 * SAMPLE_RATE).toInt()
        val out = DoubleArray(len)
        val rng = Random(303)
        val tapTimes = doubleArrayOf(0.0, 0.011, 0.022, 0.034)
        var bp = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val white = rng.nextDouble() * 2.0 - 1.0
            bp = bp * 0.65 + white * 0.35
            var env = 0.0
            for (tap in tapTimes) {
                if (t >= tap && t < tap + 0.018) {
                    env += exp(-180.0 * (t - tap))
                }
            }
            if (t >= 0.034) {
                env += 0.75 * exp(-14.0 * (t - 0.034))
            }
            out[i] = tanh(bp * env * 1.8)
        }
        return out
    }

    private fun metallicBell(
        durationSec: Double,
        baseFreq: Double,
        ratios: List<Double>,
        decay: Double
    ): DoubleArray {
        val len = (durationSec * SAMPLE_RATE).toInt()
        val out = DoubleArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            var sum = 0.0
            ratios.forEachIndexed { idx, r ->
                val amp = 1.0 / (idx + 1.0)
                sum += amp * sin(2.0 * PI * baseFreq * r * t) * exp(-(decay + idx * 1.4) * t)
            }
            out[i] = sum * 0.65
        }
        return out
    }

    private fun jingleCluster(durationSec: Double, bursts: Int, baseFreq: Double): DoubleArray {
        val len = (durationSec * SAMPLE_RATE).toInt()
        val out = DoubleArray(len)
        val rng = Random(505)
        for (b in 0 until bursts) {
            val start = ((b.toDouble() / bursts) * (len * 0.45)).toInt()
            val f = baseFreq + b * 420.0
            for (i in start until len) {
                val dt = (i - start).toDouble() / SAMPLE_RATE
                val ring = (sin(2.0 * PI * f * dt) + 0.6 * sin(2.0 * PI * f * 1.47 * dt)) * exp(-18.0 * dt)
                val hiss = (rng.nextDouble() * 2.0 - 1.0) * 0.25 * exp(-25.0 * dt)
                out[i] += (ring + hiss) * (1.0 / bursts) * 1.4
            }
        }
        return out
    }

    private fun frameDrum(durationSec: Double, bodyFreq: Double, jingleGain: Double): DoubleArray {
        val body = pitchDropDrum(durationSec, bodyFreq * 1.4, bodyFreq, 20.0, 8.5, 1.35, 0.32)
        val jingle = jingleCluster(durationSec, 3, 3400.0)
        return DoubleArray(body.size) { idx ->
            tanh(body[idx] + jingle[idx] * jingleGain)
        }
    }

    private fun doubleTapDamaru(): DoubleArray {
        val hit1 = pitchDropDrum(0.16, 460.0, 290.0, 35.0, 20.0, 1.2, 0.35)
        val hit2 = pitchDropDrum(0.20, 420.0, 270.0, 32.0, 16.0, 1.2, 0.30)
        val offset = (0.075 * SAMPLE_RATE).toInt()
        val out = DoubleArray(offset + hit2.size)
        for (i in hit1.indices) out[i] += hit1[i]
        for (i in hit2.indices) out[offset + i] += hit2[i] * 0.9
        return out
    }

    private fun shortWoodClick(freq: Double, durationSec: Double): DoubleArray {
        val len = (durationSec * SAMPLE_RATE).toInt()
        val out = DoubleArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val s = sin(2.0 * PI * freq * t) + 0.5 * sin(2.0 * PI * freq * 2.35 * t)
            out[i] = s * exp(-55.0 * t)
        }
        return out
    }

    private fun hiHat(durationSec: Double, decay: Double): DoubleArray {
        val len = (durationSec * SAMPLE_RATE).toInt()
        val out = DoubleArray(len)
        val rng = Random(707)
        val freqs = doubleArrayOf(312.0, 446.0, 622.0, 811.0, 1180.0, 1540.0)
        var prev = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            var metallic = 0.0
            for (f in freqs) {
                metallic += if (sin(2.0 * PI * f * t) >= 0) 1.0 else -1.0
            }
            val noise = rng.nextDouble() * 2.0 - 1.0
            val mixed = metallic / freqs.size * 0.55 + noise * 0.55
            val hp = mixed - 0.82 * prev
            prev = mixed
            out[i] = tanh(hp * 1.5) * exp(-decay * t)
        }
        return out
    }

    private fun crashCymbal(durationSec: Double): DoubleArray {
        val len = (durationSec * SAMPLE_RATE).toInt()
        val out = DoubleArray(len)
        val rng = Random(808)
        val freqs = doubleArrayOf(410.0, 587.0, 845.0, 1210.0, 1790.0, 2410.0)
        var prev = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            var metal = 0.0
            for (f in freqs) {
                metal += sin(2.0 * PI * f * t)
            }
            val noise = rng.nextDouble() * 2.0 - 1.0
            val raw = (metal / freqs.size) * 0.45 + noise * 0.65
            val hp = raw - 0.72 * prev
            prev = raw
            val env = exp(-2.7 * t) + 0.35 * exp(-18.0 * t)
            out[i] = tanh(hp * 1.35) * env * 0.7
        }
        return out
    }

    private fun rideCymbal(durationSec: Double): DoubleArray {
        val len = (durationSec * SAMPLE_RATE).toInt()
        val out = DoubleArray(len)
        val rng = Random(909)
        var prev = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val ping = (sin(2.0 * PI * 1480.0 * t) + 0.5 * sin(2.0 * PI * 2240.0 * t)) * exp(-5.5 * t)
            val noise = (rng.nextDouble() * 2.0 - 1.0)
            val hp = noise - 0.75 * prev
            prev = noise
            val shimmer = hp * 0.35 * exp(-2.8 * t)
            out[i] = tanh((ping * 0.65 + shimmer) * 1.1)
        }
        return out
    }

    private fun cowbell(durationSec: Double): DoubleArray {
        val len = (durationSec * SAMPLE_RATE).toInt()
        val out = DoubleArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val s1 = if (sin(2.0 * PI * 540.0 * t) >= 0) 0.7 else -0.7
            val s2 = if (sin(2.0 * PI * 800.0 * t) >= 0) 0.7 else -0.7
            val env = 0.6 * exp(-26.0 * t) + 0.4 * exp(-6.8 * t)
            out[i] = (s1 + s2) * 0.45 * env
        }
        return out
    }

    private fun shaker(durationSec: Double): DoubleArray {
        val len = (durationSec * SAMPLE_RATE).toInt()
        val out = DoubleArray(len)
        val rng = Random(1111)
        var prev = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val n = rng.nextDouble() * 2.0 - 1.0
            val hp = n - 0.85 * prev
            prev = n
            val env = sin(PI * (t / durationSec).coerceIn(0.0, 1.0)) * exp(-8.0 * t)
            out[i] = tanh(hp * 1.4) * env
        }
        return out
    }

    private fun normalizeToShortArray(raw: DoubleArray): ShortArray {
        var peak = 0.0001
        for (s in raw) {
            val abs = kotlin.math.abs(s)
            if (abs > peak) peak = abs
        }
        val gain = (0.90 / peak).coerceAtMost(1.25)
        val fadeSamples = minOf(128, raw.size / 10).coerceAtLeast(1)
        return ShortArray(raw.size) { i ->
            val fadeOut = if (i >= raw.size - fadeSamples) {
                (raw.size - i).toDouble() / fadeSamples
            } else 1.0
            val sample = (raw[i] * gain * fadeOut * Short.MAX_VALUE).toInt()
            sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
