package com.thepoo7an.unimate

import com.thepoo7an.unimate.presentation.permissions.needsPermissionPrompt
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionPromptTest {

    @Test
    fun `first run shows the prompt`() {
        assertTrue(needsPermissionPrompt(lastPromptedVersionCode = 0, currentVersionCode = 2))
    }

    @Test
    fun `app update shows the prompt again`() {
        assertTrue(needsPermissionPrompt(lastPromptedVersionCode = 1, currentVersionCode = 2))
    }

    @Test
    fun `same version does not show the prompt again`() {
        assertFalse(needsPermissionPrompt(lastPromptedVersionCode = 2, currentVersionCode = 2))
    }
}
