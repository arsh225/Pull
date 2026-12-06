package dev.arsh.pull

import dev.arsh.pull.data.Spotify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpotifyTest {

    private val embed = """
        <html><body><script id="__NEXT_DATA__" type="application/json">{
          "props": {"pageProps": {"state": {"data": {"entity": {
            "name": "Never Gonna Give You Up",
            "duration": 213573,
            "artists": [{"name": "Rick Astley", "uri": "spotify:artist:1"}],
            "visualIdentity": {"image": [{"url": "https://i.scdn.co/image/abc"}]}
          }}}}}
        }</script></body></html>
    """.trimIndent()

    @Test
    fun `embed metadata is parsed`() {
        val info = Spotify.parse(embed)
        assertEquals("Never Gonna Give You Up", info?.title)
        assertEquals("Rick Astley", info?.uploader)
        assertEquals(213, info?.durationSeconds)
        assertEquals("https://i.scdn.co/image/abc", info?.thumbnailUrl)
        assertEquals("Spotify", info?.source)
    }

    @Test
    fun `search query joins artist and title`() {
        val info = Spotify.parse(embed)!!
        assertEquals("Rick Astley - Never Gonna Give You Up", Spotify.query(info))
    }

    @Test
    fun `missing metadata returns null instead of crashing`() {
        assertNull(Spotify.parse("<html>no data</html>"))
        assertNull(Spotify.parse("""<script id="__NEXT_DATA__" type="application/json">{</script>"""))
    }
}
