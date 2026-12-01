package dev.genkichi.skypleiades

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import dev.genkichi.skypleiades.data.SkyPleiadesDatabase
import dev.genkichi.skypleiades.data.TicketSaleRepository

/**
 * 部品の置き場。データベースと Repository を作り、持つ。
 *
 * どの部品も、初めて使われたときに 1 回だけ作る。
 * データベースは外から使えないようにし、Repository だけを使えるようにする。
 */
class AppContainer(applicationContext: Context) {
    private val database: SkyPleiadesDatabase by lazy {
        Room.databaseBuilder<SkyPleiadesDatabase>(
            context = applicationContext,
            name = "skypleiades.db",
        )
            .setDriver(AndroidSQLiteDriver())
            .build()
    }

    val ticketSaleRepository: TicketSaleRepository by lazy {
        TicketSaleRepository(database.ticketSaleDao())
    }
}
