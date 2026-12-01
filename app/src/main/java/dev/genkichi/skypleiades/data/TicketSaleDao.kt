package dev.genkichi.skypleiades.data

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

/**
 * 受付の表（`ticket_sales`）を読み書きする窓口。
 */
@Dao
interface TicketSaleDao {
    /** すべての受付を、並べ替えずに返す。表が変わるたびに、新しい一覧を流す。 */
    @Query("SELECT * FROM ticket_sales")
    fun observeAll(): Flow<List<TicketSale>>

    /** [id] の受付を返す。表が変わるたびに、新しい値を流す。ないときは `null` を流す。 */
    @Query("SELECT * FROM ticket_sales WHERE id = :id")
    fun observeById(id: Long): Flow<TicketSale?>

    /** [id] の受付を 1 回だけ読む。ないときは `null` を返す。 */
    @Query("SELECT * FROM ticket_sales WHERE id = :id")
    suspend fun getById(id: Long): TicketSale?

    /** 受付を追加し、振られた `id` を返す。 */
    @Insert
    suspend fun insert(ticketSale: TicketSale): Long

    /** [ticketSale] の `id` に当たる受付を直し、直した行の数を返す。当たる受付がなければ `0` を返す。 */
    @Update
    suspend fun update(ticketSale: TicketSale): Int

    /** [ticketSale] の `id` に当たる受付を消し、消した行の数を返す。当たる受付がなければ `0` を返す。 */
    @Delete
    suspend fun delete(ticketSale: TicketSale): Int
}
