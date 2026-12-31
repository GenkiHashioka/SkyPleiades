package dev.genkichi.skypleiades.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.genkichi.skypleiades.R
import dev.genkichi.skypleiades.data.SaleMethod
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
        eventNameState = viewModel.eventNameState,
        saleTypeState = viewModel.saleTypeState,
        oshiNameState = viewModel.oshiNameState,
        applicationUrlState = viewModel.applicationUrlState,
        onSaleMethodClick = viewModel::updateSaleMethod,
        onSaveClick = viewModel::save,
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
    eventNameState: TextFieldState,
    saleTypeState: TextFieldState,
    oshiNameState: TextFieldState,
    applicationUrlState: TextFieldState,
    onSaleMethodClick: (SaleMethod) -> Unit,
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
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            InputTextField(
                state = eventNameState,
                label = "イベント名",
                isRequired = true,
                message = uiState.messages.eventNameMessage,
            )

            InputTextField(
                state = saleTypeState,
                label = "受付の種類",
                isRequired = true,
                message = uiState.messages.saleTypeMessage,
            )

            SaleMethodField(
                selectedSaleMethod = uiState.saleMethod,
                message = uiState.messages.saleMethodMessage,
                onSaleMethodClick = onSaleMethodClick,
            )

            InputTextField(
                state = oshiNameState,
                label = "推し",
                isRequired = false,
                message = null,
            )

            InputTextField(
                state = applicationUrlState,
                label = "申込 URL",
                isRequired = false,
                message = null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
            )
        }
    }
}

@Composable
private fun InputLabel(
    text: String,
    isRequired: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
        )

        if (isRequired) {
            Text(
                text = "必須",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun InputTextField(
    state: TextFieldState,
    label: String,
    isRequired: Boolean,
    message: String?,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    OutlinedTextField(
        state = state,
        modifier = modifier.fillMaxWidth(),
        label = {
            InputLabel(
                text = label,
                isRequired = isRequired,
            )
        },
        labelPosition = TextFieldLabelPosition.Above(),
        lineLimits = TextFieldLineLimits.SingleLine,
        isError = message != null,
        supportingText = if (message != null) {
            { Text(text = message) }
        } else {
            null
        },
        keyboardOptions = keyboardOptions,
    )
}

@Composable
private fun SaleMethodField(
    selectedSaleMethod: SaleMethod?,
    message: String?,
    onSaleMethodClick: (SaleMethod) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        InputLabel(
            text = "受付の方式",
            isRequired = true,
        )

        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SaleMethod.entries.forEach { saleMethod ->
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = selectedSaleMethod == saleMethod,
                            role = Role.RadioButton,
                            onClick = { onSaleMethodClick(saleMethod) },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RadioButton(
                        selected = selectedSaleMethod == saleMethod,
                        onClick = null,
                    )

                    Text(
                        text = when (saleMethod) {
                            SaleMethod.LOTTERY -> "抽選"
                            SaleMethod.FIRST_COME -> "先着"
                        }
                    )
                }
            }
        }

        if (message != null) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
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
            eventNameState = TextFieldState(),
            saleTypeState = TextFieldState(),
            oshiNameState = TextFieldState(),
            applicationUrlState = TextFieldState(),
            onSaleMethodClick = {},
            onSaveClick = {},
            onBackClick = {},
        )
    }
}


@Preview(showBackground = true)
@Composable
private fun TicketSaleInputScreenMessagesPreview() {
    SkyPleiadesTheme {
        TicketSaleInputScreen(
            uiState = TicketSaleInputUiState(
                saleMethod = null,
                applicationStartAt = null,
                applicationDeadlineAt = null,
                resultAnnouncementAt = null,
                messages = TicketSaleInputMessages(
                    eventNameMessage = "イベント名を入れてください",
                    saleTypeMessage = "受付の種類を入れてください",
                    saleMethodMessage = "受付の方式を選んでください",
                ),
                saveStatus = SaveStatus.EDITING,
            ),
            eventNameState = TextFieldState(),
            saleTypeState = TextFieldState(),
            oshiNameState = TextFieldState(),
            applicationUrlState = TextFieldState(),
            onSaleMethodClick = {},
            onSaveClick = {},
            onBackClick = {},
        )
    }
}
