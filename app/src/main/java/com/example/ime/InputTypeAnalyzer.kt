package com.example.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.example.data.EditorContext
import com.example.data.InputFieldType
import com.example.data.ReturnAction
import com.example.data.WritingContextKey

/**
 * Real Android EditorInfo-driven context detector.
 * Inspects declared inputType class, variation, flags, and imeOptions (plus Android autofill/hint
 * keywords where declared safely) without guessing unsafe layouts or relying solely on package name.
 */
object InputTypeAnalyzer {

    fun analyze(editorInfo: EditorInfo?): EditorContext {
        if (editorInfo == null) return EditorContext()

        val inputType = editorInfo.inputType
        val cls = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val flags = inputType and InputType.TYPE_MASK_FLAGS
        val imeAction = editorInfo.imeOptions and EditorInfo.IME_MASK_ACTION
        val hintText = editorInfo.hintText?.toString()?.lowercase().orEmpty()

        val isPasswordText = cls == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            )
        val isVisiblePassword = cls == InputType.TYPE_CLASS_TEXT &&
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        val isPin = cls == InputType.TYPE_CLASS_NUMBER &&
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD

        val isSensitive = isPasswordText || isVisiblePassword || isPin

        val fieldType = when (cls) {
            InputType.TYPE_CLASS_NUMBER -> when {
                isPin -> InputFieldType.PIN
                (flags and InputType.TYPE_NUMBER_FLAG_DECIMAL) != 0 -> InputFieldType.DECIMAL
                hintText.contains("zip") || hintText.contains("postal") -> InputFieldType.POSTAL_CODE
                else -> InputFieldType.NUMBER
            }
            InputType.TYPE_CLASS_PHONE -> InputFieldType.PHONE
            InputType.TYPE_CLASS_DATETIME -> InputFieldType.DATE_TIME
            InputType.TYPE_CLASS_TEXT -> when (variation) {
                InputType.TYPE_TEXT_VARIATION_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD -> InputFieldType.PASSWORD
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD -> InputFieldType.VISIBLE_PASSWORD
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> InputFieldType.EMAIL
                InputType.TYPE_TEXT_VARIATION_URI -> InputFieldType.URL
                InputType.TYPE_TEXT_VARIATION_POSTAL_ADDRESS -> InputFieldType.POSTAL_CODE
                InputType.TYPE_TEXT_VARIATION_PERSON_NAME -> InputFieldType.PERSON_NAME
                InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT -> when {
                    imeAction == EditorInfo.IME_ACTION_SEARCH -> InputFieldType.WEB_SEARCH
                    else -> InputFieldType.TEXT
                }
                else -> when {
                    hintText.contains("username") || hintText == "user name" -> InputFieldType.USERNAME
                    hintText.contains("zip") || hintText.contains("postal") -> InputFieldType.POSTAL_CODE
                    imeAction == EditorInfo.IME_ACTION_SEARCH -> InputFieldType.SEARCH
                    (flags and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0 -> InputFieldType.MULTI_LINE
                    else -> InputFieldType.TEXT
                }
            }
            else -> InputFieldType.TEXT
        }

        val noSuggestionsFlag = (flags and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0
        val autoCorrectFlag = (flags and InputType.TYPE_TEXT_FLAG_AUTO_CORRECT) != 0
        val capWordsFlag = (flags and InputType.TYPE_TEXT_FLAG_CAP_WORDS) != 0
        val noPersonalized = (editorInfo.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0

        val isStructured = isSensitive ||
            fieldType == InputFieldType.EMAIL ||
            fieldType == InputFieldType.URL ||
            fieldType == InputFieldType.USERNAME ||
            fieldType == InputFieldType.NUMBER ||
            fieldType == InputFieldType.PHONE ||
            fieldType == InputFieldType.DECIMAL ||
            fieldType == InputFieldType.DATE_TIME ||
            fieldType == InputFieldType.POSTAL_CODE

        val allowSuggestions = !isSensitive &&
            !noSuggestionsFlag &&
            fieldType != InputFieldType.EMAIL &&
            fieldType != InputFieldType.URL &&
            fieldType != InputFieldType.USERNAME &&
            fieldType != InputFieldType.NUMBER &&
            fieldType != InputFieldType.PHONE &&
            fieldType != InputFieldType.DECIMAL &&
            fieldType != InputFieldType.DATE_TIME &&
            fieldType != InputFieldType.POSTAL_CODE

        val allowAutoCorrect = allowSuggestions &&
            (autoCorrectFlag ||
                fieldType == InputFieldType.TEXT ||
                fieldType == InputFieldType.MULTI_LINE)

        val allowAutoCap = !isStructured &&
            fieldType != InputFieldType.SEARCH &&
            fieldType != InputFieldType.WEB_SEARCH

        val autoCapWords = fieldType == InputFieldType.PERSON_NAME || capWordsFlag

        val returnAction = if ((editorInfo.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) {
            ReturnAction.NEW_LINE
        } else {
            when (imeAction) {
                EditorInfo.IME_ACTION_GO -> ReturnAction.GO
                EditorInfo.IME_ACTION_SEARCH -> ReturnAction.SEARCH
                EditorInfo.IME_ACTION_SEND -> ReturnAction.SEND
                EditorInfo.IME_ACTION_NEXT -> ReturnAction.NEXT
                EditorInfo.IME_ACTION_DONE -> ReturnAction.DONE
                else -> when {
                    fieldType == InputFieldType.PHONE -> ReturnAction.DIAL
                    fieldType == InputFieldType.URL -> ReturnAction.GO
                    fieldType == InputFieldType.SEARCH || fieldType == InputFieldType.WEB_SEARCH -> ReturnAction.SEARCH
                    fieldType == InputFieldType.MULTI_LINE -> ReturnAction.NEW_LINE
                    else -> ReturnAction.RETURN
                }
            }
        }

        val writingContext = when {
            isSensitive -> WritingContextKey.GENERAL
            fieldType == InputFieldType.EMAIL -> WritingContextKey.EMAIL
            fieldType == InputFieldType.SEARCH || fieldType == InputFieldType.WEB_SEARCH -> WritingContextKey.SEARCH
            imeAction == EditorInfo.IME_ACTION_SEND -> WritingContextKey.CHAT
            fieldType == InputFieldType.MULTI_LINE -> WritingContextKey.NOTE
            else -> WritingContextKey.GENERAL
        }

        return EditorContext(
            fieldType = fieldType,
            returnAction = returnAction,
            isPasswordOrSensitive = isSensitive,
            allowSuggestions = allowSuggestions,
            allowAutoCapitalize = allowAutoCap || autoCapWords,
            autoCapitalizeWords = autoCapWords,
            allowAutoCorrect = allowAutoCorrect,
            allowPersonalizedLearning = !isSensitive && !noPersonalized,
            writingContext = writingContext
        )
    }
}
