package com.wateera.app

import com.wateera.app.core.updater.GitHubUpdateChecker
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdateCheckerTest {
    @Test
    fun semver_comparesStandardAndPreReleaseTags() {
        assertTrue(GitHubUpdateChecker.isNewerVersion("2.2.0", "2.1.0"))
        assertTrue(GitHubUpdateChecker.isNewerVersion("v2.10.0", "2.9.9"))
        assertTrue(GitHubUpdateChecker.isNewerVersion("2.2.0", "2.2.0-beta.1"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("2.2.0-beta.1", "2.2.0"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("2.2.0", "2.2.0"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("1.9.9", "2.0.0"))
    }
}
