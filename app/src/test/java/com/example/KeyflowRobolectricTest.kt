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

    @Test
    fun inputTypeAnalyzerCoversPinVisiblePasswordDateTimeAndPersonName() {
        val pin = InputTypeAnalyzer.analyze(EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        })
        assertEquals(InputFieldType.PIN, pin.fieldType)
        assertTrue(pin.isPasswordOrSensitive)
        assertFalse(pin.allowSuggestions)
        assertFalse(pin.allowPersonalizedLearning)

        val visiblePwd = InputTypeAnalyzer.analyze(EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        })
        assertEquals(InputFieldType.VISIBLE_PASSWORD, visiblePwd.fieldType)
        assertTrue(visiblePwd.isPasswordOrSensitive)
        assertFalse(visiblePwd.allowAutoCorrect)

        val dt = InputTypeAnalyzer.analyze(EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_DATETIME
        })
        assertEquals(InputFieldType.DATE_TIME, dt.fieldType)

        val person = InputTypeAnalyzer.analyze(EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PERSON_NAME
        })
        assertEquals(InputFieldType.PERSON_NAME, person.fieldType)
        assertTrue(person.autoCapitalizeWords)

        val phoneDial = InputTypeAnalyzer.analyze(EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_PHONE
        })
        assertEquals(ReturnAction.DIAL, phoneDial.returnAction)
    }

    @Test
    fun pinnedClipboardItemsSurviveOverflowDuplicateCopyAndClearUnpinned() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.keyflowDao()
            val now = 1_700_000_000_000L

            val expires = now + 3L * 3600_000L

            // 1. Save an important item and pin it permanently
            dao.upsertClipboardPreservePin("IMPORTANT_PINNED_ADDRESS", "TEXT", now, expiresAtMillis = expires, keepUnpinnedCount = 10)
            val initial = dao.getClipboardByContent("IMPORTANT_PINNED_ADDRESS")!!
            dao.setClipboardPinned(initial.id, pinned = true, pinnedAt = now + 10, expiresAtMillis = 0L)

            // 2. Overflow recent history with 30 new unpinned items (max recent = 10)
            for (i in 1..30) {
                dao.upsertClipboardPreservePin("Recent item #$i", "TEXT", now + 100 + i, expiresAtMillis = expires, keepUnpinnedCount = 10)
            }

            // 3. Re-copy the exact same pinned content -> must remain pinned!
            dao.upsertClipboardPreservePin("IMPORTANT_PINNED_ADDRESS", "TEXT", now + 500, expiresAtMillis = expires, keepUnpinnedCount = 10)
            val afterDup = dao.getClipboardByContent("IMPORTANT_PINNED_ADDRESS")!!
            assertTrue("Duplicate copy must NEVER unpin a pinned clip", afterDup.isPinned)
            assertEquals(0L, afterDup.expiresAtMillis)

            // 4. Purging expired items far in the future must delete unpinned items while keeping pinned!
            dao.deleteExpiredClipboardItems(expires + 1_000L)
            val afterExpire = dao.getClipboardByContent("IMPORTANT_PINNED_ADDRESS")
            assertTrue("Pinned clip must survive auto-expiration", afterExpire?.isPinned == true)
            assertEquals("Unpinned expired clips must be purged", null, dao.getClipboardByContent("Recent item #30"))

            // 5. Clear all unpinned clips -> pinned clip must remain intact!
            dao.clearUnpinnedClipboardItems()
            val remaining = dao.getClipboardByContent("IMPORTANT_PINNED_ADDRESS")
            assertEquals("IMPORTANT_PINNED_ADDRESS", remaining?.content)
            assertTrue(remaining?.isPinned == true)
        } finally {
            db.close()
        }
    }
}
