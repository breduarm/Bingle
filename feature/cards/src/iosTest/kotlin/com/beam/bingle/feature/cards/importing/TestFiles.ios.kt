package com.beam.bingle.feature.cards.importing

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfFile

internal actual val REPO_ROOT: String =
    requireNotNull(NSProcessInfo.processInfo.environment["BINGLE_REPO_ROOT"] as? String) { "run the tests through Gradle" }

// The simulator runs on the host, so it can read the repository's files in place.
@OptIn(ExperimentalForeignApi::class)
internal actual fun readRepoFile(path: String): String? =
    NSString.stringWithContentsOfFile("$REPO_ROOT/$path", NSUTF8StringEncoding, null)
