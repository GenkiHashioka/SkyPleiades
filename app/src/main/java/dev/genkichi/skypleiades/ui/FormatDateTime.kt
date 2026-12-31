package dev.genkichi.skypleiades.ui

import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.time.Instant
import kotlin.time.toJavaInstant

/** 表示する日時の形式。 */
private val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

/**
 * [instant] を、 [zoneId] の地域で見た日時の文字列にして返却する。
 *
 * 例 : `2027-01-20 23:59`。 [instant] が `null` の場合は「未入力」を返却する。
 */
internal fun formatDateTime(instant: Instant?, zoneId: ZoneId): String {
    if (instant == null) {
        return "未入力"
    }
    return dateTimeFormatter.format(instant.toJavaInstant().atZone(zoneId))
}
