package dev.genkichi.skypleiades.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.genkichi.skypleiades.data.SaleMethod
import dev.genkichi.skypleiades.data.TicketSale
import dev.genkichi.skypleiades.data.cutoffAt
import dev.genkichi.skypleiades.ui.theme.SkyPleiadesTheme
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.time.Instant
import kotlin.time.toJavaInstant

/** 表示する日時の形式。 */
private val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

/**
 * 受付一覧画面。アプリからは、こちらを呼び出す。
 *
 * [TicketSaleListViewModel]を受け取り、状態を取り出して[TicketSaleListScreen]に渡す。
 */
@Composable
fun TicketSaleListRoute(
    modifier: Modifier = Modifier,
    viewModel: TicketSaleListViewModel = viewModel(factory = TicketSaleListViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TicketSaleListScreen(
        uiState = uiState,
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
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        // Loadingは一瞬で終わる想定なので、何も表示しない。
        TicketSaleListUiState.Loading -> Unit

        is TicketSaleListUiState.Loaded -> {
            if (uiState.upcomingTicketSales.isEmpty()
                && uiState.endedTicketSales.isEmpty()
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
                ) {
                    if (uiState.upcomingTicketSales.isEmpty()) {
                        item {
                            Text("今より先の受付はありません")
                        }
                    } else {
                        items(
                            items = uiState.upcomingTicketSales,
                            key = { it.id },
                        ) { upcomingTicketSale ->
                            TicketSaleRow(ticketSale = upcomingTicketSale)
                        }
                    }

                    if (uiState.endedTicketSales.isNotEmpty()) {
                        item {
                            Text("終わった受付")
                        }
                        items(
                            items = uiState.endedTicketSales,
                            key = { it.id },
                        ) { endedTicketSale ->
                            TicketSaleRow(ticketSale = endedTicketSale)
                        }
                    }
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
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(text = ticketSale.eventName)

        val saleMethodLabel = when (ticketSale.saleMethod) {
            SaleMethod.LOTTERY -> "抽選"
            SaleMethod.FIRST_COME -> "先着"
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(text = "${ticketSale.saleType}・$saleMethodLabel")
            Spacer(Modifier.weight(1f))
            if (ticketSale.oshiName != null) {
                Text(text = ticketSale.oshiName)
            }
        }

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
 * [instant] を、 [zoneId] の地域で見た日時の文字列にして返却する。
 *
 * 例 : `2027-01-20 23:59`。 [instant] が `null` の場合は「未入力」を返却する。
 */
private fun formatDateTime(instant: Instant?, zoneId: ZoneId): String {
    if (instant == null) {
        return "未入力"
    }
    return dateTimeFormatter.format(instant.toJavaInstant().atZone(zoneId))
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
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TicketSaleListScreenUpcomingTicketSalesEmptyPreview() {
    SkyPleiadesTheme {
        val endedTicketSale1 = TicketSale(
            id = 1,
            eventName = "イベント1",
            saleMethod = SaleMethod.FIRST_COME,
            saleType = "一般",
            oshiName = "大空スバル",
            applicationUrl = "https://example.com",
            applicationStartAt = Instant.parse("2026-01-01T12:00:00Z"),
            applicationDeadlineAt = Instant.parse("2026-01-01T12:00:00Z"),
            resultAnnouncementAt = Instant.parse("2026-01-01T12:00:00Z"),
        )
        val endedTicketSale2 = TicketSale(
            id = 2,
            eventName = "イベント2",
            saleMethod = SaleMethod.FIRST_COME,
            saleType = "一般",
            oshiName = "宝鐘マリン",
            applicationUrl = "https://example.com",
            applicationStartAt = Instant.parse("2026-01-01T12:00:00Z"),
            applicationDeadlineAt = Instant.parse("2026-01-01T12:00:00Z"),
            resultAnnouncementAt = Instant.parse("2026-01-01T12:00:00Z"),
        )
        val endedTicketSale3 = TicketSale(
            id = 3,
            eventName = "イベント3",
            saleMethod = SaleMethod.FIRST_COME,
            saleType = "一般",
            oshiName = "白上フブキ",
            applicationUrl = "https://example.com",
            applicationStartAt = Instant.parse("2026-01-01T12:00:00Z"),
            applicationDeadlineAt = Instant.parse("2026-01-01T12:00:00Z"),
            resultAnnouncementAt = Instant.parse("2026-01-01T12:00:00Z"),
        )

        TicketSaleListScreen(
            uiState = TicketSaleListUiState.Loaded(
                upcomingTicketSales = emptyList(),
                endedTicketSales = listOf(endedTicketSale1, endedTicketSale2, endedTicketSale3),
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TicketSaleListScreenUpcomingAndEndedPreview() {
    SkyPleiadesTheme {
        val upcomingTicketSale1 = TicketSale(
            id = 1,
            eventName = "イベント1",
            saleMethod = SaleMethod.FIRST_COME,
            saleType = "一般",
            oshiName = "大空スバル",
            applicationUrl = "https://example.com",
            applicationStartAt = Instant.parse("2026-01-01T12:00:00Z"),
            applicationDeadlineAt = Instant.parse("2026-01-01T12:00:00Z"),
            resultAnnouncementAt = Instant.parse("2026-01-01T12:00:00Z"),
        )
        val upcomingTicketSale2 = TicketSale(
            id = 2,
            eventName = "イベント2",
            saleMethod = SaleMethod.FIRST_COME,
            saleType = "一般",
            oshiName = "宝鐘マリン",
            applicationUrl = "https://example.com",
            applicationStartAt = Instant.parse("2026-01-01T12:00:00Z"),
            applicationDeadlineAt = Instant.parse("2026-01-01T12:00:00Z"),
            resultAnnouncementAt = Instant.parse("2026-01-01T12:00:00Z"),
        )
        val endedTicketSale1 = TicketSale(
            id = 3,
            eventName = "イベント3",
            saleMethod = SaleMethod.FIRST_COME,
            saleType = "一般",
            oshiName = "白上フブキ",
            applicationUrl = "https://example.com",
            applicationStartAt = Instant.parse("2026-01-01T12:00:00Z"),
            applicationDeadlineAt = Instant.parse("2026-01-01T12:00:00Z"),
            resultAnnouncementAt = Instant.parse("2026-01-01T12:00:00Z"),
        )
        val endedTicketSale2 = TicketSale(
            id = 4,
            eventName = "イベント4",
            saleMethod = SaleMethod.FIRST_COME,
            saleType = "一般",
            oshiName = "白上フブキ",
            applicationUrl = "https://example.com",
            applicationStartAt = Instant.parse("2026-01-01T12:00:00Z"),
            applicationDeadlineAt = Instant.parse("2026-01-01T12:00:00Z"),
            resultAnnouncementAt = Instant.parse("2026-01-01T12:00:00Z"),
        )

        TicketSaleListScreen(
            uiState = TicketSaleListUiState.Loaded(
                upcomingTicketSales = listOf(upcomingTicketSale1, upcomingTicketSale2),
                endedTicketSales = listOf(endedTicketSale1, endedTicketSale2),
            )
        )
    }
}
