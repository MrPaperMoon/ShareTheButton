package mrpapermoon.customebutton.ui

/**
 * An emission of [Actor.act] delivered to the reducer that accepted the request.
 * Keeping results separate from [Event] prevents a screen from submitting an operation
 * result as new user input.
 */
interface InternalEvent
