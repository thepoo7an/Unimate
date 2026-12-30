package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.domain.share.ScheduleShareCodec
import com.thepoo7an.unimate.domain.share.ShareDecodeResult
import com.thepoo7an.unimate.domain.share.SharedCourseDto
import com.thepoo7an.unimate.domain.share.SharedExamDto
import com.thepoo7an.unimate.domain.share.SharedSchedulePayload
import com.thepoo7an.unimate.domain.share.SharedSessionDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleShareCodecTest {

    @Test
    fun `encodes with UM1 prefix and round-trips Persian schedule faithfully`() {
        val payload = SharedSchedulePayload(
            v = 1,
            sem = "پاییز ۱۴۰۵",
            cs = listOf(
                SharedCourseDto(
                    n = "مهندسی نرم‌افزار",
                    u = 3,
                    i = "دکتر محمدی",
                    c = "CE401",
                    ss = listOf(
                        SharedSessionDto(d = 0, s = 540, e = 660, l = "کلاس ۳۰۲", w = WeekType.EVERY.name),
                        SharedSessionDto(d = 2, s = 660, e = 780, l = "آزمایشگاه", w = WeekType.ODD.name)
                    ),
                    ex = listOf(
                        SharedExamDto(
                            t = "پایان‌ترم",
                            tp = AssessmentType.FINAL.name,
                            dt = 1_760_000_000_000L,
                            st = 540,
                            l = "سالن امتحانات",
                            wt = 60.0
                        )
                    )
                )
            )
        )

        val encoded = ScheduleShareCodec.encode(payload)
        assertTrue(encoded.startsWith(ScheduleShareCodec.PREFIX))

        val decoded = ScheduleShareCodec.decode(encoded)
        assertTrue(decoded is ShareDecodeResult.Valid)
        assertEquals(payload, (decoded as ShareDecodeResult.Valid).payload)
    }

    @Test
    fun `rejects malformed strings, bad version, and invalid session times`() {
        assertEquals(ShareDecodeResult.Invalid, ScheduleShareCodec.decode("hello world"))
        assertEquals(ShareDecodeResult.Invalid, ScheduleShareCodec.decode("UM1:!!!not-base64!!!"))
        assertEquals(
            ShareDecodeResult.Invalid,
            ScheduleShareCodec.decode("""{"v":2,"cs":[{"n":"Math","u":3}]}""")
        )
        assertEquals(
            ShareDecodeResult.Invalid,
            ScheduleShareCodec.decode(
                """{"v":1,"cs":[{"n":"Math","u":3,"ss":[{"d":0,"s":600,"e":500,"w":"EVERY"}]}]}"""
            )
        )
        assertEquals(
            ShareDecodeResult.Invalid,
            ScheduleShareCodec.decode(
                """{"v":1,"cs":[{"n":"Math","u":3,"ss":[{"d":0,"s":500,"e":600,"w":"UNKNOWN"}]}]}"""
            )
        )
    }
}
