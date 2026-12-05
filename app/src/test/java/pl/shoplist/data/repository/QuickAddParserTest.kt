package pl.shoplist.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickAddParserTest {

    @Test
    fun `extracts quantity and unit from prefix`() {
        assertEquals(ParsedQuickAdd("wody", "2 butle"), QuickAddParser.parse("2 butle wody"))
        assertEquals(ParsedQuickAdd("jabłek", "1,5 kg"), QuickAddParser.parse("1,5 kg jabłek"))
        assertEquals(ParsedQuickAdd("mąki", "500g"), QuickAddParser.parse("500g mąki"))
        assertEquals(ParsedQuickAdd("mleko", "2x"), QuickAddParser.parse("2x mleko"))
        assertEquals(ParsedQuickAdd("bułki", "3"), QuickAddParser.parse("3 bułki"))
    }

    @Test
    fun `extracts suffix quantity with known unit and preserves percentage names`() {
        assertEquals(ParsedQuickAdd("mleko", "2 l"), QuickAddParser.parse("mleko 2 l"))
        assertEquals(ParsedQuickAdd("woda", "2 butle"), QuickAddParser.parse("woda 2 butle"))

        val percentMilk = QuickAddParser.parse("Mleko 2%")
        assertEquals("Mleko 2%", percentMilk.name)
        assertNull(percentMilk.quantity)
    }

    @Test
    fun `filterSuggestions excludes active items and matches parsed name`() {
        val frequent = listOf("Mleko", "Masło", "Chleb", "Woda", "Mąka")
        val existing = setOf("masło")

        assertEquals(
            listOf("Mleko", "Mąka"),
            QuickAddParser.filterSuggestions("2 m", frequent, existing)
        )
        assertEquals(
            listOf("Mleko", "Chleb", "Woda", "Mąka"),
            QuickAddParser.filterSuggestions("", frequent, existing)
        )
    }
}
