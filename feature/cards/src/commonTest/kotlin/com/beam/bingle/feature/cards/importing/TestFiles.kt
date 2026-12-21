package com.beam.bingle.feature.cards.importing

/** The repository's root folder, as the build passes it to the tests. */
internal expect val REPO_ROOT: String

/** The text of the file at [path], relative to the repository root, or null when there is none. */
internal expect fun readRepoFile(path: String): String?
