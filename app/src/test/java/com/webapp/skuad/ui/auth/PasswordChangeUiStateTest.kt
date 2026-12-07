package com.webapp.skuad.ui.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordChangeUiStateTest {

    private fun met(new: String, current: String = "old12345") =
        PasswordChangeUiState(current = current, new = new).metRules

    @Test
    fun `비어 있으면 모든 조건이 미충족`() {
        assertEquals(emptySet<PasswordRule>(), met(""))
    }

    @Test
    fun `조건은 각각 따로 판단`() {
        assertEquals(setOf(PasswordRule.Letter, PasswordRule.Different, PasswordRule.MaxBytes), met("abc"))
        assertEquals(setOf(PasswordRule.Digit, PasswordRule.Different, PasswordRule.MaxBytes), met("123"))
        assertFalse(PasswordRule.Different in met("old12345"))
        assertFalse(PasswordRule.Different in met("new12345", current = ""))
    }

    @Test
    fun `길이와 바이트 경계값`() {
        assertFalse(PasswordRule.Length in met("a".repeat(7)))
        assertTrue(PasswordRule.Length in met("a".repeat(8)))
        assertTrue(PasswordRule.Length in met("a".repeat(64)))
        assertFalse(PasswordRule.Length in met("a".repeat(65)))
        // 한글은 한 글자에 3바이트
        assertTrue(PasswordRule.MaxBytes in met("가".repeat(24)))
        assertFalse(PasswordRule.MaxBytes in met("가".repeat(24) + "a"))
    }

    @Test
    fun `모든 조건을 채우고 확인 값이 같아야 제출 가능`() {
        val state = PasswordChangeUiState(current = "old12345", new = "new12345", confirm = "new12345")
        assertTrue(state.canSubmit)
        assertFalse(state.copy(confirm = "").canSubmit)
        assertFalse(state.copy(confirm = "new1234").canSubmit)
        assertFalse(state.copy(current = "").canSubmit)
    }
}
