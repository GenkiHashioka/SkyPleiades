package dev.genkichi.skypleiades.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable

/** 一覧画面を表すキー。 */
@Serializable
data object TicketSaleListKey : NavKey

/**
 * 入力画面を表すキー。
 *
 * [ticketSaleId] は、編集の場合は受付の `id` 、登録の場合は `null` を渡す。
 */
@Serializable
data class TicketSaleInputKey(val ticketSaleId: Long?) : NavKey

/**
 * 詳細画面を表すキー。
 *
 * [ticketSaleId] は、表示する受付の `id` を渡す。
 */
@Serializable
data class TicketSaleDetailKey(val ticketSaleId: Long) : NavKey

/**
 * アプリの遷移導線。バックスタックを持ち、末尾のキーに対応する画面を描画する。
 *
 * 各画面にはバックスタックを渡さない。画面で起きたことを関数で受け取り、ここでバックスタックを変更する。
 */
@Composable
fun SkyPleiadesNavigation() {
    val backStack = rememberNavBackStack(TicketSaleListKey)

    /** 1 つ前の画面に戻る。最後の 1 つは消さず、バックスタックを空にしない */
    fun navigateBack() {
        if (backStack.size > 1) {
            backStack.removeLastOrNull()
        }
    }

    /** 一覧画面に戻る。先頭の一覧画面のキーだけを残し、ほかをすべて消す */
    fun navigateToList() {
        while (backStack.size > 1) {
            backStack.removeLastOrNull()
        }
    }

    NavDisplay(
        backStack = backStack,
        // 渡したリストで既定の値が置き換わるので、既定の1つ目の値も追加する。（rememberSaveableStateHolderNavEntryDecorator()）
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<TicketSaleListKey> {
                TicketSaleListRoute(
                    onTicketSaleClick = { id ->
                        backStack.add(TicketSaleDetailKey(ticketSaleId = id))
                    },
                    onAddClick = { backStack.add(TicketSaleInputKey(ticketSaleId = null)) },
                )
            }

            entry<TicketSaleInputKey> { key ->
                TicketSaleInputRoute(
                    ticketSaleId = key.ticketSaleId,
                    onSaved = {
                        navigateBack()
                    },
                    onBack = {
                        navigateBack()
                    },
                )
            }

            entry<TicketSaleDetailKey> { key ->
                TicketSaleDetailRoute(
                    ticketSaleId = key.ticketSaleId,
                    onNotFound = { navigateToList() },
                    onBack = { navigateBack() },
                )
            }
        }
    )
}
