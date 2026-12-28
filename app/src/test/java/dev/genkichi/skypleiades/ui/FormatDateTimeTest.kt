package dev.genkichi.skypleiades.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import kotlin.time.Instant

class FormatDateTimeTest {
    @Test
    fun `日時を東京の時計で見た24時間の形にする`() {
        val instant = Instant.parse("2027-01-20T14:59:00Z")

        val result = formatDateTime(instant, ZoneId.of("Asia/Tokyo"))

        assertEquals("2027-01-20 23:59", result)
    }

    @Test
    fun `同じ時点でもニューヨークの時計では別の日時になる`() {
        val instant = Instant.parse("2027-01-20T14:59:00Z")

        val result = formatDateTime(instant, ZoneId.of("America/New_York"))

        assertEquals("2027-01-20 09:59", result)
    }

    @Test
    fun `日時がないときは未入力と出力する`() {
        val instant = null

        val result = formatDateTime(instant, ZoneId.of("Asia/Tokyo"))

        assertEquals("未入力", result)
    }
}
