package com.sabbirtop111.sabbircloud.core.media

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JpegLocationStripperTest {

    private val dir: File = Files.createTempDirectory("jpeg-strip-test").toFile()

    @Test
    fun `gps ifd is zeroed while the rest of the jpeg survives`() {
        val source = File(dir, "photo.jpg")
        val dest = File(dir, "stripped.jpg")
        val original = sampleJpeg()
        source.writeBytes(original)

        assertTrue(JpegLocationStripper.strip(source, dest))

        val out = dest.readBytes()
        assertEquals(0xFF, out[0].toInt() and 0xFF)
        assertEquals(0xD8, out[1].toInt() and 0xFF)
        assertEquals(original.size, out.size)

        // APP0/JFIF survives untouched (bytes 2..19 of the file).
        assertArrayEquals(original.copyOfRange(2, 20), out.copyOfRange(2, 20))

        // TIFF starts after SOI + APP0 segment (20 bytes) + APP1 header (4)
        // + "Exif\0\0" (6) = offset 30. IFD0 at TIFF+8, GPS entry value at +30.
        val gpsPointer = 30 + 8 + 2 + 12 + 8
        assertArrayEquals(ByteArray(4), out.copyOfRange(gpsPointer, gpsPointer + 4))

        // GPS IFD (18 bytes at TIFF+38) is fully zeroed.
        val gpsIfd = 30 + 38
        assertArrayEquals(ByteArray(18), out.copyOfRange(gpsIfd, gpsIfd + 18))

        // SOS header and entropy data are copied verbatim.
        val sosStart = original.size - 17
        assertArrayEquals(original.copyOfRange(sosStart, original.size), out.copyOfRange(sosStart, out.size))

        // Non-GPS EXIF data (camera make) is preserved.
        val text = out.decodeToString()
        assertTrue("XYZ" in text)
    }

    @Test
    fun `jpeg without exif reports no change`() {
        val source = File(dir, "plain.jpg")
        val dest = File(dir, "plain-out.jpg")
        val jpeg = ByteArrayOutputStream().apply {
            write(byteArrayOf(0xFF.toByte(), 0xD8.toByte()))
            write(segment(0xE0, "JFIF".toByteArray() + byteArrayOf(0, 1, 1, 0, 0, 1, 0, 1, 0, 0)))
            write(byteArrayOf(0xFF.toByte(), 0xDA.toByte(), 0, 8, 1, 1, 0, 0, 0x3F, 0))
            write(byteArrayOf(0x11, 0x22))
            write(byteArrayOf(0xFF.toByte(), 0xD9.toByte()))
        }.toByteArray()
        source.writeBytes(jpeg)

        assertFalse(JpegLocationStripper.strip(source, dest))
        assertFalse(dest.exists())
    }

    @Test
    fun `non jpeg content is rejected`() {
        val source = File(dir, "notes.txt")
        val dest = File(dir, "notes-out.jpg")
        source.writeText("just some text, definitely not a jpeg")

        assertFalse(JpegLocationStripper.strip(source, dest))
        assertFalse(dest.exists())
    }

    private fun sampleJpeg(): ByteArray {
        // Little-endian TIFF: IFD0 has Make + GPS pointer; GPS IFD has one entry.
        val tiff = ByteArrayOutputStream().apply {
            write(byteArrayOf('I'.code.toByte(), 'I'.code.toByte()))
            write(le16(42))
            write(le32(8))
            // IFD0 at offset 8.
            write(le16(2))
            write(le16(0x010F))
            write(le16(2))
            write(le32(4))
            write(byteArrayOf('X'.code.toByte(), 'Y'.code.toByte(), 'Z'.code.toByte(), 0))
            write(le16(0x8825))
            write(le16(4))
            write(le32(1))
            write(le32(38))
            write(le32(0))
            // GPS IFD at offset 38.
            write(le16(1))
            write(le16(0x0001))
            write(le16(2))
            write(le32(4))
            write(byteArrayOf('N'.code.toByte(), 0, 0, 0))
            write(le32(0))
        }.toByteArray()

        val exifPayload = "Exif".toByteArray() + byteArrayOf(0, 0) + tiff
        return ByteArrayOutputStream().apply {
            write(byteArrayOf(0xFF.toByte(), 0xD8.toByte()))
            write(segment(0xE0, "JFIF".toByteArray() + byteArrayOf(0, 1, 1, 0, 0, 1, 0, 1, 0, 0)))
            write(segment(0xE1, exifPayload))
            write(byteArrayOf(0xFF.toByte(), 0xDA.toByte(), 0, 8, 1, 1, 0, 0, 0x3F, 0))
            write(byteArrayOf(0x11, 0x22, 0xFF.toByte(), 0x00, 0x33))
            write(byteArrayOf(0xFF.toByte(), 0xD9.toByte()))
        }.toByteArray()
    }

    private fun segment(marker: Int, payload: ByteArray): ByteArray {
        val length = payload.size + 2
        return byteArrayOf(
            0xFF.toByte(),
            marker.toByte(),
            ((length shr 8) and 0xFF).toByte(),
            (length and 0xFF).toByte()
        ) + payload
    }

    private fun le16(value: Int): ByteArray =
        byteArrayOf((value and 0xFF).toByte(), ((value shr 8) and 0xFF).toByte())

    private fun le32(value: Int): ByteArray = byteArrayOf(
        (value and 0xFF).toByte(),
        ((value shr 8) and 0xFF).toByte(),
        ((value shr 16) and 0xFF).toByte(),
        ((value shr 24) and 0xFF).toByte()
    )
}
