package com.stego.viewer

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.InputStream

object StegoExtractor {

    private const val MAGIC = "STEG"
    private const val HEADER_BYTES = 8

    fun extract(imageStream: InputStream): ByteArray {
        val bmp = BitmapFactory.decodeStream(imageStream)
            ?: throw IllegalArgumentException("Cannot decode image")

        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        val raw = ByteArray(w * h * 3)
        var i = 0
        for (p in pixels) {
            raw[i++] = ((p shr 16) and 0xFF).toByte()
            raw[i++] = ((p shr 8) and 0xFF).toByte()
            raw[i++] = (p and 0xFF).toByte()
        }

        fun readByte(bitOffset: Int): Int {
            var v = 0
            for (j in 0 until 8) v = (v shl 1) or (raw[bitOffset + j].toInt() and 1)
            return v
        }

        val magic = ByteArray(4) { readByte(it * 8).toByte() }
        if (String(magic) != MAGIC) throw IllegalArgumentException("No stego data in image")

        val lenBytes = ByteArray(4) { readByte((4 + it) * 8).toByte() }
        val length = (lenBytes[0].toInt() and 0xFF) or
                ((lenBytes[1].toInt() and 0xFF) shl 8) or
                ((lenBytes[2].toInt() and 0xFF) shl 16) or
                ((lenBytes[3].toInt() and 0xFF) shl 24)

        if (length <= 0 || (HEADER_BYTES + length) * 8 > raw.size)
            throw IllegalArgumentException("Invalid payload length: $length")

        return ByteArray(length) { readByte((HEADER_BYTES + it) * 8).toByte() }
    }
}
