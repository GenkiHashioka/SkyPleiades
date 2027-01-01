package dev.genkichi.skypleiades.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.genkichi.skypleiades.R
import dev.genkichi.skypleiades.data.SaleMethod
import dev.genkichi.skypleiades.data.TicketSale
import dev.genkichi.skypleiades.ui.theme.SkyPleiadesTheme
import kotlinx.coroutines.launch
import java.time.ZoneId
import kotlin.time.Instant

/**
 * 受付詳細画面。アプリからは、こちらを呼び出す。
 *
 * [TicketSaleDetailViewModel] を受け取り、状態を取り出して [TicketSaleDetailScreen] に渡す。
 *
 * @param ticketSaleId 表示する受付の `id` 。
 * @param onNotFound 受付がデータベースにないときに呼び出す。
 * @param onBack 1 つ前の画面に戻るときに呼び出す。
 */
@Composable
fun TicketSaleDetailRoute(
    ticketSaleId: Long,
    onNotFound: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TicketSaleDetailViewModel = viewModel(
        factory = TicketSaleDetailViewModel.createFactory(
            ticketSaleId,
        )
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState) {
        if (uiState is TicketSaleDetailUiState.NotFound) {
            onNotFound()
        }
    }

    TicketSaleDetailScreen(
        uiState = uiState,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * 受付詳細画面を、 [uiState] のとおりに描画する。
 *
 * ViewModel を知らず、渡された状態だけを使用する。プレビューでは、状態を直接渡して、確認できる。
 */
@Composable
fun TicketSaleDetailScreen(
    uiState: TicketSaleDetailUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = "戻る"
                        )
                    }
                },
                title = { Text(text = "受付の詳細") },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        when (uiState) {
            TicketSaleDetailUiState.Loading, TicketSaleDetailUiState.NotFound -> Unit

            is TicketSaleDetailUiState.Loaded -> {
                TicketSaleDetailContent(
                    ticketSale = uiState.ticketSale,
                    modifier = Modifier.padding(innerPadding),
                    onOpenUrlClick = { url ->
                        try {
                            uriHandler.openUri(url)
                        } catch (illegalArgumentException: IllegalArgumentException) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(
                                    message = "申込ページを開けませんでした",
                                    duration = SnackbarDuration.Short,
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}

/**
 * 受付の 1 項目。見出し ([label]) の下に、値 ([value]) を描画する。
 */
@Composable
private fun DetailItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/**
 * 受付の中身。 [ticketSale] の項目を、縦に並べて描画する。
 *
 * 値が `null` の項目は「未入力」と表示する。先着の受付では、当落発表の日時を表示しない。
 *
 * @param onOpenUrlClick 「開く」をタップしたら、申込 URL を渡して呼び出す。
 */
@Composable
private fun TicketSaleDetailContent(
    ticketSale: TicketSale,
    onOpenUrlClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val zoneId = ZoneId.systemDefault()

        Column {
            Text(
                text = ticketSale.eventName,
                style = MaterialTheme.typography.headlineSmall,
            )

            Text(
                text = "${ticketSale.saleType}・${ticketSale.saleMethod.label}",
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        DetailItem(
            label = "推し",
            value = ticketSale.oshiName ?: "未入力",
        )

        DetailItem(
            label = "申込開始の日時",
            value = formatDateTime(
                instant = ticketSale.applicationStartAt,
                zoneId = zoneId,
            ),
        )

        DetailItem(
            label = "締切の日時",
            value = formatDateTime(
                instant = ticketSale.applicationDeadlineAt,
                zoneId = zoneId,
            ),
        )

        if (ticketSale.saleMethod == SaleMethod.LOTTERY) {
            DetailItem(
                label = "当落発表の日時",
                value = formatDateTime(
                    instant = ticketSale.resultAnnouncementAt,
                    zoneId = zoneId,
                ),
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            DetailItem(
                label = "申込 URL",
                value = ticketSale.applicationUrl ?: "未入力",
                modifier = Modifier.weight(1f),
            )

            if (ticketSale.applicationUrl != null) {
                TextButton(onClick = { onOpenUrlClick(ticketSale.applicationUrl) }) {
                    Text(text = "開く")
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TicketSaleDetailScreenLongTextPreview() {
    val ticketSale = TicketSale(
        id = 1,
        eventName = "SkyPleiades Production 5th Anniversary Live 2027 〜星をつなぐ夜〜 東京公演 2日目",
        saleMethod = SaleMethod.LOTTERY,
        saleType = "オフィシャルファンクラブ会員限定 最速先行受付",
        oshiName = "宝鐘マリン",
        applicationUrl = "https://ticket.example.com/events/5th-anniversary-live-2027/tokyo/day2/apply?type=fanclub",
        applicationStartAt = Instant.parse("2027-01-10T12:00:00+09:00"),
        applicationDeadlineAt = Instant.parse("2027-01-20T23:59:00+09:00"),
        resultAnnouncementAt = Instant.parse("2027-01-25T18:00:00+09:00"),
    )

    SkyPleiadesTheme {
        TicketSaleDetailScreen(
            uiState = TicketSaleDetailUiState.Loaded(ticketSale),
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TicketSaleDetailScreenNotEnteredPreview() {
    val ticketSale = TicketSale(
        id = 1,
        eventName = "〇〇 3rd Live",
        saleMethod = SaleMethod.LOTTERY,
        saleType = "ファンクラブ先行",
        oshiName = null,
        applicationUrl = null,
        applicationStartAt = null,
        applicationDeadlineAt = Instant.parse("2027-01-20T23:59:00+09:00"),
        resultAnnouncementAt = null,
    )

    SkyPleiadesTheme {
        TicketSaleDetailScreen(
            uiState = TicketSaleDetailUiState.Loaded(ticketSale),
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TicketSaleDetailScreenFirstComePreview() {
    val ticketSale = TicketSale(
        id = 1,
        eventName = "〇〇 3rd Live",
        saleMethod = SaleMethod.FIRST_COME,
        saleType = "一般",
        oshiName = "大空スバル",
        applicationUrl = "https://ticket.example.com/3rd-live",
        applicationStartAt = Instant.parse("2027-02-01T10:00:00+09:00"),
        applicationDeadlineAt = null,
        resultAnnouncementAt = null,
    )

    SkyPleiadesTheme {
        TicketSaleDetailScreen(
            uiState = TicketSaleDetailUiState.Loaded(ticketSale),
            onBack = {},
        )
    }
}
