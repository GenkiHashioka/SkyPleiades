package dev.genkichi.skypleiades.ui

import dev.genkichi.skypleiades.data.SaleMethod
import dev.genkichi.skypleiades.data.TicketSale
import java.io.Serializable
import kotlin.time.Instant

/**
 * 入力の写し。
 *
 * 書きかけの値も表す。文字の項目は空なら `""` 、方式と日時は未選択なら `null` 。
 * `SavedStateHandle` に預けられるように、 [Serializable] を実装する。
 */
data class TicketSaleInput(
    val eventName: String,
    val saleType: String,
    val oshiName: String,
    val applicationUrl: String,
    val saleMethod: SaleMethod?,
    val applicationStartAt: Instant?,
    val applicationDeadlineAt: Instant?,
    val resultAnnouncementAt: Instant?,
) : Serializable

/**
 * 項目ごとのメッセージ。決まりを満たしている項目は `null` 。
 *
 * 全て既定の値の `TicketSaleInputMessages()` は、メッセージが 1 つもないことを表現する。
 */
data class TicketSaleInputMessages(
    val eventNameMessage: String? = null,
    val saleTypeMessage: String? = null,
    val saleMethodMessage: String? = null,
    val applicationStartAtMessage: String? = null,
    val applicationDeadlineAtMessage: String? = null,
    val resultAnnouncementAtMessage: String? = null,
)

/**
 * [input] が入力の決まりを満たしているかをチェックし、項目ごとのメッセージを返却する。
 *
 * 必須の日時は、受付の方式で変わる。先着では、当落発表の日時をチェックしない。
 */
fun validateTicketSaleInput(input: TicketSaleInput): TicketSaleInputMessages {
    val eventNameMessage = if (input.eventName.isBlank()) "イベント名を入れてください" else null
    val saleTypeMessage = if (input.saleType.isBlank()) "受付の種類を入れてください" else null
    val saleMethodMessage = if (input.saleMethod == null) "受付の方式を選んでください" else null
    val applicationStartAtMessage =
        if (input.saleMethod == SaleMethod.FIRST_COME &&
            input.applicationStartAt == null
        ) "先着では、申込開始の日時が必要です" else null

    val applicationDeadlineAtMessage = when {
        input.saleMethod == SaleMethod.LOTTERY &&
                input.applicationDeadlineAt == null -> "抽選では、締切の日時が必要です"

        input.applicationStartAt != null &&
                input.applicationDeadlineAt != null &&
                input.applicationStartAt >= input.applicationDeadlineAt -> "締切の日時は、申込開始の日時より後にしてください"

        else -> null
    }

    val resultAnnouncementAtMessage =
        if (input.saleMethod != SaleMethod.FIRST_COME &&
            input.applicationDeadlineAt != null &&
            input.resultAnnouncementAt != null &&
            input.applicationDeadlineAt >= input.resultAnnouncementAt
        ) "当落発表の日時は、締切の日時より後にしてください" else null

    return TicketSaleInputMessages(
        eventNameMessage = eventNameMessage,
        saleTypeMessage = saleTypeMessage,
        saleMethodMessage = saleMethodMessage,
        applicationStartAtMessage = applicationStartAtMessage,
        applicationDeadlineAtMessage = applicationDeadlineAtMessage,
        resultAnnouncementAtMessage = resultAnnouncementAtMessage,
    )
}

/**
 * 入力の写しを、保存する受付に変換する。
 *
 * 文字は前後の空白を除く。推しと申込 URL は、空になったら `null` にする。
 * 先着では、当落発表の日時を `null` にする。
 *
 * [validateTicketSaleInput] で、決まりをすべて満たしていることを確かめてから呼び出す。
 *
 * @param id 編集の場合は、直す受付の `id` を渡す。登録の場合は省略する。`id` は `0` になり、保存するときにデータベースが振る。
 * @throws IllegalArgumentException 受付の方式が `null` のとき。（[validateTicketSaleInput] 処理後に呼び出されるため、nullにはならない想定。）
 */
fun TicketSaleInput.toTicketSale(id: Long = 0L): TicketSale = TicketSale(
    id = id,
    eventName = eventName.trim(),
    saleMethod = requireNotNull(saleMethod),
    saleType = saleType.trim(),
    oshiName = oshiName.trim().ifEmpty { null },
    applicationUrl = applicationUrl.trim().ifEmpty { null },
    applicationStartAt = applicationStartAt,
    applicationDeadlineAt = applicationDeadlineAt,
    resultAnnouncementAt = if (saleMethod == SaleMethod.FIRST_COME) null else resultAnnouncementAt,
)

/**
 * 受付を、入力の写しに変換する。
 *
 * 推しと申込 URL は、 `null` なら `""` にする。日時は `null` のまま渡す。
 */
fun TicketSale.toTicketSaleInput(): TicketSaleInput = TicketSaleInput(
    eventName = eventName,
    saleType = saleType,
    oshiName = oshiName ?: "",
    applicationUrl = applicationUrl ?: "",
    saleMethod = saleMethod,
    applicationStartAt = applicationStartAt,
    applicationDeadlineAt = applicationDeadlineAt,
    resultAnnouncementAt = resultAnnouncementAt,
)
