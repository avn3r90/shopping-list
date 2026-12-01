package pl.shoplist.data.recipes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeHtmlParserTest {

    @Test
    fun `url validator extracts shared url and rejects unsupported hosts`() {
        val valid = RecipeUrlValidator.validate("Sprawdź ten przepis: https://aniagotuje.pl/przepis/zupa-pomidorowa")
        assertNotNull(valid)
        assertEquals("https://aniagotuje.pl/przepis/zupa-pomidorowa", valid!!.first)
        assertEquals(RecipeSite.ANIA_GOTUJE, valid.second)

        val validJad = RecipeUrlValidator.validate("https://www.jadlonomia.com/przepisy/curry-z-dyni-i-nerkowcow/")
        assertNotNull(validJad)
        assertEquals(RecipeSite.JADLONOMIA, validJad!!.second)

        assertNull(RecipeUrlValidator.validate("https://example.com/przepis/test"))
    }

    @Test
    fun `parses aniagotuje search links and thumbnails`() {
        val html = """
            <html><body>
              <article class="res-col">
                <a href="/przepis/zupa-pomidorowa"><h2>Zupa pomidorowa</h2></a>
                <a href="/przepis/zupa-pomidorowa">
                  <img src="https://cdn.aniagotuje.com/full.jpg" srcset="https://cdn.aniagotuje.com/360.jpg 360w, https://cdn.aniagotuje.com/720.jpg 720w" />
                </a>
              </article>
              <article class="res-col">
                <a href="/przepis/krem-z-pomidorow"><h2>Krem z pomidorów</h2></a>
              </article>
            </body></html>
        """.trimIndent()
        val res = RecipeHtmlParser.parseAniaGotujeSearch(html)
        assertEquals(2, res.size)
        assertEquals("Zupa pomidorowa", res[0].title)
        assertEquals("https://aniagotuje.pl/przepis/zupa-pomidorowa", res[0].url)
        assertEquals("https://cdn.aniagotuje.com/360.jpg", res[0].imageUrl)
        assertNull(res[1].imageUrl)
    }

    @Test
    fun `parses jadlonomia wp json search with featured image`() {
        val json = """
            [
              {
                "id":1,
                "link":"https://jadlonomia.com/przepisy/curry-z-dyni/",
                "title":{"rendered":"Curry z dyni &amp; nerkowców"},
                "_embedded":{
                  "wp:featuredmedia":[
                    {"source_url":"https://jadlonomia.com/full.jpg","media_details":{"sizes":{"medium":{"source_url":"https://jadlonomia.com/med.jpg"}}}}
                  ]
                }
              },
              {"id":2,"link":"https://jadlonomia.com/o-mnie/","title":{"rendered":"O mnie"}}
            ]
        """.trimIndent()
        val res = RecipeHtmlParser.parseJadlonomiaWpJsonSearch(json)
        assertEquals(1, res.size)
        assertEquals("Curry z dyni & nerkowców", res[0].title)
        assertEquals(RecipeSite.JADLONOMIA, res[0].site)
        assertEquals("https://jadlonomia.com/med.jpg", res[0].imageUrl)
    }

    @Test
    fun `parses jadlonomia RecipeCard with fractions, optional items and steps`() {
        val html = """
            <html><body>
              <h1>Curry z dyni</h1>
              <div id="RecipeCard">
                <div class="font-bold subtitle">Składniki na 4 porcje:</div>
                <p>500 g dyni hokkaido<br/>½ łyżeczki soli<br/>1 puszka mleka kokosowego<br/>do podania: świeża kolendra</p>
                <div class="font-bold subtitle big-margin-top">Przygotowanie:</div>
                <div class="hyphenate"><ol><li>Pokrój dynię w kostkę.</li><li>Gotuj z mlekiem kokosowym.</li></ol></div>
              </div>
            </body></html>
        """.trimIndent()

        val detail = RecipeHtmlParser.parseRecipePage(
            html,
            "https://jadlonomia.com/przepisy/curry-z-dyni/",
            RecipeSite.JADLONOMIA
        )
        assertNotNull(detail)
        assertEquals("Curry z dyni", detail!!.title)
        assertEquals(4.0, detail.servings!!, 0.01)
        assertEquals(4, detail.ingredients.size)
        assertEquals(500.0, detail.ingredients[0].qty!!, 0.01)
        assertEquals("g", detail.ingredients[0].unit)
        assertEquals(0.5, detail.ingredients[1].qty!!, 0.01)
        assertFalse(detail.ingredients[2].optional)
        assertTrue(detail.ingredients[3].optional)
        assertEquals("Do podania", detail.ingredients[3].group)
        assertEquals(2, detail.steps.size)
    }

    @Test
    fun `parses json-ld recipe with instructions and optional marker`() {
        val html = """
            <html><head>
              <script type="application/ld+json">
              {
                "@context": "https://schema.org",
                "@type": "Recipe",
                "name": "Zupa pomidorowa",
                "recipeYield": "4 porcje",
                "recipeIngredient": [
                  "1 l bulionu warzywnego",
                  "500 ml passaty pomidorowej",
                  "sól i pieprz do smaku",
                  "świeża bazylia (opcjonalnie)"
                ],
                "recipeInstructions": [
                  {"@type": "HowToStep", "text": "Zagotuj bulion."},
                  {"@type": "HowToStep", "text": "Dodaj passatę i dopraw."}
                ]
              }
              </script>
            </head><body><h1>Zupa pomidorowa</h1></body></html>
        """.trimIndent()

        val detail = RecipeHtmlParser.parseRecipePage(
            html,
            "https://aniagotuje.pl/przepis/zupa-pomidorowa",
            RecipeSite.ANIA_GOTUJE
        )
        assertNotNull(detail)
        assertEquals("Zupa pomidorowa", detail!!.title)
        assertEquals(4.0, detail.servings!!, 0.01)
        assertEquals(4, detail.ingredients.size)
        assertNull(detail.ingredients[2].qty)
        assertEquals("do smaku", detail.ingredients[2].note)
        assertTrue(detail.ingredients[3].optional)
        assertEquals(2, detail.steps.size)
    }
}
