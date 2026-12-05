package dev.arsh.pull

import dev.arsh.pull.data.HistoryItem
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryJsonTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `history round trips through json`() {
        val items = listOf(
            HistoryItem(
                id = "one",
                title = "A reel",
                uploader = "someone",
                source = "Instagram",
                format = "MP4",
                quality = "720p",
                fileName = "A reel.mp4",
                uri = "content://media/external/downloads/1",
                sizeBytes = 1_048_576,
                durationSeconds = 31,
                thumbUrl = "https://example.com/thumb.jpg",
                thumbPath = "/data/thumbs/one.jpg",
                createdAt = 1_700_000_000_000
            ),
            HistoryItem(
                id = "two",
                title = "A song",
                format = "MP3",
                fileName = "A song.mp3",
                uri = "content://media/external/downloads/2",
                createdAt = 1_700_000_100_000
            )
        )

        val decoded = json.decodeFromString<List<HistoryItem>>(json.encodeToString(items))

        assertEquals(items, decoded)
    }

    @Test
    fun `unknown fields are ignored so old installs survive upgrades`() {
        val text = """[{"id":"x","title":"t","fileName":"t.mp4","uri":"u","createdAt":1,"future":"ok"}]"""
        val decoded = json.decodeFromString<List<HistoryItem>>(text)
        assertEquals(1, decoded.size)
        assertEquals("t.mp4", decoded.first().fileName)
    }
}
