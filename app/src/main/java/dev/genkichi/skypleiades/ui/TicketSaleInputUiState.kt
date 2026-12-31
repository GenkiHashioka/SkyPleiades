package dev.genkichi.skypleiades.ui

import dev.genkichi.skypleiades.data.SaleMethod
import kotlin.time.Instant

/** 保存の進み具合。 */
enum class SaveStatus {
    /** 入力中。まだ保存していない。 */
    EDITING,

    /** 保存中。 */
    SAVING,

    /** 保存失敗。メッセージをまだ出し終えていない。 */
    FAILED,

    /** 保存済み。 */
    SAVED,
}

/**
 * 入力画面に渡す状態。
 *
 * 文字の欄の値は含まない。文字は `TextFieldState` のまま、 ViewModel から画面に渡す。
 */
data class TicketSaleInputUiState(
    val saleMethod: SaleMethod?,
    val applicationStartAt: Instant?,
    val applicationDeadlineAt: Instant?,
    val resultAnnouncementAt: Instant?,
    val messages: TicketSaleInputMessages,
    val saveStatus: SaveStatus,
    val isInputChanged: Boolean,
)
