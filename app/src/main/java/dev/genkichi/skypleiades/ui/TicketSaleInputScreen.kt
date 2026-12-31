package dev.genkichi.skypleiades.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.getSelectedDate
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinInstant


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
        onApplicationStartAtChange = viewModel::updateApplicationStartAt,
        onApplicationDeadlineAtChange = viewModel::updateApplicationDeadlineAt,
        onResultAnnouncementAtChange = viewModel::updateResultAnnouncementAt,
        onSaveClick = viewModel::save,
        onSaveFailureShown = viewModel::clearSaveFailure,
        onBack = onBack,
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
    onApplicationStartAtChange: (Instant?) -> Unit,
    onApplicationDeadlineAtChange: (Instant?) -> Unit,
    onResultAnnouncementAtChange: (Instant?) -> Unit,
    onSaveClick: () -> Unit,
    onSaveFailureShown: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var isDiscardDialogOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.saveStatus) {
        if (uiState.saveStatus == SaveStatus.FAILED) {
            snackbarHostState.showSnackbar(
                message = "保存できませんでした。もう一度お試しください",
                duration = SnackbarDuration.Short,
            )
            onSaveFailureShown()
        }
    }

    BackHandler(enabled = uiState.isInputChanged) {
        isDiscardDialogOpen = true
    }

    if (isDiscardDialogOpen) {
        DiscardInputDialog(
            onConfirm = {
                isDiscardDialogOpen = false
                onBack()
            },
            onDismiss = {
                isDiscardDialogOpen = false
            },
        )
    }

    Scaffold(
        modifier = modifier.imePadding(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = {
                        if (uiState.isInputChanged) {
                            isDiscardDialogOpen = true
                        } else {
                            onBack()
                        }
                    }) {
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
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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

            DateTimeField(
                value = uiState.applicationStartAt,
                label = "申込開始の日時",
                isRequired = uiState.saleMethod == SaleMethod.FIRST_COME,
                message = uiState.messages.applicationStartAtMessage,
                onValueChange = onApplicationStartAtChange,
            )

            DateTimeField(
                value = uiState.applicationDeadlineAt,
                label = "締切の日時",
                isRequired = uiState.saleMethod == SaleMethod.LOTTERY,
                message = uiState.messages.applicationDeadlineAtMessage,
                onValueChange = onApplicationDeadlineAtChange,
            )

            if (uiState.saleMethod != SaleMethod.FIRST_COME) {
                DateTimeField(
                    value = uiState.resultAnnouncementAt,
                    label = "当落発表の日時",
                    isRequired = false,
                    message = uiState.messages.resultAnnouncementAtMessage,
                    onValueChange = onResultAnnouncementAtChange,
                )
            }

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

/**
 * 入力欄の見出し。 [isRequired] が `true` の場合は、右に「必須」を表示する。
 *
 * [color] は見出しだけに使用し、「必須」の色は変えない。
 * 指定しない場合は、置いた場所の色になる。 `OutlinedTextField` の `label` では、入力中やエラーの色に自動で変わる。
 */
@Composable
private fun InputLabel(
    text: String,
    isRequired: Boolean,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = color,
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

/**
 * 文字の入力欄。見出し、 1 行の欄、メッセージを描画する。
 *
 * [message] が `null` でない場合は、欄をエラーの色にして、下に [message] を出す。
 */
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

/**
 * 受付の方式の入力欄。見出し、抽選と先着のラジオボタン、メッセージを描画する。
 *
 * 選んだ方式は持たず、押された方式を [onSaleMethodClick] で伝える。印は [selectedSaleMethod] に付ける。
 */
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
            modifier = Modifier.padding(start = 4.dp),
            color = if (message == null) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.error
            }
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
                modifier = Modifier.padding(start = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/**
 * 日時の入力欄。見出し、枠、メッセージを描画する。
 *
 * [value] が `null` の場合は「選ぶ」を、 `null` でない場合は端末のタイムゾーンで見た日時と「×」を枠の中に出す。
 *
 * @param onValueChange 日時が決まったら、その日時を渡して呼び出す。「×」を押したら、 `null` を渡して呼び出す。
 */
@Composable
private fun DateTimeField(
    value: Instant?,
    label: String,
    isRequired: Boolean,
    message: String?,
    onValueChange: (Instant?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isDialogOpen by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier) {
        InputLabel(
            text = label,
            isRequired = isRequired,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
            color = if (message == null) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.error
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(OutlinedTextFieldDefaults.shape)
                .border(
                    width = 1.dp,
                    color = if (message == null) {
                        MaterialTheme.colorScheme.outline
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    shape = OutlinedTextFieldDefaults.shape
                )
                .clickable(
                    onClick = { isDialogOpen = true },
                    role = Role.Button,
                    onClickLabel = "${label}を選ぶ"
                )
                .padding(start = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (value != null) {
                Text(
                    text = formatDateTime(
                        instant = value,
                        zoneId = ZoneId.systemDefault(),
                    ),
                    modifier = Modifier.weight(1f),
                )

                IconButton(onClick = { onValueChange(null) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = "${label}を空にする",
                    )
                }
            } else {
                Text(
                    text = "選ぶ",
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (message != null) {
            Text(
                text = message,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    if (isDialogOpen) {
        DateTimePickerDialog(
            initialValue = value,
            onConfirm = { input ->
                onValueChange(input)
                isDialogOpen = false
            },
            onDismiss = { isDialogOpen = false }
        )
    }
}

/**
 * 日付、時刻の順に並ぶダイアログ。両方が決まったら、端末のタイムゾーンの日時として [onConfirm] に渡す。
 *
 * [initialValue] が `null` の場合は、今日の 0:00 から始める。
 * 途中で閉じた場合は [onDismiss] だけを呼び出し、選びかけの日付は残さない。
 */
@Composable
private fun DateTimePickerDialog(
    initialValue: Instant?,
    onConfirm: (Instant) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }

    val zoneId = ZoneId.systemDefault()
    val initialDateTime = initialValue?.toJavaInstant()?.atZone(zoneId)

    val initialDate =
        (initialValue ?: Clock.System.now()).toJavaInstant().atZone(zoneId).toLocalDate()
    val initialTime = initialDateTime?.toLocalTime() ?: LocalTime.MIDNIGHT

    val date = selectedDate
    if (date == null) {
        val datePickerState = rememberDatePickerState(initialDate)
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(
                    onClick = { selectedDate = datePickerState.getSelectedDate() },
                    enabled = datePickerState.getSelectedDate() != null
                ) {
                    Text(text = "次へ")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(text = "キャンセル")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    } else {
        val timePickerState = rememberTimePickerState(
            initialHour = initialTime.hour,
            initialMinute = initialTime.minute,
            is24Hour = true,
        )
        TimePickerDialog(
            onDismissRequest = onDismiss,
            title = { Text(text = "時刻を選ぶ") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val instant = date
                            .atTime(timePickerState.hour, timePickerState.minute)
                            .atZone(zoneId)
                            .toInstant()
                            .toKotlinInstant()

                        onConfirm(instant)
                    },
                ) {
                    Text(text = "決定")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(text = "キャンセル")
                }
            },
        ) {
            TimePicker(state = timePickerState)
        }
    }
}

/**
 * 入力した内容を破棄して戻るかを確かめるダイアログ。
 *
 * 「破棄」をタップしたら [onConfirm] を、「キャンセル」や外側をタップしたとき、戻る操作をしたときは [onDismiss] を呼び出す。
 */
@Composable
private fun DiscardInputDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(text = "入力した内容を破棄しますか") },
        confirmButton = {
            TextButton(
                onClick = onConfirm
            ) {
                Text(text = "破棄")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text(text = "キャンセル")
            }
        },
    )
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
                isInputChanged = false,
            ),
            eventNameState = TextFieldState(),
            saleTypeState = TextFieldState(),
            oshiNameState = TextFieldState(),
            applicationUrlState = TextFieldState(),
            onSaleMethodClick = {},
            onApplicationStartAtChange = {},
            onApplicationDeadlineAtChange = {},
            onResultAnnouncementAtChange = {},
            onSaveClick = {},
            onSaveFailureShown = {},
            onBack = {},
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
                isInputChanged = false,
            ),
            eventNameState = TextFieldState(),
            saleTypeState = TextFieldState(),
            oshiNameState = TextFieldState(),
            applicationUrlState = TextFieldState(),
            onSaleMethodClick = {},
            onApplicationStartAtChange = {},
            onApplicationDeadlineAtChange = {},
            onResultAnnouncementAtChange = {},
            onSaveClick = {},
            onSaveFailureShown = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TicketSaleInputScreenFirstComePreview() {
    SkyPleiadesTheme {
        TicketSaleInputScreen(
            uiState = TicketSaleInputUiState(
                saleMethod = SaleMethod.FIRST_COME,
                applicationStartAt = Instant.parse("2026-01-03T12:00:00Z"),
                applicationDeadlineAt = null,
                resultAnnouncementAt = null,
                messages = TicketSaleInputMessages(),
                saveStatus = SaveStatus.EDITING,
                isInputChanged = true,
            ),
            eventNameState = TextFieldState(),
            saleTypeState = TextFieldState(),
            oshiNameState = TextFieldState(),
            applicationUrlState = TextFieldState(),
            onSaleMethodClick = {},
            onApplicationStartAtChange = {},
            onApplicationDeadlineAtChange = {},
            onResultAnnouncementAtChange = {},
            onSaveClick = {},
            onSaveFailureShown = {},
            onBack = {},
        )
    }
}
