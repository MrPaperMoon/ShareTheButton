package mrpapermoon.customebutton.ui.create

import mrpapermoon.customebutton.ui.EventReducer

class CreateButtonEventReducer : EventReducer<CreateButtonEvent, CreateButtonViewState> {
    override fun CreateButtonViewState.reduce(event: CreateButtonEvent): CreateButtonViewState {
        if (createdButtonId != null) return this
        if (!enabled && event !is CreateButtonEvent.Saved && event !is CreateButtonEvent.Failed) return this
        return when (event) {
            is CreateButtonEvent.SelectStep -> copy(step = event.step)
            CreateButtonEvent.Next -> if (canGoNext) copy(step = CreateButtonStep.entries[step.ordinal + 1]) else this
            CreateButtonEvent.Previous -> if (canGoBack) copy(step = CreateButtonStep.entries[step.ordinal - 1]) else this
            CreateButtonEvent.DismissError -> copy(error = null)
            CreateButtonEvent.Save -> copy(enabled = false, error = null)
            is CreateButtonEvent.Failed -> copy(enabled = true, error = event.error)
            is CreateButtonEvent.Saved -> if (enabled) this else copy(createdButtonId = event.id)
        }
    }
}
