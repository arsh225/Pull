package dev.arsh.pull

import dev.arsh.pull.util.Format
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatTest {

    @Test
    fun `file name removes characters that break file systems`() {
        assertEquals(
            "Why this reel is worth watching",
            Format.fileName("Why: this / reel * is \"worth\" watching?")
        )
    }

    @Test
    fun `file name is never blank`() {
        assertTrue(Format.fileName("   ").startsWith("Pull "))
    }

    @Test
    fun `file name is capped`() {
        assertTrue(Format.fileName("a".repeat(300)).length <= 90)
    }

    @Test
    fun `duration formats minutes and hours`() {
        assertEquals("0:42", Format.duration(42))
        assertEquals("3:07", Format.duration(187))
        assertEquals("1:02:03", Format.duration(3723))
        assertEquals("—", Format.duration(0))
    }

    @Test
    fun `bytes use readable units`() {
        assertEquals("900 B", Format.bytes(900))
        assertEquals("1.5 KB", Format.bytes(1536))
        assertEquals("2.0 MB", Format.bytes(2L * 1024 * 1024))
    }

    @Test
    fun `login errors become a cookies hint`() {
        val message = Format.friendlyError(
            "ERROR: [Instagram] ABC: Requested content is not available, rate-limit reached or login required"
        )
        assertTrue(message.contains("cookies", ignoreCase = true))
    }

    @Test
    fun `ansi escapes are stripped from errors`() {
        val message = Format.friendlyError("\u001B[0;31mERROR:\u001B[0m Something odd happened")
        assertEquals("Something odd happened", message)
    }
}
