package mrpapermoon.customebutton.ui

import kotlinx.coroutines.flow.MutableStateFlow

internal class TestState<S>(var value: S) {
    val access = StateAccess(read = { value }, updateIf = { condition, transform ->
        val accepted = condition(value)
        if (accepted) value = transform(value)
        accepted
    })
}

internal fun <S> MutableStateFlow<S>.testAccess(): StateAccess<S> {
    return StateAccess(read = { value }, updateIf = { condition, transform ->
        val accepted = condition(value)
        if (accepted) value = transform(value)
        accepted
    })
}
