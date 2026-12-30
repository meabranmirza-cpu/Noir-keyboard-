package com.example.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.example.data.EditorContext
import com.example.data.InputFieldType
import com.example.data.ReturnAction

object InputTypeAnalyzer {

    fun analyze(editorInfo: EditorInfo?): EditorContext {
        if (editorInfo == null) return EditorContext()

        val inputType = editorInfo.inputType
        val cls = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val flags = inputType and InputType.TYPE_MASK_FLAGS

        val isPassword = when (cls) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }

        val fieldType = when (cls) {
            InputType.TYPE_CLASS_NUMBER -> when {
                (flags and InputType.TYPE_NUMBER_FLAG_DECIMAL) != 0 -> InputFieldType.DECIMAL
                variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD -> InputFieldType.PASSWORD
                else -> InputFieldType.NUMBER
            }
            InputType.TYPE_CLASS_PHONE -> InputFieldType.PHONE
            InputType.TYPE_CLASS_DATETIME -> InputFieldType.NUMBER
            InputType.TYPE_CLASS_TEXT -> when (variation) {
                InputType.TYPE_TEXT_VARIATION_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD -> InputFieldType.PASSWORD
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> InputFieldType.EMAIL
                InputType.TYPE_TEXT_VARIATION_URI -> InputFieldType.URL
                else -> when {
                    (editorInfo.imeOptions and EditorInfo.IME_MASK_ACTION) == EditorInfo.IME_ACTION_SEARCH ->
                        InputFieldType.SEARCH
                    (flags and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0 ->
                        InputFieldType.MULTI_LINE
                    else -> InputFieldType.TEXT
                }
            }
            else -> InputFieldType.TEXT
        }

        val noSuggestionsFlag = (flags and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0
        val autoCorrectFlag = (flags and InputType.TYPE_TEXT_FLAG_AUTO_CORRECT) != 0
        val noPersonalized = (editorInfo.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0

        val isSensitiveOrStructured = isPassword ||
            fieldType == InputFieldType.EMAIL ||
            fieldType == InputFieldType.URL ||
            fieldType == InputFieldType.NUMBER ||
            fieldType == InputFieldType.PHONE ||
            fieldType == InputFieldType.DECIMAL

        val allowSuggestions = !isSensitiveOrStructured && !noSuggestionsFlag
        val allowAutoCorrect = allowSuggestions && (autoCorrectFlag || fieldType == InputFieldType.TEXT || fieldType == InputFieldType.MULTI_LINE)
        val allowAutoCap = !isSensitiveOrStructured && fieldType != InputFieldType.SEARCH

        val returnAction = if ((editorInfo.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) {
            ReturnAction.NEW_LINE
        } else {
            when (editorInfo.imeOptions and EditorInfo.IME_MASK_ACTION) {
                EditorInfo.IME_ACTION_GO -> ReturnAction.GO
                EditorInfo.IME_ACTION_SEARCH -> ReturnAction.SEARCH
                EditorInfo.IME_ACTION_SEND -> ReturnAction.SEND
                EditorInfo.IME_ACTION_NEXT -> ReturnAction.NEXT
                EditorInfo.IME_ACTION_DONE -> ReturnAction.DONE
                else -> ReturnAction.RETURN
            }
        }

        return EditorContext(
            fieldType = fieldType,
            returnAction = returnAction,
            isPasswordOrSensitive = isPassword,
            allowSuggestions = allowSuggestions,
            allowAutoCapitalize = allowAutoCap,
            allowAutoCorrect = allowAutoCorrect,
            allowPersonalizedLearning = !isPassword && !noPersonalized
        )
    }
}
