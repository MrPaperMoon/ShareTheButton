package mrpapermoon.customebutton.ui

import kotlinx.coroutines.CancellationException
import mrpapermoon.customebutton.data.RemoteDataException
import mrpapermoon.customebutton.data.backend.ApiFailure
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class UiErrorTest {
    @Test
    fun classifiesRequestFailuresWithoutExposingTechnicalDetails() {
        assertEquals(UiError.Input, ApiFailure(400).reportFailure("Test"))
        assertEquals(UiError.State, ApiFailure(401).reportFailure("Test"))
        assertEquals(UiError.State, ApiFailure(409).reportFailure("Test"))
        assertEquals(UiError.Server, ApiFailure(503).reportFailure("Test"))
        assertEquals(UiError.Server, RemoteDataException("Firebase Auth: CONFIGURATION_NOT_FOUND").reportFailure("Test"))
    }

    @Test
    fun doesNotConvertCancellationOrFatalErrorsToFeedback() {
        assertFailsWith<CancellationException> { CancellationException().reportFailure("Test") }
        assertFailsWith<AssertionError> { AssertionError().reportFailure("Test") }
    }
}
