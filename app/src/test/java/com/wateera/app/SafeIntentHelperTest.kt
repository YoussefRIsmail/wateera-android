package com.wateera.app

import com.wateera.app.core.security.SafeIntentHelper
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeIntentHelperTest {

    @Test
    fun allowsValidHttpsUrlsOnly() {
        assertTrue(SafeIntentHelper.isSafeHttpsUrl("https://github.com/YoussefRIsmail/wateera-android/releases/latest"))
        assertTrue(SafeIntentHelper.isSafeHttpsUrl("  https://example.com/path?a=1  "))
        assertFalse(SafeIntentHelper.isSafeHttpsUrl("http://example.com"))
        assertFalse(SafeIntentHelper.isSafeHttpsUrl("javascript:alert(1)"))
        assertFalse(SafeIntentHelper.isSafeHttpsUrl("file:///etc/passwd"))
        assertFalse(SafeIntentHelper.isSafeHttpsUrl("intent://evil/#Intent;end"))
        assertFalse(SafeIntentHelper.isSafeHttpsUrl(""))
        assertFalse(SafeIntentHelper.isSafeHttpsUrl(null))
        assertFalse(SafeIntentHelper.isSafeHttpsUrl("https://"))
    }
}
