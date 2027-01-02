package dev.genkichi.skypleiades.ui

import dev.genkichi.skypleiades.data.SaleMethod
import kotlin.time.Instant

/** 入力画面の段階。 */
enum class InputStatus {
    /** 読み込み中。編集で、保存済みの値をまだ読み終わっていない。 */
    LOADING,

    /** 入力中。まだ保存していない。 */
    EDITING,

    /** 保存中。 */
    SAVING,

    /** 保存失敗。メッセージをまだ出し終えていない。 */
    FAILED,

    /** 保存済み。 */
    SAVED,

    /** 直す受付がデータベースにない。 */
    NOT_FOUND,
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
    val inputStatus: InputStatus,
    val isInputChanged: Boolean,
)
