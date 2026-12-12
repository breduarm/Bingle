package com.beam.bingle.core.testing

import com.beam.bingle.core.common.IdGenerator

/** Returns `id-1`, `id-2`, … in order. */
public class FakeIdGenerator(private val prefix: String = "id-") : IdGenerator {
    private var next = 1

    override fun newId(): String = prefix + next++
}
