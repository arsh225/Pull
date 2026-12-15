package dev.arsh.pull

import dev.arsh.pull.util.Urls
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlsTest {

    @Test
    fun `short youtube link becomes canonical watch url`() {
        assertEquals(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            Urls.normalize("https://youtu.be/dQw4w9WgXcQ?si=abc")
        )
    }

    @Test
    fun `youtube shorts becomes canonical watch url`() {
        assertEquals(
            "https://www.youtube.com/watch?v=abc123",
            Urls.normalize("https://www.youtube.com/shorts/abc123")
        )
    }

    @Test
    fun `watch url drops extra parameters`() {
        assertEquals(
            "https://www.youtube.com/watch?v=abc123",
            Urls.normalize("https://m.youtube.com/watch?v=abc123&t=42s")
        )
    }

    @Test
    fun `instagram reel is kept as a reel`() {
        assertEquals(
            "https://www.instagram.com/reel/XYZ_1/",
            Urls.normalize("https://www.instagram.com/reel/XYZ_1/?igsh=abc")
        )
    }

    @Test
    fun `instagram post is supported`() {
        assertEquals(
            "https://www.instagram.com/p/ABC/",
            Urls.normalize("instagram.com/p/ABC/")
        )
    }

    @Test
    fun `only slash p posts offer the photo format`() {
        assertTrue(Urls.isInstagramPost("https://www.instagram.com/p/ABC/"))
        assertFalse(Urls.isInstagramPost("https://www.instagram.com/reel/XYZ_1/"))
        assertFalse(Urls.isInstagramPost("https://www.instagram.com/tv/XYZ_1/"))
        assertEquals("ABC", Urls.instagramShortcode("https://www.instagram.com/p/ABC/"))
    }

    @Test
    fun `unsupported hosts are rejected`() {
        assertNull(Urls.normalize("https://vimeo.com/12345"))
        assertNull(Urls.normalize("https://www.youtube.com/feed/subscriptions"))
        assertNull(Urls.normalize("https://www.instagram.com/explore/"))
    }

    @Test
    fun `spotify track keeps only the canonical link`() {
        assertEquals(
            "https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT",
            Urls.normalize("https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT?si=abc123")
        )
    }

    @Test
    fun `spotify intl link resolves to the track`() {
        assertEquals(
            "https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT",
            Urls.normalize("https://open.spotify.com/intl-de/track/4cOdK2wGLETKBW3PvgPWqT")
        )
    }

    @Test
    fun `spotify albums and playlists are rejected`() {
        assertNull(Urls.normalize("https://open.spotify.com/album/1ATL5GLyefJaxhQzSPVrLX"))
        assertNull(Urls.normalize("https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M"))
    }

    @Test
    fun `link is extracted from shared text`() {
        assertEquals(
            "https://youtu.be/dQw4w9WgXcQ",
            Urls.extract("Check this out https://youtu.be/dQw4w9WgXcQ, so good")
        )
    }
}
