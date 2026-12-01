package pl.shoplist.notifications

import pl.shoplist.data.sync.RemoteItemChange

enum class ChangeAction {
    ADDED,
    DELETED,
    CHECKED,
    UNCHECKED,
    UPDATED
}

data class NotificationEntry(
    val authorUserId: String,
    val authorName: String,
    val itemId: String,
    val itemName: String,
    val action: ChangeAction,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class NotificationPlan(
    val title: String,
    val summaryText: String,
    val lines: List<String>,
    val silentUpdate: Boolean
)

object NotificationFormatter {

    private val maleNamesEndingWithA = setOf(
        "kuba", "barnaba", "bonawentura", "jarema", "kosma", "dyzma", "zawisza"
    )

    fun classify(
        change: RemoteItemChange,
        myDeviceId: String,
        membersById: Map<String, String>,
        nowMillis: Long = System.currentTimeMillis()
    ): NotificationEntry? {
        val curr = change.current
        if (curr.updatedByDeviceId == myDeviceId) return null

        val prev = change.previous
        val action = when {
            curr.deleted -> {
                if (prev == null || !prev.deleted) ChangeAction.DELETED else return null
            }
            prev == null || prev.deleted -> ChangeAction.ADDED
            !prev.checked && curr.checked -> ChangeAction.CHECKED
            prev.checked && !curr.checked -> ChangeAction.UNCHECKED
            prev.name != curr.name || prev.quantity != curr.quantity -> ChangeAction.UPDATED
            else -> return null
        }

        val authorName = membersById[curr.updatedByUserId]?.takeIf { it.isNotBlank() } ?: "Domownik"
        val itemName = curr.name.takeIf { it.isNotBlank() } ?: "produkt"

        return NotificationEntry(
            authorUserId = curr.updatedByUserId,
            authorName = authorName,
            itemId = curr.id,
            itemName = itemName,
            action = action,
            timestampMillis = nowMillis
        )
    }

    fun formatPlan(entries: List<NotificationEntry>, silentUpdate: Boolean): NotificationPlan? {
        if (entries.isEmpty()) return null

        val grouped = entries.groupBy { it.authorUserId to it.action }
        val lines = grouped.values.map { groupEntries ->
            val first = groupEntries.first()
            val verb = verbFor(first.authorName, first.action)
            val distinctNames = groupEntries.map { it.itemName }.distinct()
            val itemsText = when {
                distinctNames.size <= 3 -> distinctNames.joinToString(", ")
                else -> {
                    val remaining = distinctNames.size - 2
                    "${distinctNames[0]}, ${distinctNames[1]} i $remaining innych"
                }
            }
            "${first.authorName} $verb: $itemsText"
        }

        val title = if (lines.size == 1) "Zmiana na liście zakupów" else "Zmiany na liście zakupów"
        val summaryText = if (lines.size == 1) lines.first() else "${entries.size} zmian na liście"

        return NotificationPlan(
            title = title,
            summaryText = summaryText,
            lines = lines,
            silentUpdate = silentUpdate
        )
    }

    private fun verbFor(authorName: String, action: ChangeAction): String {
        val female = isFemalePolishName(authorName)
        return when (action) {
            ChangeAction.ADDED -> if (female) "dodała" else "dodał"
            ChangeAction.DELETED -> if (female) "usunęła" else "usunął"
            ChangeAction.CHECKED -> if (female) "kupiła" else "kupił"
            ChangeAction.UNCHECKED -> if (female) "odznaczyła" else "odznaczył"
            ChangeAction.UPDATED -> if (female) "zmieniła" else "zmienił"
        }
    }

    fun isFemalePolishName(name: String): Boolean {
        val clean = name.trim().lowercase()
        if (clean.isEmpty()) return false
        if (clean in maleNamesEndingWithA) return false
        return clean.endsWith('a')
    }
}

class NotificationAggregator(
    private val windowMillis: Long = 10_000L
) {
    private val buffer = mutableListOf<NotificationEntry>()
    private var lastBatchAtMillis: Long = 0L

    @Synchronized
    fun addAndBuildPlan(
        newEntries: List<NotificationEntry>,
        nowMillis: Long = System.currentTimeMillis()
    ): NotificationPlan? {
        if (newEntries.isEmpty()) return null

        val withinWindow = lastBatchAtMillis > 0L && (nowMillis - lastBatchAtMillis) <= windowMillis
        if (!withinWindow) {
            buffer.clear()
        }

        for (entry in newEntries) {
            buffer.removeAll { it.itemId == entry.itemId }
            buffer.add(entry)
        }
        lastBatchAtMillis = nowMillis

        return NotificationFormatter.formatPlan(
            entries = buffer.toList(),
            silentUpdate = withinWindow
        )
    }

    @Synchronized
    fun reset() {
        buffer.clear()
        lastBatchAtMillis = 0L
    }
}
