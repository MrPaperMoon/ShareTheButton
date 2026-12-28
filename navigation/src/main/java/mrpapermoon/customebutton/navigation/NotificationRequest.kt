package mrpapermoon.customebutton.navigation

/**
 * An external tap for this account. Only [pressId] may appear in the route.
 * The host preserves the private [snapshot] with the corresponding back stack entry.
 */
class NotificationRequest(val pressId: String, val snapshot: String)
