package com.beam.bingle.core.common

import java.text.BreakIterator

public actual fun String.graphemeLength(): Int {
    val iterator = BreakIterator.getCharacterInstance()
    iterator.setText(this)
    var count = 0
    while (iterator.next() != BreakIterator.DONE) count++
    return count
}
