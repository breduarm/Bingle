package com.beam.bingle.core.common

import kotlinx.cinterop.BetaInteropApi
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.localizedCaseInsensitiveCompare

@OptIn(BetaInteropApi::class)
internal actual fun compareNames(a: String, b: String): Int =
    NSString.create(string = a).localizedCaseInsensitiveCompare(b).toInt()
