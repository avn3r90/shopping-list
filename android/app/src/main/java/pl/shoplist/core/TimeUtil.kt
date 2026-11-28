package pl.shoplist.core

import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

object TimeUtil {
    fun nowUtcIso(): String =
        Instant.now().truncatedTo(ChronoUnit.MILLIS).toString()

    fun newUuid(): String = UUID.randomUUID().toString().lowercase()
}
