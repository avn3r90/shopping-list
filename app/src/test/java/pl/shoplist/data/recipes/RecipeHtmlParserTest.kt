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

    @Test
    fun `validates kwestiasmaku and rozkoszny domains`() {
        val ks = RecipeUrlValidator.validate("https://www.kwestiasmaku.com/przepis/szarlotka")
        assertNotNull(ks)
        assertEquals(RecipeSite.KWESTIA_SMAKU, ks!!.second)

        val rk = RecipeUrlValidator.validate("https://rozkoszny.pl/bardzo-puchate-cynamonki/")
        assertNotNull(rk)
        assertEquals(RecipeSite.ROZKOSZNY, rk!!.second)
    }

    @Test
    fun `parses kwestiasmaku search and recipe html`() {
        val searchHtml = """
            <div class="views-row">
              <div class="field-name-field-zdjecie1">
                <a href="/przepis/szarlotka"><img src="https://www.kwestiasmaku.com/img/szarlotka.jpg"/></a>
              </div>
              <div class="field-name-title"><h2><a href="/przepis/szarlotka">Szarlotka</a></h2></div>
            </div>
        """.trimIndent()
        val results = RecipeHtmlParser.parseKwestiaSmakuSearch(searchHtml)
        assertEquals(1, results.size)
        assertEquals("Szarlotka", results[0].title)
        assertEquals("https://www.kwestiasmaku.com/przepis/szarlotka", results[0].url)
        assertEquals(RecipeSite.KWESTIA_SMAKU, results[0].site)
        assertEquals("https://www.kwestiasmaku.com/img/szarlotka.jpg", results[0].imageUrl)

        val recipeHtml = """
            <html><body>
              <h1>Szarlotka</h1>
              <div class="field-name-field-ilosc-porcji">8 porcji</div>
              <div class="field-name-field-skladniki">
                <div class="wyroznione">Jabłka</div>
                <ul>
                  <li>1,5 kg jabłek</li>
                  <li>1/2 łyżeczki cynamonu</li>
                </ul>
                <div class="wyroznione">Ciasto</div>
                <ul>
                  <li>320 g mąki</li>
                </ul>
                <p>Do posypania: cukier puder</p>
              </div>
              <div class="field-name-field-przygotowanie">
                <p>Obierz jabłka.</p>
                <p>Upiecz ciasto.</p>
              </div>
            </body></html>
        """.trimIndent()
        val detail = RecipeHtmlParser.parseRecipePage(
            recipeHtml,
            "https://www.kwestiasmaku.com/przepis/szarlotka",
            RecipeSite.KWESTIA_SMAKU
        )
        assertNotNull(detail)
        assertEquals("Szarlotka", detail!!.title)
        assertEquals(8.0, detail.servings!!, 0.01)
        assertEquals(4, detail.ingredients.size)
        assertEquals("Jabłka", detail.ingredients[0].group)
        assertEquals(1.5, detail.ingredients[0].qty!!, 0.01)
        assertEquals("Ciasto", detail.ingredients[2].group)
        assertEquals(2, detail.steps.size)
    }

    @Test
    fun `parses rozkoszny wp-json search and gutenberg recipe html`() {
        val wpJson = """
            [
              {
                "id": 17443,
                "link": "https://www.rozkoszny.pl/bardzo-puchate-cynamonki/",
                "title": {"rendered": "Bardzo puchate cynamonki"},
                "_embedded": {
                  "wp:featuredmedia": [
                    {"source_url": "https://www.rozkoszny.pl/cyn.jpg"}
                  ]
                }
              }
            ]
        """.trimIndent()
        val search = RecipeHtmlParser.parseRozkosznyWpJsonSearch(wpJson)
        assertEquals(1, search.size)
        assertEquals(RecipeSite.ROZKOSZNY, search[0].site)
        assertEquals("https://www.rozkoszny.pl/cyn.jpg", search[0].imageUrl)

        val recipeHtml = """
            <html><body>
              <h1>Bardzo puchate cynamonki</h1>
              <p class="has-text-align-center has-background" style="background-color:#f3f3f3">
                <strong>Bardzo puchate cynamonki</strong><br>
                <em>6 porcji</em><br>
                Ciasto<br>
                1 szklanka mleka<br>
                360 g mąki pszennej
              </p>
              <p class="has-text-align-center has-background" style="background-color:#f3f3f3">
                Nadzienie<br>
                100 g masła<br>
                2 łyżki cynamonu
              </p>
              <p>1. Wymieszaj składniki na ciasto.</p>
              <p>2. Upiecz bułeczki.</p>
            </body></html>
        """.trimIndent()
        val detail = RecipeHtmlParser.parseRecipePage(
            recipeHtml,
            "https://www.rozkoszny.pl/bardzo-puchate-cynamonki/",
            RecipeSite.ROZKOSZNY
        )
        assertNotNull(detail)
        assertEquals(6.0, detail!!.servings!!, 0.01)
        assertEquals(4, detail.ingredients.size)
        assertEquals("Ciasto", detail.ingredients[0].group)
        assertEquals("Nadzienie", detail.ingredients[2].group)
        assertEquals(2, detail.steps.size)
    }

    @Test
    fun `rozkoszny parser skips drop-cap intro, pan size em and rady-porady tips`() {
        val html = """
            <html><body>
              <h1>Tarta mango (słońce)</h1>
              <p class="has-drop-cap has-background" style="background-color:#f3f3f3">
                Jak smakuje słońce? Moim zdaniem jak ta tarta mango.
              </p>
              <p class="has-text-align-center has-background" style="background-color:#f3f3f3">
                <strong>Tarta mango (słońce)</strong><br>
                <em>23 cm</em><br>
                Spód<br>
                200 g maślanych ciastek<br>
                90 g masła
              </p>
              <p class="has-background" style="background-color:#f3f3f3">
                Rady/porady<br>
                1. Jeśli nie masz piekarnika, możesz pominąć podpiekanie.<br>
                2. Agar trzeba zagotować.
              </p>
              <p>1. Pokrusz ciastka i wymieszaj z masłem.</p>
            </body></html>
        """.trimIndent()

        val detail = RecipeHtmlParser.parseRecipePage(
            html,
            "https://www.rozkoszny.pl/tarta-mango-slonce/",
            RecipeSite.ROZKOSZNY
        )
        assertNotNull(detail)
        assertNull(detail!!.servings)
        assertEquals(2, detail.ingredients.size)
        assertEquals("Spód", detail.ingredients[0].group)
        assertEquals("maślanych ciastek", detail.ingredients[0].name)
        assertEquals(1, detail.steps.size)
    }

    @Test
    fun `parses multi-section aniagotuje post-ingredients-group like kapsalon`() {
        val html = """
            <html><head>
              <script type="application/ld+json">
              {
                "@type": "Recipe",
                "name": "Kapsalon",
                "recipeYield": "4 porcje",
                "recipeIngredient": ["1 pierś z kurczaka"],
                "recipeInstructions": [{"@type": "HowToStep", "text": "Usmaż mięso."}]
              }
              </script>
            </head><body>
              <h1>Kapsalon</h1>
              <div class="post-ingredients">
                <section class="post-ingredients-group">
                  <button class="ing-header post-ingredients-group-header"><strong>Składniki na smażone mięso</strong></button>
                  <ul class="recipe-ing-list">
                    <li><span itemprop="recipeIngredient" class="ingredient-text">1 spora pierś z kurczaka - około 600 g</span></li>
                    <li><span itemprop="recipeIngredient" class="ingredient-text">2 łyżki oleju do smażenia</span></li>
                  </ul>
                </section>
                <section class="post-ingredients-group">
                  <button class="ing-header post-ingredients-group-header"><strong>Pozostałe składniki</strong></button>
                  <ul class="recipe-ing-list">
                    <li>
                      <a href="/przepis/frytki-z-piekarnika" class="ingredient-see-link">zobacz</a>
                      <span itemprop="recipeIngredient" class="ingredient-text">1 kg frytek</span>
                    </li>
                    <li><span itemprop="recipeIngredient" class="ingredient-text">100 g sera żółtego</span></li>
                  </ul>
                </section>
                <section class="post-ingredients-group">
                  <button class="ing-header post-ingredients-group-header"><strong>Składniki na sos czosnkowy</strong></button>
                  <ul class="recipe-ing-list">
                    <li><span itemprop="recipeIngredient" class="ingredient-text">2 ząbki czosnku</span></li>
                  </ul>
                </section>
              </div>
            </body></html>
        """.trimIndent()

        val detail = RecipeHtmlParser.parseRecipePage(
            html,
            "https://aniagotuje.pl/przepis/kapsalon",
            RecipeSite.ANIA_GOTUJE
        )
        assertNotNull(detail)
        assertEquals(4.0, detail!!.servings!!, 0.01)
        assertEquals(5, detail.ingredients.size)
        assertEquals("Składniki na smażone mięso", detail.ingredients[0].group)
        assertEquals("Pozostałe składniki", detail.ingredients[2].group)
        assertFalse(detail.ingredients[2].name.contains("zobacz"))
        assertEquals("Składniki na sos czosnkowy", detail.ingredients[4].group)
        assertEquals(1, detail.steps.size)
    }

    @Test
    fun `parses jadlonomia RecipeCard without Składniki heading starting after Czas przygotowania`() {
        val html = """
            <html><body>
              <h1>Fasolka po meksykańsku</h1>
              <div id="RecipeCard">
                <h2 class="h3" itemprop="name">Fasolka po meksykańsku</h2>
                <ul class="list-unstyled font-semi-bold">
                  <li>Czas przygotowania: do 30 minut <span class="none" itemprop="prepTime">30M</span></li>
                </ul>
                <hr class="short">
                <p>2 cebule czerwone<br />3 – 4 łyżki oleju</p>
                <p>4 puszki fasoli, dowolnej<br />do podania: pieczywo lub ryż</p>
                <div class="font-bold subtitle big-margin-top">Przygotowanie:</div>
                <div class="hyphenate"><ol><li>Cebule pokroić w kostkę.</li></ol></div>
              </div>
            </body></html>
        """.trimIndent()

        val detail = RecipeHtmlParser.parseRecipePage(
            html,
            "https://jadlonomia.com/przepisy/fasolka-po-meksykansku/",
            RecipeSite.JADLONOMIA
        )
        assertNotNull(detail)
        assertEquals(4, detail!!.ingredients.size)
        assertEquals("cebule czerwone", detail.ingredients[0].name)
        assertEquals(4.0, detail.ingredients[2].qty!!, 0.01)
        assertEquals("Do podania", detail.ingredients[3].group)
        assertEquals(1, detail.steps.size)
    }

    @Test
    fun `parses jadlonomia weganski gulasz wegierski with groups and full steps`() {
        val html = """
            <html><body>
              <h1>Wegański gulasz węgierski</h1>
              <div id="RecipeCard">
                <h2 class="h3" itemprop="name">Wegański gulasz węgierski</h2>
                <ul class="list-unstyled font-semi-bold">
                  <li>Czas przygotowania: do 45 minut <span class="none" itemprop="prepTime">45M</span></li>
                </ul>
                <hr class="short">
                <div class="font-bold subtitle">Składniki na 5 - 6 porcji:</div>
                <p><strong>Składniki na pastę gulaszową:</strong><br />2 cebule<br />4 łyżki oleju</p>
                <p>2 łyżki słodkiej papryki<br />1 łyżka ostrej papryki</p>
                <p><strong>Składniki na gulasz:</strong><br />2 marchewki / 500 g<br />500 g pieczarek<br />do podania: bułeczka lub ulubiona kasza</p>
                <div class="font-bold subtitle big-margin-top">Przygotowanie:</div>
                <div class="hyphenate">
                  <ol>
                    <li>Cebulę pokroić w półksiężyce i dusić z przyprawami.</li>
                    <li>Warzywa korzeniowe podsmażyć z pieczarkami i połączyć z pastą.</li>
                  </ol>
                  <p>Porady:</p>
                  <ul>
                    <li>Ilość oleju użytego do cebuli nie może być mniejsza.</li>
                  </ul>
                </div>
              </div>
            </body></html>
        """.trimIndent()

        val detail = RecipeHtmlParser.parseRecipePage(
            html,
            "https://jadlonomia.com/przepisy/weganski-gulasz-wegierski/",
            RecipeSite.JADLONOMIA
        )
        assertNotNull(detail)
        assertEquals(7, detail!!.ingredients.size)
        assertEquals("Składniki na pastę gulaszową", detail.ingredients[0].group)
        assertEquals("Składniki na gulasz", detail.ingredients[4].group)
        assertEquals("Do podania", detail.ingredients[6].group)
        assertEquals(3, detail.steps.size)
        assertTrue(detail.steps[0].contains("Cebulę pokroić"))
        assertTrue(detail.steps[2].contains("Ilość oleju"))
    }
}
