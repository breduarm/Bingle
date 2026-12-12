package com.beam.bingle.core.common

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSMakeRange
import platform.Foundation.NSString
import platform.Foundation.NSStringEnumerationByComposedCharacterSequences
import platform.Foundation.create
import platform.Foundation.enumerateSubstringsInRange

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
public actual fun String.graphemeLength(): Int {
    if (isEmpty()) return 0
    val nsString = NSString.create(string = this)
    var count = 0
    nsString.enumerateSubstringsInRange(
        range = NSMakeRange(0u, nsString.length),
        options = NSStringEnumerationByComposedCharacterSequences,
    ) { _, _, _, _ -> count++ }
    return count
}
