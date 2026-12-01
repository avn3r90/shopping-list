package pl.shoplist.data.recipes

import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round

object RecipeScaler {

    private val countableUnits = setOf(
        "szt", "szt.", "sztuka", "sztuki", "sztuk",
        "ząbek", "ząbki", "ząbków",
        "plaster", "plastry", "plastrów", "plasterek", "plasterki", "plasterków",
        "kawałek", "kawałki", "kawałków",
        "listek", "listki", "listków", "liść", "liście", "liści",
        "główka", "główki", "główek",
        "gałązka", "gałązki", "gałązek",
        "laska", "laski", "lasek",
        "kromka", "kromki", "kromek",
        "jajko", "jajka", "jajek"
    )

    private val weightOrVolumeSmallUnits = setOf("g", "ml", "mg")

    fun formatScaledQuantity(ingredient: RecipeIngredient, scale: Double): String? {
        val baseQty = ingredient.qty
        if (baseQty == null) {
            return ingredient.note?.trim()?.takeIf { it.isNotEmpty() }
        }
        val safeScale = if (scale > 0.0) scale else 1.0
        val raw = baseQty * safeScale
        val unitClean = ingredient.unit?.trim()?.takeIf { it.isNotEmpty() }
        val rounded = roundReasonably(raw, unitClean)
        val numText = formatPolishNumber(rounded)

        return if (unitClean != null) {
            "$numText $unitClean"
        } else {
            numText
        }
    }

    fun roundReasonably(raw: Double, unit: String?): Double {
        if (raw <= 0.0) return 0.0
        val unitLower = unit?.lowercase(Locale("pl"))

        if (unitLower == null || unitLower in countableUnits) {
            if (raw < 0.75) {
                val halves = round(raw * 2.0) / 2.0
                return if (halves <= 0.0) 0.5 else halves
            }
            val frac = raw - floor(raw)
            if (raw <= 1.65 && abs(frac - 0.5) <= 0.12) {
                return floor(raw) + 0.5
            }
            return round(raw).coerceAtLeast(1.0)
        }

        if (unitLower in weightOrVolumeSmallUnits) {
            return when {
                raw >= 100.0 -> (round(raw / 5.0) * 5.0)
                raw >= 10.0 -> round(raw)
                else -> (round(raw * 2.0) / 2.0).coerceAtLeast(0.5)
            }
        }

        // Measure/container units (puszka, słoik, szklanka, łyżka, kg, l, op., kostka):
        // keep clean halves/quarters such as 1.5 puszki or 0.5 łyżeczki, round ugly decimals
        val quarters = round(raw * 4.0) / 4.0
        if (abs(raw - quarters) <= 0.08 && (abs(quarters * 2 - round(quarters * 2)) < 0.01 || quarters < 2.0)) {
            return quarters.coerceAtLeast(0.25)
        }
        val halves = round(raw * 2.0) / 2.0
        return halves.coerceAtLeast(0.5)
    }

    fun formatPolishNumber(value: Double): String {
        val rounded = round(value * 100.0) / 100.0
        val asLong = rounded.toLong()
        return if (abs(rounded - asLong.toDouble()) < 1e-6) {
            asLong.toString()
        } else {
            val formatted = String.format(Locale.US, "%.2f", rounded)
                .trimEnd('0')
                .trimEnd('.')
            formatted.replace('.', ',')
        }
    }

    fun formatIngredientPreviewLine(ingredient: RecipeIngredient, scale: Double): String {
        val qtyText = formatScaledQuantity(ingredient, scale)
        val noteSuffix = if (ingredient.qty != null && !ingredient.note.isNullOrBlank()) {
            " (${ingredient.note})"
        } else {
            ""
        }
        return if (!qtyText.isNullOrBlank()) {
            "$qtyText — ${ingredient.name}$noteSuffix"
        } else {
            "${ingredient.name}$noteSuffix"
        }
    }
}
