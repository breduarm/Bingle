package com.beam.bingle.feature.cards.importing

import java.io.File

internal actual val REPO_ROOT: String = requireNotNull(System.getProperty("bingle.repoRoot")) { "run the tests through Gradle" }

internal actual fun readRepoFile(path: String): String? = File(REPO_ROOT, path).takeIf { it.isFile }?.readText()
