package com.nearbarbers.app.presentation.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsPasswordTest {
    @Test
    fun `password change requires current password and matching valid new password`() {
        assertEquals(PasswordMessage.CURRENT_REQUIRED, validatePasswordChange("", "newpass", "newpass"))
        assertEquals(PasswordMessage.TOO_SHORT, validatePasswordChange("old", "12345", "12345"))
        assertEquals(PasswordMessage.TOO_SHORT, validatePasswordChange("old", "      ", "      "))
        assertEquals(PasswordMessage.MISMATCH, validatePasswordChange("old", "newpass", "different"))
        assertNull(validatePasswordChange("old", "newpass", "newpass"))
    }
}
