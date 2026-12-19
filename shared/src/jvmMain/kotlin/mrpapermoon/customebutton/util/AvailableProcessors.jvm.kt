package mrpapermoon.customebutton.util

actual fun getAvailableProcessors(): Int {
    return Runtime.getRuntime().availableProcessors()
}
