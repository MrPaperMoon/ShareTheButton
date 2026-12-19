package mrpapermoon.customebutton.util

import kotlin.test.Test
import kotlin.test.assertTrue

class AvailableProcessorsTest {
    @Test
    fun returnsPositiveProcessorCount() {
        val count = getAvailableProcessors()
        assertTrue(count > 0, "Available processors count should be greater than 0, but was $count")
    }
}
