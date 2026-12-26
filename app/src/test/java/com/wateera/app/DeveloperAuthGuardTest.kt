package com.wateera.app

import com.wateera.app.core.push.DEVELOPER_ADMIN_EMAIL
import com.wateera.app.core.push.DeveloperAuthGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeveloperAuthGuardTest {
    @Test
    fun adminGuard_allowsOnlyVerifiedDeveloperEmail() {
        assertTrue(DeveloperAuthGuard.isAuthorizedDeveloper(true, true, DEVELOPER_ADMIN_EMAIL))
        assertTrue(DeveloperAuthGuard.isAuthorizedDeveloper(true, true, "YOUSEFZAKY25@GMAIL.COM"))
        assertFalse(DeveloperAuthGuard.isAuthorizedDeveloper(false, true, DEVELOPER_ADMIN_EMAIL))
        assertFalse(DeveloperAuthGuard.isAuthorizedDeveloper(true, false, DEVELOPER_ADMIN_EMAIL))
        assertFalse(DeveloperAuthGuard.isAuthorizedDeveloper(true, true, "yousefzaky25@outlook.com"))
        assertFalse(DeveloperAuthGuard.isAuthorizedDeveloper(true, true, "random@gmail.com"))
        assertFalse(DeveloperAuthGuard.isAuthorizedDeveloper(true, true, null))
    }
}
