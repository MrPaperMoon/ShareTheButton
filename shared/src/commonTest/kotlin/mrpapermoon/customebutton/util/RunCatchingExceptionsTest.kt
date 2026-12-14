package mrpapermoon.customebutton.util

import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class RunCatchingExceptionsTest {
    @Test
    fun returnsValueAfterSuspension() = runTest {
        val result = runCatchingExceptions {
            yield()
            42
        }
        assertEquals(42, result.getOrThrow())
    }

    @Test
    fun capturesOriginalException() {
        val failure = IllegalStateException()
        val result = runCatchingExceptions { throw failure }
        assertSame(failure, result.exceptionOrNull())
    }

    @Test
    fun propagatesCancellation() = runTest {
        val cancelled = CancellationException("Cancelled")
        val thrown = assertFailsWith<CancellationException> {
            runCatchingExceptions {
                yield()
                throw cancelled
            }
        }
        assertSame(cancelled, thrown)
    }

    @Test
    fun propagatesErrors() {
        val failure = AssertionError("Unexpected state")
        val thrown = assertFailsWith<AssertionError> {
            runCatchingExceptions { throw failure }
        }
        assertSame(failure, thrown)
    }
}
