package dev.genkichi.skypleiades.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import kotlin.time.Instant

/**
 * 受付。チケットの申込の1回分。
 * 同じイベントでも、ファンクラブ先行と一般は別の受付として扱う。
 */
@Entity(tableName = "ticket_sales")
data class TicketSale(
    /** 受付ID */
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /** イベント名 */
    @ColumnInfo(name = "event_name")
    val eventName: String,

    /** 受付の方式 */
    @ColumnInfo(name = "sale_method")
    val saleMethod: SaleMethod,

    /** 受付の種類 */
    @ColumnInfo(name = "sale_type")
    val saleType: String,

    /** 推し */
    @ColumnInfo(name = "oshi_name")
    val oshiName: String?,

    /** 申込URL */
    @ColumnInfo(name = "application_url")
    val applicationUrl: String?,

    /** 申込開始の日時 */
    @ColumnInfo(name = "application_start_at")
    val applicationStartAt: Instant?,

    /** 締切の日時 */
    @ColumnInfo(name = "application_deadline_at")
    val applicationDeadlineAt: Instant?,

    /** 当落発表の日時 */
    @ColumnInfo(name = "result_announcement_at")
    val resultAnnouncementAt: Instant?,
)

/**
 * 逃すと終わる時点。抽選では締切の日時、先着では申込開始の日時を返却する。
 *
 * 入力の画面で確かめているので、普通は `null` にならない。
 * それでも `null` の時の扱いは、使用する側で決定する。
 */
val TicketSale.cutoffAt: Instant?
    get() = when (saleMethod) {
        SaleMethod.LOTTERY -> applicationDeadlineAt
        SaleMethod.FIRST_COME -> applicationStartAt
    }
