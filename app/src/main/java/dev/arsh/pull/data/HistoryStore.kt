package dev.arsh.pull.data

import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class HistoryStore(context: Context) {

    private val file = File(context.filesDir, "library.json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val mutex = Mutex()
    private val _items = MutableStateFlow<List<HistoryItem>>(emptyList())
    private val _loaded = MutableStateFlow(false)

    val items: StateFlow<List<HistoryItem>> = _items.asStateFlow()
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    suspend fun load() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (_loaded.value) return@withLock
            val text = runCatching { file.readText() }.getOrNull()
            if (!text.isNullOrBlank()) {
                runCatching { json.decodeFromString<List<HistoryItem>>(text) }
                    .onSuccess { list -> _items.value = list.sortedByDescending { it.createdAt } }
            }
            _loaded.value = true
        }
    }

    suspend fun add(item: HistoryItem) = mutate { current ->
        (listOf(item) + current.filterNot { it.id == item.id })
            .sortedByDescending { it.createdAt }
            .take(500)
    }

    suspend fun remove(id: String) = mutate { current -> current.filterNot { it.id == id } }

    suspend fun clear() = mutate { emptyList() }

    private suspend fun mutate(block: (List<HistoryItem>) -> List<HistoryItem>) {
        load()
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val next = block(_items.value)
                _items.value = next
                runCatching {
                    val tmp = File(file.parentFile, "${file.name}.tmp")
                    tmp.writeText(json.encodeToString(next))
                    if (!tmp.renameTo(file)) {
                        file.writeText(json.encodeToString(next))
                        tmp.delete()
                    }
                }
            }
        }
    }
}
