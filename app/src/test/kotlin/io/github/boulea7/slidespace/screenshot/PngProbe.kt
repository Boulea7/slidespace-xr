package io.github.boulea7.slidespace.screenshot

import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.Inflater
import kotlin.math.max

/**
 * Minimal deterministic PNG probe for Roborazzi frame assertions on the JVM
 * unit-test classpath (which lacks `javax.imageio`/`java.awt`). Supports the
 * 8-bit non-interlaced RGBA/RGB/grayscale output Roborazzi writes, decodes
 * IDAT via [Inflater] and reverses the five PNG scanline filters, then samples
 * luminance for variance / near-black checks.
 */
object PngProbe {

    data class Stats(
        val width: Int,
        val height: Int,
        val meanLuma: Double,
        val varianceLuma: Double,
        val nearBlackFraction: Double,
    )

    /** Decoded 8-bit PNG as packed ARGB ints (row-major, top-left origin). */
    data class ArgbImage(val width: Int, val height: Int, val argb: IntArray) {
        fun pixel(x: Int, y: Int): Int = argb[y * width + x]

        fun red(pixel: Int): Int = PngProbe.red(pixel)
        fun green(pixel: Int): Int = PngProbe.green(pixel)
        fun blue(pixel: Int): Int = PngProbe.blue(pixel)

        /** Luminance (Rec. 601) of one packed pixel. */
        fun luma(pixel: Int): Double = PngProbe.luma(pixel)

        /** Minimum of the R/G/B channels across every pixel (0 means a pure-black channel). */
        fun minChannel(): Int {
            var min = 255
            for (p in argb) {
                val m = minOf(PngProbe.red(p), PngProbe.green(p), PngProbe.blue(p))
                if (m < min) min = m
            }
            return min
        }
    }

    /** Red channel (0..255) of a packed ARGB pixel. */
    fun red(pixel: Int): Int = (pixel shr 16) and 0xFF

    /** Green channel (0..255) of a packed ARGB pixel. */
    fun green(pixel: Int): Int = (pixel shr 8) and 0xFF

    /** Blue channel (0..255) of a packed ARGB pixel. */
    fun blue(pixel: Int): Int = pixel and 0xFF

    /** Rec. 601 luminance of a packed ARGB pixel. */
    fun luma(pixel: Int): Double =
        0.299 * red(pixel) + 0.587 * green(pixel) + 0.114 * blue(pixel)

    fun stats(png: File, sampleStep: Int = 4, nearBlackLuma: Double = 24.0): Stats {
        val image = decodeArgb(png)
        val argb = image.argb
        val width = image.width
        val height = image.height

        var count = 0L
        var sum = 0.0
        var sumSq = 0.0
        var nearBlack = 0L
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val pixel = argb[y * width + x]
                val luma = image.luma(pixel)
                sum += luma
                sumSq += luma * luma
                if (luma < nearBlackLuma) nearBlack++
                count++
                x += sampleStep
            }
            y += sampleStep
        }
        val mean = if (count == 0L) 0.0 else sum / count
        val variance = if (count == 0L) 0.0 else max(0.0, sumSq / count - mean * mean)
        return Stats(
            width = width,
            height = height,
            meanLuma = mean,
            varianceLuma = variance,
            nearBlackFraction = if (count == 0L) 1.0 else nearBlack.toDouble() / count,
        )
    }

    /**
     * Decode an 8-bit non-interlaced RGBA/RGB/grayscale PNG (the output
     * Roborazzi writes) into packed ARGB. Supports the same filter set as
     * [stats]; used by the Canvas pixel-colour gates.
     */
    fun decodeArgb(png: File): ArgbImage {
        val bytes = png.readBytes()
        require(bytes.size > 8) { "PNG too small: ${png.absolutePath}" }
        // PNG signature.
        val signature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        for (i in signature.indices) {
            require(bytes[i] == signature[i]) { "not a PNG: ${png.absolutePath}" }
        }

        var pos = 8
        var width = 0
        var height = 0
        var bitDepth = 0
        var colorType = 0
        val idat = ByteArrayOutputStream()

        while (pos + 8 <= bytes.size) {
            val length = readInt(bytes, pos)
            pos += 4
            val type = String(bytes, pos, 4, Charsets.US_ASCII)
            pos += 4
            val data = bytes.copyOfRange(pos, pos + length)
            pos += length + 4 // data + CRC
            when (type) {
                "IHDR" -> {
                    width = readInt(data, 0)
                    height = readInt(data, 4)
                    bitDepth = data[8].toInt() and 0xFF
                    colorType = data[9].toInt() and 0xFF
                }
                "IDAT" -> idat.write(data)
                "IEND" -> break
            }
        }

        require(width > 0 && height > 0) { "PNG has no IHDR dimensions: ${png.absolutePath}" }
        require(bitDepth == 8) { "only 8-bit PNG supported, got bitDepth=$bitDepth" }
        val channels = when (colorType) {
            0 -> 1 // grayscale
            2 -> 3 // RGB
            6 -> 4 // RGBA
            else -> error("unsupported PNG colorType=$colorType")
        }

        val raw = inflate(idat.toByteArray())
        val stride = width * channels
        val argb = IntArray(width * height)
        var previous = ByteArray(stride)
        var offset = 0
        val scan = ByteArray(stride)

        for (y in 0 until height) {
            val filter = raw[offset].toInt() and 0xFF
            offset += 1
            System.arraycopy(raw, offset, scan, 0, stride)
            offset += stride
            unfilter(filter, scan, previous, stride, channels)
            for (x in 0 until width) {
                val i = x * channels
                val r = scan[i].toInt() and 0xFF
                val g = scan[i + 1].toInt() and 0xFF
                val b = scan[i + 2].toInt() and 0xFF
                val a = if (channels == 4) scan[i + 3].toInt() and 0xFF else 255
                argb[y * width + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
            previous = scan.copyOf()
        }
        return ArgbImage(width, height, argb)
    }

    private fun readInt(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 24) or
            ((data[offset + 1].toInt() and 0xFF) shl 16) or
            ((data[offset + 2].toInt() and 0xFF) shl 8) or
            (data[offset + 3].toInt() and 0xFF)

    private fun inflate(compressed: ByteArray): ByteArray {
        val inflater = Inflater()
        try {
            inflater.setInput(compressed)
            val out = ByteArrayOutputStream(compressed.size * 4)
            val buffer = ByteArray(64 * 1024)
            while (!inflater.finished()) {
                val read = inflater.inflate(buffer)
                if (read == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                }
                out.write(buffer, 0, read)
            }
            return out.toByteArray()
        } finally {
            inflater.end()
        }
    }

    private fun unfilter(filter: Int, line: ByteArray, previous: ByteArray, stride: Int, channels: Int) {
        when (filter) {
            0 -> Unit
            1 -> { // Sub
                for (i in channels until stride) {
                    line[i] = (line[i].toInt() + line[i - channels].toInt()).toByte()
                }
            }
            2 -> { // Up
                for (i in 0 until stride) {
                    line[i] = (line[i].toInt() + previous[i].toInt()).toByte()
                }
            }
            3 -> { // Average
                for (i in 0 until stride) {
                    val left = if (i >= channels) line[i - channels].toInt() and 0xFF else 0
                    val up = previous[i].toInt() and 0xFF
                    val avg = (left + up) / 2
                    line[i] = (line[i].toInt() + avg).toByte()
                }
            }
            4 -> { // Paeth
                for (i in 0 until stride) {
                    val left = if (i >= channels) line[i - channels].toInt() and 0xFF else 0
                    val up = previous[i].toInt() and 0xFF
                    val upLeft = if (i >= channels) previous[i - channels].toInt() and 0xFF else 0
                    val predictor = paeth(left, up, upLeft)
                    line[i] = (line[i].toInt() + predictor).toByte()
                }
            }
            else -> error("unsupported PNG filter=$filter")
        }
    }

    private fun paeth(a: Int, b: Int, c: Int): Int {
        val p = a + b - c
        val pa = kotlin.math.abs(p - a)
        val pb = kotlin.math.abs(p - b)
        val pc = kotlin.math.abs(p - c)
        return when {
            pa <= pb && pa <= pc -> a
            pb <= pc -> b
            else -> c
        }
    }
}
