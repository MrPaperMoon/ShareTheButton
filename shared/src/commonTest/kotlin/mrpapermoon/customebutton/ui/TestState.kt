package mrpapermoon.customebutton.ui

internal class TestState<S>(var value: S) {
    val access = StateAccess(read = { value }, updateIf = { condition, transform ->
        val accepted = condition(value)
        if (accepted) value = transform(value)
        accepted
    })
}
