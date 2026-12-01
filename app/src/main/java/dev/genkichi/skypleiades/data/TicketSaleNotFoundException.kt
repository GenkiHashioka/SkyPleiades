package dev.genkichi.skypleiades.data

/**
 * 直す、または消す受付が、データベースにないときの例外。
 *
 * メッセージは原因を調べるためのもので、画面には出さない。
 */
class TicketSaleNotFoundException(id: Long) : Exception("受付が見つからない（id = $id）")
