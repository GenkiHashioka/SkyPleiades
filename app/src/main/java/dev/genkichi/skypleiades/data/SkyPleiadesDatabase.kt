package dev.genkichi.skypleiades.data

import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase

/**
 * アプリのデータベース。
 *
 * アプリの中に 1 つだけ作る。作るのは [AppContainer] だけにし、
 * ファイルの名前とドライバーは、そこで決める。
 *
 * 表の形を変えるときは、`version` を 1 つ上げ、古い形から新しい形へ移す手順
 * （マイグレーション）を用意する。上げ忘れると、アプリを起動したときに Room が止まる。
 */
@Database(
    entities = [TicketSale::class],
    version = 1,
)
@ColumnTypeConverters(InstantConverter::class)
abstract class SkyPleiadesDatabase : RoomDatabase() {
    abstract fun ticketSaleDao(): TicketSaleDao
}
