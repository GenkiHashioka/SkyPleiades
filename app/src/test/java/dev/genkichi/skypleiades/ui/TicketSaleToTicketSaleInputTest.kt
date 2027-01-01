package dev.genkichi.skypleiades.ui

import dev.genkichi.skypleiades.data.SaleMethod
import dev.genkichi.skypleiades.data.TicketSale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Instant

class TicketSaleToTicketSaleInputTest {
    /** テスト用の `TicketSale` を作成する。*/
    private fun createTicketSale(
        eventName: String = "イベント",
        saleMethod: SaleMethod = SaleMethod.LOTTERY,
        saleType: String = "一般",
        oshiName: String? = "宝鐘マリン",
        applicationUrl: String? = "https://example.com/apply",
        applicationStartAt: Instant? = Instant.parse("2027-01-10T03:00:00Z"),
        applicationDeadlineAt: Instant? = Instant.parse("2027-01-20T03:00:00Z"),
        resultAnnouncementAt: Instant? = Instant.parse("2027-01-25T03:00:00Z"),
    ): TicketSale = TicketSale(
        eventName = eventName,
        saleMethod = saleMethod,
        saleType = saleType,
        oshiName = oshiName,
        applicationUrl = applicationUrl,
        applicationStartAt = applicationStartAt,
        applicationDeadlineAt = applicationDeadlineAt,
        resultAnnouncementAt = resultAnnouncementAt,
    )

    @Test
    fun `受付の値がそのまま入力の写しに入る`() {
        val input = createTicketSale()

        val result = input.toTicketSaleInput()

        assertEquals(
            TicketSaleInput(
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
    fun `推しと申込URLがnullなら空文字が入る`() {
        val input = createTicketSale(
            oshiName = null,
            applicationUrl = null,
        )

        val result = input.toTicketSaleInput()

        assertEquals("", result.oshiName)
        assertEquals("", result.applicationUrl)
    }

    @Test
    fun `日時がnullならnullのままにする`() {
        val input = createTicketSale(
            applicationStartAt = null,
            applicationDeadlineAt = null,
            resultAnnouncementAt = null,
        )

        val result = input.toTicketSaleInput()

        assertNull(result.applicationStartAt)
        assertNull(result.applicationDeadlineAt)
        assertNull(result.resultAnnouncementAt)
    }
}
