package dev.genkichi.skypleiades.ui

import dev.genkichi.skypleiades.data.TicketSale
import dev.genkichi.skypleiades.data.cutoffAt
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * 受付一覧画面に渡す状態。
 */
sealed interface TicketSaleListUiState {
    /** データベースから、まだ 1 回も受付が届いていない。 */
    data object Loading : TicketSaleListUiState

    /** 受付が届き、並び替えと振り分けが済んだ。 */
    data class Loaded(
        /** 今より先の受付。逃すと終わる時点が近い順。逃すと終わる時点が `null` の受付は最後。 */
        val upcomingTicketSales: List<TicketSale>,
        /** 終わった受付。終わったのが新しい順。 */
        val endedTicketSales: List<TicketSale>,
    ) : TicketSaleListUiState
}

/**
 * [ticketSales]を、[now]を基準に、今より先の受付と終わった受付に分けて並べる。
 *
 * 逃すと終わる時点 （`cutoffAt`）から 1 分が経過していない受付と、逃すと終わる時点が `null` の受付を、今より先の受付とする。
 * 逃すと終わる時点が同日、同時刻の受付は、登録した順（`id` の小さい順）に並べる。
 *
 * 今の時刻は、この関数の中では取得せず、呼ぶ側が[now]で渡す。
 */
fun arrangeTicketSales(ticketSales: List<TicketSale>, now: Instant): TicketSaleListUiState.Loaded {
    val (upcomingTicketSales, endedTicketSales) = ticketSales.partition { ticketSale ->
        val cutoffAt = ticketSale.cutoffAt
        cutoffAt == null || cutoffAt + 1.minutes > now
    }

    val sortedUpcomingTicketSales = upcomingTicketSales.sortedWith(
        compareBy(nullsLast()) { upcomingTicketSale: TicketSale -> upcomingTicketSale.cutoffAt }
            .thenBy { it.id }
    )

    val sortedEndedTicketSales = endedTicketSales.sortedWith(
        compareByDescending { endedTicketSale: TicketSale -> endedTicketSale.cutoffAt }
            .thenBy { it.id }
    )

    return TicketSaleListUiState.Loaded(
        upcomingTicketSales = sortedUpcomingTicketSales,
        endedTicketSales = sortedEndedTicketSales,
    )
}
