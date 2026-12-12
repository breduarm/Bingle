package com.beam.bingle.core.common

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Creates unique IDs. Injected so tests get deterministic IDs. */
public fun interface IdGenerator {
    public fun newId(): String
}

@OptIn(ExperimentalUuidApi::class)
public object UuidIdGenerator : IdGenerator {
    override fun newId(): String = Uuid.random().toString()
}
