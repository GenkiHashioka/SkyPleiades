package dev.genkichi.skypleiades.ui

import dev.genkichi.skypleiades.data.SaleMethod
import dev.genkichi.skypleiades.data.TicketSale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Instant

class TicketSaleInputToTicketSaleTest {
    /** テスト用の `TicketSaleInput` を作成する。*/
    private fun createTicketSaleInput(
        eventName: String = "イベント",
        saleType: String = "一般",
        oshiName: String = "宝鐘マリン",
        applicationUrl: String = "https://example.com/apply",
        saleMethod: SaleMethod? = SaleMethod.LOTTERY,
        applicationStartAt: Instant? = Instant.parse("2027-01-10T03:00:00Z"),
        applicationDeadlineAt: Instant? = Instant.parse("2027-01-20T03:00:00Z"),
        resultAnnouncementAt: Instant? = Instant.parse("2027-01-25T03:00:00Z"),
    ): TicketSaleInput = TicketSaleInput(
        eventName = eventName,
        saleType = saleType,
        oshiName = oshiName,
        applicationUrl = applicationUrl,
        saleMethod = saleMethod,
        applicationStartAt = applicationStartAt,
        applicationDeadlineAt = applicationDeadlineAt,
        resultAnnouncementAt = resultAnnouncementAt,
    )

    @Test
    fun `入力した値がそのまま受付に入る`() {
        val input = createTicketSaleInput()

        val result = input.toTicketSale()

        assertEquals(
            TicketSale(
                eventName = "イベント",
                saleMethod = SaleMethod.LOTTERY,
                saleType = "一般",
                oshiName = "宝鐘マリン",
                applicationUrl = "https://example.com/apply",
                applicationStartAt = Instant.parse("2027-01-10T03:00:00Z"),
                applicationDeadlineAt = Instant.parse("2027-01-20T03:00:00Z"),
                resultAnnouncementAt = Instant.parse("2027-01-25T03:00:00Z"),
            ),
            result
        )
    }

    @Test
    fun `文字の前後の空白を除いて受付に入れる`() {
        val input = createTicketSaleInput(
            eventName = "イベント ",
            saleType = " 一般",
            oshiName = "　宝鐘マリン   ",
            applicationUrl = "  https://example.com/apply　",
        )

        val result = input.toTicketSale()

        assertEquals("イベント", result.eventName)
        assertEquals("一般", result.saleType)
        assertEquals("宝鐘マリン", result.oshiName)
        assertEquals("https://example.com/apply", result.applicationUrl)
    }

    @Test
    fun `推しと申込URLが空ならnullにする`() {
        val input = createTicketSaleInput(
            oshiName = "",
            applicationUrl = "",
        )

        val result = input.toTicketSale()

        assertNull(result.oshiName)
        assertNull(result.applicationUrl)
    }

    @Test
    fun `推しと申込URLが空白だけならnullにする`() {
        val input = createTicketSaleInput(
            oshiName = "   ",
            applicationUrl = "　　",
        )

        val result = input.toTicketSale()

        assertNull(result.oshiName)
        assertNull(result.applicationUrl)
    }

    @Test
    fun `先着では当落発表の日時をnullにする`() {
        val input = createTicketSaleInput(
            saleMethod = SaleMethod.FIRST_COME,
            resultAnnouncementAt = Instant.parse("2027-01-25T03:00:00Z"),
        )

        val result = input.toTicketSale()

        assertNull(result.resultAnnouncementAt)
    }

    @Test
    fun `受け取ったidを受付に入れる`() {
        val input = createTicketSaleInput()

        val result = input.toTicketSale(id = 123L)

        assertEquals(123L, result.id)
    }
}
