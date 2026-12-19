package mrpapermoon.customebutton.util

import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StateFlowAccessTest {
    @Test
    fun atomicRetryAppliesTheTransformationToTheLatestValue() {
        val flow = MutableStateFlow(0)
        var attempts = 0
        val accepted = flow.updateIf({ true }) { current ->
            if (++attempts == 1) flow.value = 40
            current + 1
        }
        assertTrue(accepted)
        assertEquals(2, attempts)
        assertEquals(41, flow.value)
    }

    @Test
    fun retryRejectsTheRequestIfAnotherWriterAlreadyStartedIt() {
        val flow = MutableStateFlow(false)
        val accepted = flow.updateIf({ !it }) {
            flow.value = true
            true
        }
        assertFalse(accepted)
        assertTrue(flow.value)
    }
}
