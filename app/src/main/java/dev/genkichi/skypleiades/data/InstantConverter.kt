package dev.genkichi.skypleiades.data

import androidx.room3.ColumnTypeConverter
import kotlin.time.Instant

/**
 * 日時（[Instant]）と、データベースに保存する数値を変換する、Room の型の変換係。
 *
 * 日時は、1970-01-01T00:00:00Z（UTC）からの経過ミリ秒として保存する。
 * ミリ秒より細かい部分（マイクロ秒、ナノ秒）は、保存するときに切り捨てられる。
 */
class InstantConverter {
    @ColumnTypeConverter
    fun toEpochMilliseconds(instant: Instant?): Long? =
        instant?.toEpochMilliseconds()

    @ColumnTypeConverter
    fun toInstant(epochMilliseconds: Long?): Instant? =
        epochMilliseconds?.let(Instant::fromEpochMilliseconds)
}
