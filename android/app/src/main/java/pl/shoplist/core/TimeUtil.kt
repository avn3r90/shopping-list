package pl.shoplist.core

import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

object TimeUtil {
    fun nowUtcIso(): String =
        Instant.now().truncatedTo(ChronoUnit.MILLIS).toString()

    fun toUtcIso(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).truncatedTo(ChronoUnit.MILLIS).toString()

    fun parseUtcIsoMillis(iso: String): Long? =
        runCatching { Instant.parse(iso).toEpochMilli() }.getOrNull()

    fun newUuid(): String = UUID.randomUUID().toString().lowercase()
}
