package mrpapermoon.customebutton.util

/** Supplies a value of type [D] on demand. Successive calls may return different values. */
fun interface Provider<out D> : () -> D
