package com.horivya.app.backup

import com.horivya.app.data.prefs.FocusCharacter
import com.horivya.app.data.prefs.Settings
import org.junit.Assert.assertEquals
import org.junit.Test

class FocusCharacterBackupTest {
    @Test
    fun `every character survives a backup round trip`() {
        for (character in FocusCharacter.entries) {
            val backup = BackupMapper.settingsToBackup(Settings(focusCharacter = character))
            assertEquals(character.name, backup.focusCharacter)
            val restored = BackupMapper.applySettings(Settings(), backup)
            assertEquals(character, restored.focusCharacter)
        }
    }

    @Test
    fun `unknown character in backup keeps current`() {
        val restored = BackupMapper.applySettings(
            Settings(focusCharacter = FocusCharacter.GATO),
            BackupSettings(focusCharacter = "DRAGON"),
        )
        assertEquals(FocusCharacter.GATO, restored.focusCharacter)
    }
}
