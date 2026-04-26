package com.example.threadkeystores

import com.example.threadkeystores.util.hexToByteArray
import com.example.threadkeystores.util.toHex
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HexUtilsTest {

    @Test
    fun `toHex converts bytes to uppercase hex string`() {
        val bytes = byteArrayOf(0x01, 0x0A, 0xFF.toByte(), 0x00)
        assertEquals("010AFF00", bytes.toHex())
    }

    @Test
    fun `hexToByteArray converts hex string to bytes`() {
        val hex = "010AFF00"
        val expected = byteArrayOf(0x01, 0x0A, 0xFF.toByte(), 0x00)
        assertArrayEquals(expected, hex.hexToByteArray())
    }

    @Test
    fun `round trip bytes to hex to bytes`() {
        val original = byteArrayOf(
            0xDE.toByte(), 0xAD.toByte(), 0xBE.toByte(), 0xEF.toByte(),
            0x01, 0x23, 0x45, 0x67
        )
        assertArrayEquals(original, original.toHex().hexToByteArray())
    }

    @Test
    fun `empty byte array produces empty string`() {
        assertEquals("", byteArrayOf().toHex())
    }

    @Test
    fun `empty string produces empty byte array`() {
        assertArrayEquals(byteArrayOf(), "".hexToByteArray())
    }

    @Test
    fun `hexToByteArray is case insensitive`() {
        val lower = "abcdef".hexToByteArray()
        val upper = "ABCDEF".hexToByteArray()
        val mixed = "aBcDeF".hexToByteArray()
        assertArrayEquals(lower, upper)
        assertArrayEquals(lower, mixed)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `hexToByteArray throws on odd length`() {
        "ABC".hexToByteArray()
    }

    @Test
    fun `hexToByteArray strips spaces and colons`() {
        val withSpaces = "01 0A FF 00".hexToByteArray()
        val withColons = "01:0A:FF:00".hexToByteArray()
        val clean = "010AFF00".hexToByteArray()
        assertArrayEquals(clean, withSpaces)
        assertArrayEquals(clean, withColons)
    }

    @Test
    fun `toHex produces correct length`() {
        val bytes = ByteArray(16) { it.toByte() }
        assertEquals(32, bytes.toHex().length)
    }

    @Test
    fun `16 byte border agent ID round trips`() {
        val borderAgentId = "0102030405060708090A0B0C0D0E0F10"
        val bytes = borderAgentId.hexToByteArray()
        assertEquals(16, bytes.size)
        assertEquals(borderAgentId, bytes.toHex())
    }

    @Test
    fun `single byte values round trip correctly`() {
        for (i in 0..255) {
            val byte = byteArrayOf(i.toByte())
            val hex = byte.toHex()
            assertEquals(2, hex.length)
            assertArrayEquals(byte, hex.hexToByteArray())
        }
    }
}
