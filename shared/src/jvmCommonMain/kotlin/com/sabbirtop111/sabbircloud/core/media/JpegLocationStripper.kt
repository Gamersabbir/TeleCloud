package com.sabbirtop111.sabbircloud.core.media

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream

/**
 * Removes GPS location metadata from a JPEG photo.
 *
 * The EXIF segment is kept (so orientation and camera info survive) but the
 * GPS IFD is zeroed out and its pointer in IFD0 is cleared. XMP and APP13
 * segments, which can duplicate location data, are dropped entirely.
 *
 * Returns true when [dest] was written with metadata removed; false when the
 * source is not a JPEG or carries no location data worth removing (in which
 * case callers should upload the original file).
 */
object JpegLocationStripper {

    fun strip(source: File, dest: File): Boolean =
        runCatching { stripInternal(source, dest) }.getOrDefault(false)

    private fun stripInternal(source: File, dest: File): Boolean {
        var changed = false
        var failed = false
        BufferedInputStream(FileInputStream(source)).use { input ->
            BufferedOutputStream(FileOutputStream(dest)).use { output ->
                val soiFirst = input.read()
                val soiSecond = input.read()
                if (soiFirst != 0xFF || soiSecond != 0xD8) {
                    dest.delete()
                    return false
                }
                output.write(0xFF)
                output.write(0xD8)

                loop@ while (true) {
                    var marker = input.read()
                    if (marker == -1) break
                    if (marker != 0xFF) {
                        copyRest(input, output)
                        break
                    }
                    marker = input.read()
                    while (marker == 0xFF) marker = input.read()
                    if (marker == -1) break

                    when {
                        marker == 0xD9 -> {
                            output.write(0xFF)
                            output.write(marker)
                            copyRest(input, output)
                            break@loop
                        }

                        marker == 0x01 || marker in 0xD0..0xD8 -> {
                            output.write(0xFF)
                            output.write(marker)
                        }

                        marker == 0xDA -> {
                            val payload = readSegment(input)
                            if (payload == null) {
                                failed = true
                                break@loop
                            }
                            writeSegment(output, marker, payload)
                            copyRest(input, output)
                            break@loop
                        }

                        else -> {
                            val payload = readSegment(input)
                            if (payload == null) {
                                failed = true
                                break@loop
                            }
                            when {
                                marker == 0xE1 && isExif(payload) -> {
                                    val scrubbed = scrubGps(payload)
                                    if (scrubbed != null) {
                                        if (!scrubbed.contentEquals(payload)) changed = true
                                        writeSegment(output, marker, scrubbed)
                                    } else {
                                        changed = true
                                    }
                                }

                                marker == 0xE1 && isXmp(payload) -> changed = true
                                marker == 0xED -> changed = true
                                else -> writeSegment(output, marker, payload)
                            }
                        }
                    }
                }
                output.flush()
            }
        }
        if (failed || !changed) {
            dest.delete()
            return false
        }
        return true
    }

    private fun readSegment(input: InputStream): ByteArray? {
        val hi = input.read()
        val lo = input.read()
        if (hi < 0 || lo < 0) return null
        val length = (hi shl 8) or lo
        if (length < 2) return null
        val payload = ByteArray(length - 2)
        var offset = 0
        while (offset < payload.size) {
            val read = input.read(payload, offset, payload.size - offset)
            if (read < 0) return null
            offset += read
        }
        return payload
    }

    private fun writeSegment(output: OutputStream, marker: Int, payload: ByteArray) {
        val length = payload.size + 2
        output.write(0xFF)
        output.write(marker)
        output.write((length shr 8) and 0xFF)
        output.write(length and 0xFF)
        output.write(payload)
    }

    private fun copyRest(input: InputStream, output: OutputStream) {
        val buffer = ByteArray(8192)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) return
            output.write(buffer, 0, read)
        }
    }

    private fun isExif(payload: ByteArray): Boolean =
        payload.size >= 6 &&
            payload[0] == 'E'.code.toByte() &&
            payload[1] == 'x'.code.toByte() &&
            payload[2] == 'i'.code.toByte() &&
            payload[3] == 'f'.code.toByte() &&
            payload[4] == 0.toByte() &&
            payload[5] == 0.toByte()

    private fun isXmp(payload: ByteArray): Boolean {
        val header = "http://ns.adobe.com/xap/1.0/".toByteArray()
        if (payload.size < header.size + 1) return false
        for (i in header.indices) {
            if (payload[i] != header[i]) return false
        }
        return payload[header.size] == 0.toByte()
    }

    /**
     * Zeroes the GPS IFD referenced from IFD0 (and IFD1) inside an EXIF APP1
     * payload. Returns the scrubbed payload, or null when the TIFF structure
     * cannot be understood (callers then drop the whole segment).
     */
    private fun scrubGps(payload: ByteArray): ByteArray? = runCatching {
        val out = payload.copyOf()
        val tiff = 6
        require(out.size >= tiff + 8)

        val littleEndian = when {
            out[tiff] == 'I'.code.toByte() && out[tiff + 1] == 'I'.code.toByte() -> true
            out[tiff] == 'M'.code.toByte() && out[tiff + 1] == 'M'.code.toByte() -> false
            else -> return null
        }

        fun u16(offset: Int): Int {
            require(offset + 1 in out.indices)
            val a = out[offset].toInt() and 0xFF
            val b = out[offset + 1].toInt() and 0xFF
            return if (littleEndian) a or (b shl 8) else (a shl 8) or b
        }

        fun u32(offset: Int): Long {
            require(offset + 3 in out.indices)
            val bytes = (0..3).map { out[offset + it].toInt() and 0xFF }
            return if (littleEndian) {
                bytes[0].toLong() or
                    (bytes[1].toLong() shl 8) or
                    (bytes[2].toLong() shl 16) or
                    (bytes[3].toLong() shl 24)
            } else {
                (bytes[0].toLong() shl 24) or
                    (bytes[1].toLong() shl 16) or
                    (bytes[2].toLong() shl 8) or
                    bytes[3].toLong()
            }
        }

        require(u16(tiff + 2) == 42)
        var ifdOffset = u32(tiff + 4)
        var hops = 0
        while (ifdOffset != 0L && hops < 4) {
            hops++
            val ifd = tiff + ifdOffset.toInt()
            require(ifd in tiff until out.size)
            val count = u16(ifd)
            val entriesStart = ifd + 2
            require(entriesStart + count * 12 + 4 <= out.size)
            for (i in 0 until count) {
                val entry = entriesStart + i * 12
                if (u16(entry) == 0x8825) {
                    val gpsOffset = u32(entry + 8)
                    for (k in 0..3) out[entry + 8 + k] = 0
                    if (gpsOffset != 0L) {
                        val gps = tiff + gpsOffset.toInt()
                        if (gps in tiff until out.size && gps + 2 <= out.size) {
                            val gpsCount = u16(gps)
                            val gpsEnd = minOf(out.size, gps + 2 + gpsCount * 12 + 4)
                            for (k in gps until gpsEnd) out[k] = 0
                        }
                    }
                }
            }
            ifdOffset = u32(entriesStart + count * 12)
        }
        out
    }.getOrNull()
}
