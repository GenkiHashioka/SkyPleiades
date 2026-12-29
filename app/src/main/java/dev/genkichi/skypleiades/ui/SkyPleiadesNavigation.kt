package dev.genkichi.skypleiades.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
 * アプリの遷移導線。バックスタックを持ち、末尾のキーに対応する画面を描画する。
 *
 * 各画面にはバックスタックを渡さない。画面で起きたことを関数で受け取り、ここでバックスタックを変更する。
 */
@Composable
fun SkyPleiadesNavigation() {
    val backStack = rememberNavBackStack(TicketSaleListKey)
    NavDisplay(
        backStack = backStack,
        // 渡したリストで既定の値が置き換わるので、既定の1つ目の値も追加する。（rememberSaveableStateHolderNavEntryDecorator()）
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<TicketSaleListKey> {
                TicketSaleListRoute(onAddClick = { backStack.add(TicketSaleInputKey(null)) })
            }

            entry<TicketSaleInputKey> {
                Scaffold { innerPadding ->
                    Text(
                        text = "入力画面（仮）",
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    )
}
