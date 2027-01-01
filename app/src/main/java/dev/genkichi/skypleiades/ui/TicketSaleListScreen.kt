package dev.genkichi.skypleiades.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.genkichi.skypleiades.data.SaleMethod
import dev.genkichi.skypleiades.data.TicketSale
import dev.genkichi.skypleiades.data.cutoffAt
import dev.genkichi.skypleiades.ui.theme.SkyPleiadesTheme
import java.time.ZoneId
import kotlin.time.Instant

/**
 * 受付一覧画面。アプリからは、こちらを呼び出す。
 *
 * [TicketSaleListViewModel]を受け取り、状態を取り出して[TicketSaleListScreen]に渡す。
 *
 * @param onTicketSaleClick 受付を押したら、その受付の `id` を渡して呼び出す。
 * @param onAddClick 追加のボタンを押したときに呼び出す。
 */
@Composable
fun TicketSaleListRoute(
    onTicketSaleClick: (Long) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TicketSaleListViewModel = viewModel(factory = TicketSaleListViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TicketSaleListScreen(
        uiState = uiState,
        onTicketSaleClick = onTicketSaleClick,
        onAddClick = onAddClick,
        modifier = modifier,
    )
}

/**
 * 受付一覧画面を、[uiState]のとおりに描画する。
 *
 * ViewModel を知らず、渡された状態だけを使用する。プレビューでは、状態を直接渡して、確認できる。
 */
@Composable
fun TicketSaleListScreen(
    uiState: TicketSaleListUiState,
    onTicketSaleClick: (Long) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onAddClick) {
                Text("受付を追加")
            }
        },
    ) { innerPadding ->
        when (uiState) {
            // Loadingは一瞬で終わる想定なので、何も表示しない。
            TicketSaleListUiState.Loading -> Unit

            is TicketSaleListUiState.Loaded -> {
                TicketSaleList(
                    upcomingTicketSales = uiState.upcomingTicketSales,
                    endedTicketSales = uiState.endedTicketSales,
                    onTicketSaleClick = onTicketSaleClick,
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}

/**
 * 受付の一覧。 [upcomingTicketSales] の下に、 [endedTicketSales] を「終わった受付」としてまとめて描画する。
 *
 * 並び替えはせず、渡された順のまま描画する。両方が 0 件の場合は、受付がないことを知らせる文言を描画する。
 */
@Composable
private fun TicketSaleList(
    upcomingTicketSales: List<TicketSale>,
    endedTicketSales: List<TicketSale>,
    onTicketSaleClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (upcomingTicketSales.isEmpty()
        && endedTicketSales.isEmpty()
    ) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text("登録した受付はありません")
        }
    } else {
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(bottom = 88.dp),
        ) {
            if (upcomingTicketSales.isEmpty()) {
                item {
                    Text("今より先の受付はありません")
                }
            } else {
                items(
                    items = upcomingTicketSales,
                    key = { it.id },
                ) { upcomingTicketSale ->
                    TicketSaleRow(
                        ticketSale = upcomingTicketSale,
                        onClick = { onTicketSaleClick(upcomingTicketSale.id) },
                    )
                }
            }

            if (endedTicketSales.isNotEmpty()) {
                item {
                    Text("終わった受付")
                }
                items(
                    items = endedTicketSales,
                    key = { it.id },
                ) { endedTicketSale ->
                    TicketSaleRow(
                        ticketSale = endedTicketSale,
                        onClick = { onTicketSaleClick(endedTicketSale.id) }
                    )
                }
            }
        }
    }
}

/**
 * 受付一覧画面の 1 行。[ticketSale] の 1 件分を描画する。
 *
 * 今より先の受付と、終わった受付の両方で使用する。
 */
@Composable
private fun TicketSaleRow(
    ticketSale: TicketSale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Text(text = ticketSale.eventName)

        if (ticketSale.oshiName != null) {
            Text(text = ticketSale.oshiName)
        }

        val saleMethodLabel = ticketSale.saleMethod.label

        Text(text = "${ticketSale.saleType}・$saleMethodLabel")

        val cutoffLabel = when (ticketSale.saleMethod) {
            SaleMethod.LOTTERY -> "締切"
            SaleMethod.FIRST_COME -> "申込開始"
        }
        val displayCutoffAt = formatDateTime(
            instant = ticketSale.cutoffAt,
            zoneId = ZoneId.systemDefault(),
        )
        Text(text = "$cutoffLabel $displayCutoffAt")
    }
}

/**
 * プレビュー用の [TicketSale] を生成する。
 */
private fun createPreviewTicketSale(
    id: Long,
    eventName: String,
    saleMethod: SaleMethod,
    saleType: String = "一般",
    oshiName: String? = null,
    applicationStartAt: Instant? = null,
    applicationDeadlineAt: Instant? = null,
): TicketSale {
    return TicketSale(
        id = id,
        eventName = eventName,
        saleMethod = saleMethod,
        saleType = saleType,
        oshiName = oshiName,
        applicationUrl = null,
        applicationStartAt = applicationStartAt,
        applicationDeadlineAt = applicationDeadlineAt,
        resultAnnouncementAt = null,
    )
}

@Preview(showBackground = true)
@Composable
private fun TicketSaleListScreenEmptyPreview() {
    SkyPleiadesTheme {
        TicketSaleListScreen(
            uiState = TicketSaleListUiState.Loaded(
                upcomingTicketSales = emptyList(),
                endedTicketSales = emptyList(),
            ),
            onTicketSaleClick = {},
            onAddClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TicketSaleListScreenUpcomingTicketSalesEmptyPreview() {
    SkyPleiadesTheme {
        val endedTicketSale1 = createPreviewTicketSale(
            id = 1,
            eventName = "イベント1",
            saleMethod = SaleMethod.FIRST_COME,
            oshiName = "大空スバル",
            applicationStartAt = Instant.parse("2026-01-03T12:00:00Z"),
        )
        val endedTicketSale2 = createPreviewTicketSale(
            id = 2,
            eventName = "イベント2",
            saleMethod = SaleMethod.FIRST_COME,
            oshiName = "宝鐘マリン",
            applicationStartAt = Instant.parse("2026-01-02T12:00:00Z"),
        )
        val endedTicketSale3 = createPreviewTicketSale(
            id = 3,
            eventName = "イベント3",
            saleMethod = SaleMethod.FIRST_COME,
            oshiName = "白上フブキ",
            applicationStartAt = Instant.parse("2026-01-01T12:00:00Z"),
        )

        TicketSaleListScreen(
            uiState = TicketSaleListUiState.Loaded(
                upcomingTicketSales = emptyList(),
                endedTicketSales = listOf(endedTicketSale1, endedTicketSale2, endedTicketSale3),
            ),
            onTicketSaleClick = {},
            onAddClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TicketSaleListScreenUpcomingAndEndedPreview() {
    SkyPleiadesTheme {
        val upcomingTicketSale1 = createPreviewTicketSale(
            id = 1,
            eventName = "イベント1",
            saleMethod = SaleMethod.LOTTERY,
            saleType = "オフィシャルファンクラブ会員限定 最速先行受付",
            oshiName = "ネリッサ・レイヴンクロフト",
            applicationDeadlineAt = Instant.parse("2027-01-20T14:59:00Z"),
        )
        val upcomingTicketSale2 = createPreviewTicketSale(
            id = 2,
            eventName = "イベント2",
            saleMethod = SaleMethod.FIRST_COME,
            saleType = "先行販売",
            applicationStartAt = Instant.parse("2027-02-01T03:00:00Z"),
        )
        val upcomingTicketSale3 = createPreviewTicketSale(
            id = 3,
            eventName = "イベント3",
            saleMethod = SaleMethod.LOTTERY,
            oshiName = "大空スバル",
            applicationDeadlineAt = null,
        )
        val endedTicketSale1 = createPreviewTicketSale(
            id = 4,
            eventName = "イベント4",
            saleMethod = SaleMethod.FIRST_COME,
            oshiName = "白上フブキ",
            applicationStartAt = Instant.parse("2026-01-01T12:00:00Z"),
        )

        TicketSaleListScreen(
            uiState = TicketSaleListUiState.Loaded(
                upcomingTicketSales = listOf(
                    upcomingTicketSale1,
                    upcomingTicketSale2,
                    upcomingTicketSale3
                ),
                endedTicketSales = listOf(endedTicketSale1),
            ),
            onTicketSaleClick = {},
            onAddClick = {},
        )
    }
}
