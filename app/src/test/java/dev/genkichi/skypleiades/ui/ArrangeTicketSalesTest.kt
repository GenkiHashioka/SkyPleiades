package dev.genkichi.skypleiades.ui

import dev.genkichi.skypleiades.data.SaleMethod
import dev.genkichi.skypleiades.data.TicketSale
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Instant

class ArrangeTicketSalesTest {
    /**
     * テスト用の `TicketSale` を作成する。
     */
    private fun createTicketSale(
        id: Long,
        saleMethod: SaleMethod,
        applicationStartAt: Instant? = null,
        applicationDeadlineAt: Instant? = null,
    ): TicketSale = TicketSale(
        id = id,
        eventName = "イベント",
        saleMethod = saleMethod,
        saleType = "一般",
        oshiName = null,
        applicationUrl = null,
        applicationStartAt = applicationStartAt,
        applicationDeadlineAt = applicationDeadlineAt,
        resultAnnouncementAt = null,
    )

    @Test
    fun `抽選は申込開始が過ぎていても締切の前なら今より先の受付に入る`() {
        val now = Instant.parse("2026-01-01T12:00:00Z")
        val ticketSale = createTicketSale(
            id = 1,
            saleMethod = SaleMethod.LOTTERY,
            applicationStartAt = now - 30.minutes,
            applicationDeadlineAt = now + 1.minutes,
        )

        val result = arrangeTicketSales(listOf(ticketSale), now)

        assertEquals(listOf(1L), result.upcomingTicketSales.map { it.id })
    }

    @Test
    fun `先着は申込開始から1分たったら締切の前でも終わった受付に入る`() {
        val now = Instant.parse("2026-01-01T12:00:00Z")
        val ticketSale = createTicketSale(
            id = 1,
            saleMethod = SaleMethod.FIRST_COME,
            applicationStartAt = now - 1.minutes,
            applicationDeadlineAt = now + 30.minutes,
        )

        val result = arrangeTicketSales(listOf(ticketSale), now)

        assertEquals(listOf(1L), result.endedTicketSales.map { it.id })
    }

    @Test
    fun `逃すと終わる時点から1分が終わる直前は今より先の受付に入る`() {
        val now = Instant.parse("2026-01-01T12:00:00Z")
        val ticketSale = createTicketSale(
            id = 1,
            saleMethod = SaleMethod.LOTTERY,
            applicationDeadlineAt = now - 1.minutes + 1.nanoseconds,
        )

        val result = arrangeTicketSales(listOf(ticketSale), now)

        assertEquals(listOf(1L), result.upcomingTicketSales.map { it.id })
    }

    @Test
    fun `逃すと終わる時点からちょうど1分経過したら終わった受付に入る`() {
        val now = Instant.parse("2026-01-01T12:00:00Z")
        val ticketSale = createTicketSale(
            id = 1,
            saleMethod = SaleMethod.LOTTERY,
            applicationDeadlineAt = now - 1.minutes,
        )

        val result = arrangeTicketSales(listOf(ticketSale), now)

        assertEquals(listOf(1L), result.endedTicketSales.map { it.id })
    }

    @Test
    fun `今より先の受付は逃すと終わる時点が近い順に並ぶ`() {
        val now = Instant.parse("2026-01-01T12:00:00Z")
        val ticketSale1 = createTicketSale(
            id = 1,
            saleMethod = SaleMethod.LOTTERY,
            applicationDeadlineAt = now + 2.minutes,
        )
        val ticketSale2 = createTicketSale(
            id = 2,
            saleMethod = SaleMethod.FIRST_COME,
            applicationStartAt = now + 3.minutes,
        )
        val ticketSale3 = createTicketSale(
            id = 3,
            saleMethod = SaleMethod.LOTTERY,
            applicationDeadlineAt = now + 1.minutes,
        )

        val result = arrangeTicketSales(listOf(ticketSale1, ticketSale2, ticketSale3), now)

        assertEquals(listOf(3L, 1L, 2L), result.upcomingTicketSales.map { it.id })
    }

    @Test
    fun `逃すと終わる時点がnullの受付は今より先の受付の最後に並ぶ`() {
        val now = Instant.parse("2026-01-01T12:00:00Z")
        val ticketSale1 = createTicketSale(
            id = 1,
            saleMethod = SaleMethod.LOTTERY,
            applicationDeadlineAt = null,
        )
        val ticketSale2 = createTicketSale(
            id = 2,
            saleMethod = SaleMethod.FIRST_COME,
            applicationStartAt = now + 2.minutes,
        )
        val ticketSale3 = createTicketSale(
            id = 3,
            saleMethod = SaleMethod.LOTTERY,
            applicationDeadlineAt = now + 1.minutes,
        )

        val result = arrangeTicketSales(listOf(ticketSale1, ticketSale2, ticketSale3), now)

        assertEquals(listOf(3L, 2L, 1L), result.upcomingTicketSales.map { it.id })
    }

    @Test
    fun `終わった受付は終わったのが新しい順に並ぶ`() {
        val now = Instant.parse("2026-01-01T12:00:00Z")
        val ticketSale1 = createTicketSale(
            id = 1,
            saleMethod = SaleMethod.LOTTERY,
            applicationDeadlineAt = now - 3.minutes,
        )
        val ticketSale2 = createTicketSale(
            id = 2,
            saleMethod = SaleMethod.FIRST_COME,
            applicationStartAt = now - 1.minutes,
        )
        val ticketSale3 = createTicketSale(
            id = 3,
            saleMethod = SaleMethod.LOTTERY,
            applicationDeadlineAt = now - 2.minutes,
        )

        val result = arrangeTicketSales(listOf(ticketSale1, ticketSale2, ticketSale3), now)

        assertEquals(listOf(2L, 3L, 1L), result.endedTicketSales.map { it.id })
    }

    @Test
    fun `今より先の受付で逃すと終わる時点が同じものは登録した順に並ぶ`() {
        val now = Instant.parse("2026-01-01T12:00:00Z")
        val ticketSale1 = createTicketSale(
            id = 1,
            saleMethod = SaleMethod.LOTTERY,
            applicationDeadlineAt = now + 2.minutes,
        )
        val ticketSale2 = createTicketSale(
            id = 2,
            saleMethod = SaleMethod.FIRST_COME,
            applicationStartAt = now + 1.minutes,
        )
        val ticketSale3 = createTicketSale(
            id = 3,
            saleMethod = SaleMethod.LOTTERY,
            applicationDeadlineAt = now + 2.minutes,
        )

        val result = arrangeTicketSales(listOf(ticketSale3, ticketSale2, ticketSale1), now)

        assertEquals(listOf(2L, 1L, 3L), result.upcomingTicketSales.map { it.id })
    }

    @Test
    fun `終わった受付で逃すと終わる時点が同じものは登録した順に並ぶ`() {
        val now = Instant.parse("2026-01-01T12:00:00Z")
        val ticketSale1 = createTicketSale(
            id = 1,
            saleMethod = SaleMethod.LOTTERY,
            applicationDeadlineAt = now - 2.minutes,
        )
        val ticketSale2 = createTicketSale(
            id = 2,
            saleMethod = SaleMethod.FIRST_COME,
            applicationStartAt = now - 1.minutes,
        )
        val ticketSale3 = createTicketSale(
            id = 3,
            saleMethod = SaleMethod.LOTTERY,
            applicationDeadlineAt = now - 2.minutes,
        )

        val result = arrangeTicketSales(listOf(ticketSale3, ticketSale2, ticketSale1), now)

        assertEquals(listOf(2L, 1L, 3L), result.endedTicketSales.map { it.id })
    }
}
