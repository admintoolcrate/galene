package cc.toolcrate.galene.sound

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/** Test helpers: averaged power spectrum (Hann-windowed FFT) and octave-band slope. */
object Spectrum {
    fun fft(re: DoubleArray, im: DoubleArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j xor bit
            if (i < j) { val t = re[i]; re[i] = re[j]; re[j] = t; val u = im[i]; im[i] = im[j]; im[j] = u }
        }
        var len = 2
        while (len <= n) {
            val ang = -2 * PI / len
            for (i in 0 until n step len) for (k in 0 until len / 2) {
                val wr = cos(ang * k); val wi = sin(ang * k)
                val a = i + k; val b = a + len / 2
                val xr = re[b] * wr - im[b] * wi; val xi = re[b] * wi + im[b] * wr
                re[b] = re[a] - xr; im[b] = im[a] - xi; re[a] += xr; im[a] += xi
            }
            len = len shl 1
        }
    }

    /** Mean power per FFT bin over [blocks] blocks of [n] samples. */
    fun power(next: () -> Float, n: Int = 4096, blocks: Int = 120): DoubleArray {
        val p = DoubleArray(n / 2)
        repeat(n) { next() } // let the filters settle
        repeat(blocks) {
            val re = DoubleArray(n) { i -> next() * (0.5 - 0.5 * cos(2 * PI * i / n)) }
            val im = DoubleArray(n)
            fft(re, im)
            for (k in p.indices) p[k] += re[k] * re[k] + im[k] * im[k]
        }
        return p
    }

    /** Average power density (dB) in the octave band around [centre] Hz. */
    fun bandDb(p: DoubleArray, sampleRate: Int, centre: Double): Double {
        val binHz = sampleRate.toDouble() / (p.size * 2)
        val lo = (centre / sqrt(2.0) / binHz).toInt()
        val hi = (centre * sqrt(2.0) / binHz).toInt()
        var sum = 0.0
        for (k in lo until hi) sum += p[k]
        return 10 * log10(sum / (hi - lo))
    }

    /** Least-squares slope in dB per octave across octave bands centred on [centres]. */
    fun slope(p: DoubleArray, sampleRate: Int, centres: List<Double>): Double {
        val xs = centres.indices.map { it.toDouble() }
        val ys = centres.map { bandDb(p, sampleRate, it) }
        val mx = xs.average(); val my = ys.average()
        return xs.zip(ys).sumOf { (x, y) -> (x - mx) * (y - my) } / xs.sumOf { (it - mx) * (it - mx) }
    }
}
