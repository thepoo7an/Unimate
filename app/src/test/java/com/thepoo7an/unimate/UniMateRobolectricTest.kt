package com.thepoo7an.unimate

import android.content.Context
import android.icu.util.TimeZone
import androidx.test.core.app.ApplicationProvider
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = UniMateApplication::class)
class UniMateRobolectricTest {

    @Test
    fun `read app name from application context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("UniMate", appName)
    }

    @Test
    fun `jalali date formatter renders persian date with persian numerals`() {
        // 2026-03-21T12:00:00Z -> 1 Farvardin 1405 (Saturday)
        val utcMillis = 1774094400000L
        val formatted = JalaliDateFormatter.formatDate(
            epochMillisUtc = utcMillis,
            language = AppLanguage.PERSIAN,
            calendarType = CalendarType.JALALI,
            timeZone = TimeZone.getTimeZone("UTC")
        )
        assertTrue(formatted.contains("فروردین"))
        assertTrue(formatted.contains("۱۴۰۵"))
    }
}
