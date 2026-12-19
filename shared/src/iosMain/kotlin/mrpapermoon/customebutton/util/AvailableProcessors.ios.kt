package mrpapermoon.customebutton.util

import platform.Foundation.NSProcessInfo

actual fun getAvailableProcessors(): Int {
    return NSProcessInfo.processInfo.activeProcessorCount.toInt()
}
