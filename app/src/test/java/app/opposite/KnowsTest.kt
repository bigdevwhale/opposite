package app.opposite

import app.opposite.domain.House
import org.junit.Assert.assertEquals
import org.junit.Test

/** #4: «Лаптевы уже знают», not «знает». */
class KnowsTest {
    @Test fun theVerbAgrees() {
        assertEquals("Соня уже знает", House.resident(4).knowsRu)
        assertEquals("Лаптевы уже знают", House.resident(5).knowsRu)
        assertEquals("Лена и Петя уже знают", House.resident(21).knowsRu)
        assertEquals("В квартире 5 уже знают", House.resident(24).knowsRu)
        assertEquals("The Laptevs know", House.resident(5).knowsEn)
        assertEquals("Sonya knows", House.resident(4).knowsEn)
    }
}
