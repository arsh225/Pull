package dev.arsh.pull

import dev.arsh.pull.data.InstagramPhoto
import org.junit.Assert.assertEquals
import org.junit.Test

class InstagramPhotoTest {

    @Test
    fun `shortcode converts to the media id instagram expects`() {
        assertEquals("1455920561485265648", InstagramPhoto.mediaId("BQ0eAlwhDrw"))
        assertEquals("482584233761418119", InstagramPhoto.mediaId("aye83DjauH"))
    }

    @Test
    fun `cookies parse netscape lines and httpOnly session rows`() {
        val header = InstagramPhoto.cookieHeader(
            """
            # Netscape HTTP Cookie File
            #HttpOnly_.instagram.com	TRUE	/	TRUE	0	sessionid	abc123
            .instagram.com	TRUE	/	TRUE	0	csrftoken	tok456
            .youtube.com	TRUE	/	TRUE	0	SID	ignore
            """.trimIndent()
        )
        assertEquals("sessionid=abc123; csrftoken=tok456", header)
    }
}
