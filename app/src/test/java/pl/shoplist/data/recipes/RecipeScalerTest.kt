package pl.shoplist.data.recipes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecipeScalerTest {

    @Test
    fun `keeps 1_5 puszki as 1,5 puszki`() {
        val ing = RecipeIngredient(
            qty = 1.0,
            unit = "puszki",
            name = "mleko kokosowe",
            note = null,
            optional = false,
            group = null
        )
        assertEquals("1,5 puszki", RecipeScaler.formatScaledQuantity(ing, 1.5))
    }

    @Test
    fun `rounds 2_3 cebuli reasonably to 2`() {
        val ing = RecipeIngredient(
            qty = 1.0,
            unit = null,
            name = "cebula",
            note = null,
            optional = false,
            group = null
        )
        assertEquals("2", RecipeScaler.formatScaledQuantity(ing, 2.3))
    }

    @Test
    fun `ingredients without numeric quantity do not scale`() {
        val withNote = RecipeIngredient(
            qty = null,
            unit = null,
            name = "sól i pieprz",
            note = "do smaku",
            optional = false,
            group = null
        )
        assertEquals("do smaku", RecipeScaler.formatScaledQuantity(withNote, 3.0))

        val withoutNote = RecipeIngredient(
            qty = null,
            unit = null,
            name = "kolendra",
            note = null,
            optional = true,
            group = "Do podania"
        )
        assertNull(RecipeScaler.formatScaledQuantity(withoutNote, 2.0))
    }

    @Test
    fun `scales ml and teaspoon cleanly`() {
        val ml = RecipeIngredient(400.0, "ml", "mleko kokosowe", null, false, null)
        assertEquals("600 ml", RecipeScaler.formatScaledQuantity(ml, 1.5))

        val tsp = RecipeIngredient(0.5, "łyżeczki", "płatki chili", null, true, "Do podania")
        assertEquals("0,5 łyżeczki", RecipeScaler.formatScaledQuantity(tsp, 1.0))
    }
}
