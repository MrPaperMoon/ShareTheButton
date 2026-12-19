package mrpapermoon.customebutton

/** Carries the raw [link] from the platform to [STBEventReducer] for parsing and validation. */
class DeepLinkReceived(val link: String) : STBEvent
