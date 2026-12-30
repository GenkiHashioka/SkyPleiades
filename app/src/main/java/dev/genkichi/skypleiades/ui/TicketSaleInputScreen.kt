package dev.genkichi.skypleiades.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.genkichi.skypleiades.R
import dev.genkichi.skypleiades.ui.theme.SkyPleiadesTheme


/**
 * 受付入力画面。アプリからは、こちらを呼び出す。
 *
 * [TicketSaleInputViewModel] を受け取り、状態を取り出して [TicketSaleInputScreen] に渡す。
 *
 * @param onSaved 受付を保存できたときに呼び出す。
 * @param onBack 保存せずに、 1 つ前の画面に戻るときに呼び出す。
 */
@Composable
fun TicketSaleInputRoute(
    onSaved: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TicketSaleInputViewModel = viewModel(factory = TicketSaleInputViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.saveStatus) {
        if (uiState.saveStatus == SaveStatus.SAVED) onSaved()
    }
    TicketSaleInputScreen(
        uiState = uiState,
        onSaveClick = { viewModel.save() },
        onBackClick = onBack,
        modifier = modifier,
    )
}

/**
 * 受付入力画面を、 [uiState] のとおりに描画する。
 *
 * viewModel を知らず、渡された状態だけを使用する。プレビューでは、状態を直接渡して、確認できる。
 */
@Composable
fun TicketSaleInputScreen(
    uiState: TicketSaleInputUiState,
    onSaveClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = "戻る",
                        )
                    }
                },
                title = {
                    Text(text = "受付を追加")
                },
                actions = {
                    TextButton(onClick = onSaveClick) {
                        Text(text = "保存")
                    }
                },
            )
        },
        modifier = modifier.imePadding()
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding)) {}
    }
}

@Preview(showBackground = true)
@Composable
private fun TicketSaleInputScreenEmptyPreview() {
    SkyPleiadesTheme {
        TicketSaleInputScreen(
            uiState = TicketSaleInputUiState(
                saleMethod = null,
                applicationStartAt = null,
                applicationDeadlineAt = null,
                resultAnnouncementAt = null,
                messages = TicketSaleInputMessages(),
                saveStatus = SaveStatus.EDITING,
            ),
            onSaveClick = {},
            onBackClick = {},
        )
    }
}
