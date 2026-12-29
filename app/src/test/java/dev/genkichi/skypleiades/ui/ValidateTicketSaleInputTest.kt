package dev.genkichi.skypleiades.ui

import dev.genkichi.skypleiades.data.SaleMethod
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Instant

class ValidateTicketSaleInputTest {
    /** テスト用の `TicketSaleInput` を作成する。そのままなら、決まりをすべて満たす。 */
    private fun createTicketSaleInput(
        eventName: String = "イベント",
        saleType: String = "一般",
        saleMethod: SaleMethod? = SaleMethod.LOTTERY,
        applicationStartAt: Instant? = Instant.parse("2027-01-10T03:00:00Z"),
        applicationDeadlineAt: Instant? = Instant.parse("2027-01-20T03:00:00Z"),
        resultAnnouncementAt: Instant? = Instant.parse("2027-01-25T03:00:00Z"),
    ): TicketSaleInput = TicketSaleInput(
        eventName = eventName,
        saleType = saleType,
        oshiName = "",
        applicationUrl = "",
        saleMethod = saleMethod,
        applicationStartAt = applicationStartAt,
        applicationDeadlineAt = applicationDeadlineAt,
        resultAnnouncementAt = resultAnnouncementAt,
    )

    @Test
    fun `決まりをすべて満たしていればメッセージは出ない`() {
        val input = createTicketSaleInput()

        val result = validateTicketSaleInput(input)

        assertEquals(TicketSaleInputMessages(), result)
    }

    @Test
    fun `イベント名と受付の種類が空ならそれぞれのメッセージが出る`() {
        val input = createTicketSaleInput(
            eventName = "",
            saleType = "",
        )

        val result = validateTicketSaleInput(input)

        assertEquals(
            TicketSaleInputMessages(
                eventNameMessage = "イベント名を入れてください",
                saleTypeMessage = "受付の種類を入れてください",
            ),
            result,
        )
    }

    @Test
    fun `イベント名と受付の種類が空白だけならそれぞれのメッセージが出る`() {
        val input = createTicketSaleInput(
            eventName = "  ",
            saleType = " ",
        )

        val result = validateTicketSaleInput(input)

        assertEquals(
            TicketSaleInputMessages(
                eventNameMessage = "イベント名を入れてください",
                saleTypeMessage = "受付の種類を入れてください",
            ),
            result
        )
    }

    @Test
    fun `方式を選んでいなければ方式のメッセージが出る`() {
        val input = createTicketSaleInput(saleMethod = null)

        val result = validateTicketSaleInput(input)

        assertEquals(
            TicketSaleInputMessages(saleMethodMessage = "受付の方式を選んでください"),
            result,
        )
    }

    @Test
    fun `先着で申込開始が空なら申込開始のメッセージが出る`() {
        val input = createTicketSaleInput(
            saleMethod = SaleMethod.FIRST_COME,
            applicationStartAt = null,
        )

        val result = validateTicketSaleInput(input)

        assertEquals(
            TicketSaleInputMessages(applicationStartAtMessage = "先着では、申込開始の日時が必要です"),
            result,
        )
    }

    @Test
    fun `先着では締切が空でもメッセージは出ない`() {
        val input = createTicketSaleInput(
            saleMethod = SaleMethod.FIRST_COME,
            applicationDeadlineAt = null,
        )

        val result = validateTicketSaleInput(input)

        assertEquals(TicketSaleInputMessages(), result)
    }

    @Test
    fun `抽選では申込開始が空でもメッセージは出ない`() {
        val input = createTicketSaleInput(
            saleMethod = SaleMethod.LOTTERY,
            applicationStartAt = null,
        )

        val result = validateTicketSaleInput(input)

        assertEquals(TicketSaleInputMessages(), result)
    }

    @Test
    fun `抽選で締切が空なら締切必須のメッセージが出る`() {
        val input = createTicketSaleInput(applicationDeadlineAt = null)

        val result = validateTicketSaleInput(input)

        assertEquals(
            TicketSaleInputMessages(applicationDeadlineAtMessage = "抽選では、締切の日時が必要です"),
            result,
        )
    }

    @Test
    fun `締切が申込開始と同じ日時なら締切のメッセージが出る`() {
        val input = createTicketSaleInput(
            applicationStartAt = Instant.parse("2027-01-10T03:00:00Z"),
            applicationDeadlineAt = Instant.parse("2027-01-10T03:00:00Z"),
        )

        val result = validateTicketSaleInput(input)

        assertEquals(
            TicketSaleInputMessages(applicationDeadlineAtMessage = "締切の日時は、申込開始の日時より後にしてください"),
            result,
        )
    }

    @Test
    fun `当落発表が締切と同じ日時なら当落発表のメッセージが出る`() {
        val input = createTicketSaleInput(
            applicationDeadlineAt = Instant.parse("2027-01-20T03:00:00Z"),
            resultAnnouncementAt = Instant.parse("2027-01-20T03:00:00Z"),
        )

        val result = validateTicketSaleInput(input)

        assertEquals(
            TicketSaleInputMessages(resultAnnouncementAtMessage = "当落発表の日時は、締切の日時より後にしてください"),
            result,
        )
    }

    @Test
    fun `先着では当落発表が締切より前でもメッセージは出ない`() {
        val input = createTicketSaleInput(
            saleMethod = SaleMethod.FIRST_COME,
            applicationDeadlineAt = Instant.parse("2027-01-20T03:00:00Z"),
            resultAnnouncementAt = Instant.parse("2027-01-20T02:59:59Z"),
        )

        val result = validateTicketSaleInput(input)

        assertEquals(TicketSaleInputMessages(), result)
    }
}
