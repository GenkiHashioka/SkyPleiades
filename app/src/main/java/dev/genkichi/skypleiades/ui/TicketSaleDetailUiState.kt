package dev.genkichi.skypleiades.ui

import dev.genkichi.skypleiades.data.TicketSale

/**
 * 受付詳細画面に渡す状態。
 */
sealed interface TicketSaleDetailUiState {
    /** データベースから、まだ受付が届いていない。 */
    data object Loading : TicketSaleDetailUiState

    /** 受付が届いた。 */
    data class Loaded(val ticketSale: TicketSale) : TicketSaleDetailUiState

    /** 受付がデータベースにない。編集中に消えた場合も、この状態になる。 */
    data object NotFound : TicketSaleDetailUiState
}
