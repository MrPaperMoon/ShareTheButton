package mrpapermoon.customebutton.ui

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/** Gives each request an independent stream controlled by the test. */
internal class TestActor : Actor {
    val requests = mutableListOf<Event>()
    private val streams = mutableListOf<Channel<InternalEvent>>()

    override fun act(event: Event): Flow<InternalEvent> {
        requests += event
        val stream = Channel<InternalEvent>(12)
        streams += stream
        return stream.receiveAsFlow()
    }

    fun reply(result: InternalEvent, index: Int = streams.lastIndex) {
        streams[index].trySend(result).getOrThrow()
    }
}
