package com.wateera.app

import com.wateera.app.core.sync.DriveHttpErrors
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleDriveSyncErrorTest {
    @Test
    fun non2xxStatusCodes_returnClearArabicMessages() {
        listOf(400, 401, 403, 404, 429, 500, 503).forEach { code ->
            val msg = DriveHttpErrors.messageForStatus(code)
            assertTrue("Expected message containing $code, got: $msg", msg.contains(code.toString()))
        }
    }
}
