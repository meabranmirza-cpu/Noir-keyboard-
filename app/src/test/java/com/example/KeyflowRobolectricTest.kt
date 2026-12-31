package com.example

import android.content.Context
import android.text.InputType
import android.view.inputmethod.EditorInfo
import androidx.test.core.app.ApplicationProvider
import com.example.data.InputFieldType
import com.example.data.ReturnAction
import com.example.ime.InputTypeAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KeyflowRobolectricTest {

    @Test
    fun appNameMatchesNoirKeyboard() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("NOIR Keyboard", context.getString(R.string.app_name))
        assertEquals("NOIR Keyboard", context.getString(R.string.ime_label))
    }

    @Test
    fun inputTypeAnalyzerDetectsPasswordAndDisablesLearning() {
        val info = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            imeOptions = EditorInfo.IME_ACTION_DONE
        }
        val analyzed = InputTypeAnalyzer.analyze(info)
        assertEquals(InputFieldType.PASSWORD, analyzed.fieldType)
        assertTrue(analyzed.isPasswordOrSensitive)
        assertFalse(analyzed.allowSuggestions)
        assertFalse(analyzed.allowAutoCorrect)
        assertFalse(analyzed.allowPersonalizedLearning)
        assertEquals(ReturnAction.DONE, analyzed.returnAction)
    }

    @Test
    fun inputTypeAnalyzerDetectsEmailUrlPhoneAndNumber() {
        val emailInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            imeOptions = EditorInfo.IME_ACTION_NEXT
        }
        assertEquals(InputFieldType.EMAIL, InputTypeAnalyzer.analyze(emailInfo).fieldType)

        val urlInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_GO
        }
        assertEquals(InputFieldType.URL, InputTypeAnalyzer.analyze(urlInfo).fieldType)

        val phoneInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_PHONE
        }
        assertEquals(InputFieldType.PHONE, InputTypeAnalyzer.analyze(phoneInfo).fieldType)

        val decimalInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        assertEquals(InputFieldType.DECIMAL, InputTypeAnalyzer.analyze(decimalInfo).fieldType)
    }
}
