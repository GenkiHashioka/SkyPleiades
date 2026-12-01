package dev.genkichi.skypleiades.data

import kotlinx.coroutines.flow.Flow

/**
 * 受付のデータの入口。画面の層は、このクラスだけを通して受付を読み書きする。
 *
 * データベースの例外は捕まえず、呼び出した側にそのまま届ける。
 */
class TicketSaleRepository(private val ticketSaleDao: TicketSaleDao) {
    /** すべての受付を、並べ替えずに返す。表が変わるたびに、新しい一覧を流す。 */
    fun observeAll(): Flow<List<TicketSale>> = ticketSaleDao.observeAll()

    /** [id] の受付を返す。表が変わるたびに、新しい値を流す。ないときは `null` を流す。 */
    fun observeById(id: Long): Flow<TicketSale?> = ticketSaleDao.observeById(id)

    /** [id] の受付を 1 回だけ読む。ないときは `null` を返す。 */
    suspend fun getById(id: Long): TicketSale? = ticketSaleDao.getById(id)

    /** 受付を追加し、振られた `id` を返す。 */
    suspend fun insert(ticketSale: TicketSale): Long = ticketSaleDao.insert(ticketSale)

    /**
     * [ticketSale] の `id` に当たる受付を直す。
     *
     * @throws TicketSaleNotFoundException 当たる受付がないとき
     */
    suspend fun update(ticketSale: TicketSale) {
        val updatedRowCount = ticketSaleDao.update(ticketSale)
        if (updatedRowCount == 0) {
            throw TicketSaleNotFoundException(ticketSale.id)
        }
    }

    /**
     * [ticketSale] の `id` に当たる受付を消す。
     *
     * @throws TicketSaleNotFoundException 当たる受付がないとき
     */
    suspend fun delete(ticketSale: TicketSale) {
        val deletedRowCount = ticketSaleDao.delete(ticketSale)
        if (deletedRowCount == 0) {
            throw TicketSaleNotFoundException(ticketSale.id)
        }
    }
}
