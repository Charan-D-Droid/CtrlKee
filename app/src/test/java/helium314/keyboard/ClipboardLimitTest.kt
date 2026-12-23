package helium314.keyboard

import helium314.keyboard.latin.ClipboardHistoryEntry
import helium314.keyboard.latin.database.entriesOverLimit
import kotlin.test.Test
import kotlin.test.assertEquals

class ClipboardLimitTest {
    private fun entry(id: Long, pinned: Boolean = false) = ClipboardHistoryEntry(id, id, pinned, "t$id", null, null)

    @Test fun dropsOldestUnpinnedOnly() {
        val entries = (1L..105L).map { entry(it) } + entry(1000, pinned = true) + entry(0, pinned = true)
        val over = entriesOverLimit(entries, 100)
        assertEquals((1L..5L).toList(), over.map { it.id }.sorted()) // 5 oldest unpinned
        assertEquals(0, over.count { it.isPinned }) // pinned never counted or removed
    }

    @Test fun nothingWhenUnderLimit() {
        assertEquals(0, entriesOverLimit((1L..100L).map { entry(it) }, 100).size)
    }
}
