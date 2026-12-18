package com.example.valheim_tutorial.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorsTest {

    @Test
    fun login_rules() {
        assertTrue(Validators.login("viking_01").isValid)
        assertFalse(Validators.login("").isValid)
        assertFalse(Validators.login("ab").isValid)          // too short
        assertFalse(Validators.login("викинг").isValid)      // cyrillic not allowed
        assertFalse(Validators.login("a".repeat(21)).isValid)
    }

    @Test
    fun password_needsLengthLettersAndDigits() {
        assertTrue(Validators.password("odin123").isValid)
        assertFalse(Validators.password("abc12").isValid)    // too short
        assertFalse(Validators.password("abcdefg").isValid)  // no digits
        assertFalse(Validators.password("1234567").isValid)  // no letters
    }

    @Test
    fun passwordsMatch() {
        assertTrue(Validators.passwordsMatch("odin123", "odin123").isValid)
        assertFalse(Validators.passwordsMatch("odin123", "odin124").isValid)
    }

    @Test
    fun noteTitle_requiredAndLimited() {
        assertTrue(Validators.noteTitle("Поход на Эйктюра").isValid)
        assertFalse(Validators.noteTitle("  ").isValid)
        assertFalse(Validators.noteTitle("x".repeat(Validators.MAX_TITLE + 1)).isValid)
    }

    @Test
    fun reminder_mustBeInFuture() {
        val now = 1_000_000L
        assertTrue(Validators.reminder(null, now).isValid)
        assertTrue(Validators.reminder(now + 60_000, now).isValid)
        assertFalse(Validators.reminder(now - 1, now).isValid)
    }
}

class PasswordHasherTest {

    @Test
    fun verify_acceptsRightPasswordOnly() {
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash("odin123", salt)
        assertTrue(PasswordHasher.verify("odin123", salt, hash))
        assertFalse(PasswordHasher.verify("odin124", salt, hash))
    }

    @Test
    fun samePasswordDifferentSalt_givesDifferentHash() {
        assertNotEquals(
            PasswordHasher.hash("odin123", PasswordHasher.newSalt()),
            PasswordHasher.hash("odin123", PasswordHasher.newSalt())
        )
    }

    @Test
    fun hashIsNotThePassword() {
        val salt = PasswordHasher.newSalt()
        assertFalse(PasswordHasher.hash("odin123", salt).contains("odin123"))
    }
}
