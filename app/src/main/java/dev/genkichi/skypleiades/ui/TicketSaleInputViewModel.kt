package dev.genkichi.skypleiades.ui

import android.util.Log
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.genkichi.skypleiades.SkyPleiadesApplication
import dev.genkichi.skypleiades.data.SaleMethod
import dev.genkichi.skypleiades.data.TicketSaleNotFoundException
import dev.genkichi.skypleiades.data.TicketSaleRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Instant

/**
 * 受付入力画面の ViewModel。
 *
 * 入力中の値を持ち、 `SavedStateHandle` に預ける。アプリが裏で止められても、戻ったときに元の値から始める。
 */
@OptIn(SavedStateHandleSaveableApi::class)
class TicketSaleInputViewModel(
    private val ticketSaleRepository: TicketSaleRepository,
    private val ticketSaleId: Long?,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    /** イベント名の欄の文字。画面の入力欄で直接書き換える。 */
    val eventNameState: TextFieldState by savedStateHandle.saveable(
        saver = TextFieldState.Saver,
    ) { TextFieldState() }

    /** 受付の種類の欄の文字。画面の入力欄で直接書き換える。 */
    val saleTypeState: TextFieldState by savedStateHandle.saveable(
        saver = TextFieldState.Saver,
    ) { TextFieldState() }

    /** 推しの欄の文字。画面の入力欄で直接書き換える。 */
    val oshiNameState: TextFieldState by savedStateHandle.saveable(
        saver = TextFieldState.Saver,
    ) { TextFieldState() }

    /** 申込 URL の欄の文字。画面の入力欄で直接書き換える。 */
    val applicationUrlState: TextFieldState by savedStateHandle.saveable(
        saver = TextFieldState.Saver,
    ) { TextFieldState() }

    /** 受付の方式。まだ選択していない時は `null` 。*/
    private var saleMethod: SaleMethod? by savedStateHandle.saveable { mutableStateOf(null) }

    /** 申込開始の日時。空のときは `null` 。*/
    private var applicationStartAt: Instant? by savedStateHandle.saveable { mutableStateOf(null) }

    /** 締切の日時。空のときは `null` 。 */
    private var applicationDeadlineAt: Instant? by savedStateHandle.saveable { mutableStateOf(null) }

    /** 当落発表の日時。空のときは `null` 。先着に切り替えても、値は記憶しておく */
    private var resultAnnouncementAt: Instant? by savedStateHandle.saveable { mutableStateOf(null) }

    /**
     * 入力を確かめ続けているか。
     *
     * 保存を押して、満たしていない決まりがあれば `true` にする。その後は `false` には戻さない。
     */
    private var isCheckingInput by savedStateHandle.saveable { mutableStateOf(false) }

    /**
     * 画面を開いた時の入力の写し。入力を変えたかどうかを調べるために、今の写しと比べる。
     *
     * 登録では、全て空にする。編集では、保存済みの値を読み終わるまで `null` 。
     * アプリが裏で止められても、戻ったときに読み直さないように、 `SavedStateHandle` に預ける。
     */
    private var initialInput: TicketSaleInput? by savedStateHandle.saveable {
        mutableStateOf(
            if (ticketSaleId == null) {
                TicketSaleInput(
                    eventName = "",
                    saleType = "",
                    oshiName = "",
                    applicationUrl = "",
                    saleMethod = null,
                    applicationStartAt = null,
                    applicationDeadlineAt = null,
                    resultAnnouncementAt = null,
                )
            } else null
        )
    }

    /** 入力画面の段階。 `SavedStateHandle` には預けない。 */
    private var inputStatus: InputStatus by mutableStateOf(
        if (initialInput == null) {
            InputStatus.LOADING
        } else {
            InputStatus.EDITING
        }
    )

    /**
     * 入力画面に渡す状態。入力中の値が変わるたびに、作り直す。
     *
     * 画面が見えなくなって 5 秒経過したら、作り直すのを停止する。
     */
    val uiState: StateFlow<TicketSaleInputUiState> = snapshotFlow { createUiState() }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = createUiState(),
    )

    init {
        if (ticketSaleId != null && initialInput == null) {
            loadTicketSale(ticketSaleId)
        }
    }

    /** 受付の方式を [newSaleMethod] に変更する。 */
    fun updateSaleMethod(newSaleMethod: SaleMethod) {
        saleMethod = newSaleMethod
    }

    /** 申込開始の日時を [newApplicationStartAt] に変更する。 `null` で空に戻す。 */
    fun updateApplicationStartAt(newApplicationStartAt: Instant?) {
        applicationStartAt = newApplicationStartAt
    }

    /** 締切の日時を [newApplicationDeadlineAt] に変更する。 `null` で空に戻す。 */
    fun updateApplicationDeadlineAt(newApplicationDeadlineAt: Instant?) {
        applicationDeadlineAt = newApplicationDeadlineAt
    }

    /** 当落発表の日時を [newResultAnnouncementAt] に変更する。 `null` で空に戻す。 */
    fun updateResultAnnouncementAt(newResultAnnouncementAt: Instant?) {
        resultAnnouncementAt = newResultAnnouncementAt
    }

    /**
     * 保存処理。登録の場合は受付を追加し、編集の場合は受付を更新する。
     *
     * 決まりを満たしていれば保存し、満たしていなければメッセージを出す。
     * [inputStatus] が `EDITING` か `FAILED` の場合のみ、保存処理を開始する。
     * 更新する受付がデータベースにない場合は、 [inputStatus] を `NOT_FOUND` にする。
     */
    fun save() {
        if (inputStatus == InputStatus.LOADING ||
            inputStatus == InputStatus.SAVING ||
            inputStatus == InputStatus.SAVED ||
            inputStatus == InputStatus.NOT_FOUND
        ) {
            return
        }

        val ticketSaleInput = currentInput()

        if (validateTicketSaleInput(ticketSaleInput) != TicketSaleInputMessages()) {
            isCheckingInput = true
            return
        }

        inputStatus = InputStatus.SAVING

        val ticketSale = ticketSaleInput.toTicketSale(id = ticketSaleId ?: 0L)
        viewModelScope.launch {
            try {
                if (ticketSaleId == null) {
                    ticketSaleRepository.insert(ticketSale)
                } else {
                    ticketSaleRepository.update(ticketSale)
                }

                inputStatus = InputStatus.SAVED
            } catch (cancellationException: CancellationException) {
                // coroutine取消時の合図のため、失敗として扱わずに投げ直す。
                throw cancellationException
            } catch (ticketSaleNotFoundException: TicketSaleNotFoundException) {
                inputStatus = InputStatus.NOT_FOUND
            } catch (exception: Exception) {
                Log.e("TicketSaleInputViewModel", "受付を保存できなかった", exception)
                inputStatus = InputStatus.FAILED
            }
        }
    }

    /**
     * 保存に失敗したことを、画面で知らせ終えたときに呼び出す。
     *
     * [inputStatus] が `FAILED` の場合だけ、 `EDITING` に戻す。
     * 知らせている間に次の保存が始まっていたら、 `SAVING` のまま変更しない。
     */
    fun clearSaveFailure() {
        if (inputStatus == InputStatus.FAILED) {
            inputStatus = InputStatus.EDITING
        }
    }

    /** 今の入力中の値から、画面の状態を作成する。 */
    private fun createUiState(): TicketSaleInputUiState {
        val input = currentInput()

        return TicketSaleInputUiState(
            saleMethod = input.saleMethod,
            applicationStartAt = input.applicationStartAt,
            applicationDeadlineAt = input.applicationDeadlineAt,
            resultAnnouncementAt = input.resultAnnouncementAt,
            messages = if (isCheckingInput) validateTicketSaleInput(input) else TicketSaleInputMessages(),
            inputStatus = inputStatus,
            isInputChanged = initialInput != null && input != initialInput
        )
    }

    /** 今の入力中の値から、入力の写しを作成する。 */
    private fun currentInput(): TicketSaleInput = TicketSaleInput(
        eventName = eventNameState.text.toString(),
        saleType = saleTypeState.text.toString(),
        oshiName = oshiNameState.text.toString(),
        applicationUrl = applicationUrlState.text.toString(),
        saleMethod = saleMethod,
        applicationStartAt = applicationStartAt,
        applicationDeadlineAt = applicationDeadlineAt,
        resultAnnouncementAt = resultAnnouncementAt,
    )

    /**
     * [id] の受付を読み込み、入力中の値と [initialInput] に入れる。
     *
     * 受付がデータベースにない場合は、 [inputStatus] を `NOT_FOUND` にする。
     */
    private fun loadTicketSale(id: Long) {
        viewModelScope.launch {
            val ticketSale = ticketSaleRepository.getById(id)
            if (ticketSale == null) {
                inputStatus = InputStatus.NOT_FOUND
                return@launch
            }

            val ticketSaleInput = ticketSale.toTicketSaleInput()

            eventNameState.setTextAndPlaceCursorAtEnd(ticketSaleInput.eventName)
            saleTypeState.setTextAndPlaceCursorAtEnd(ticketSaleInput.saleType)
            oshiNameState.setTextAndPlaceCursorAtEnd(ticketSaleInput.oshiName)
            applicationUrlState.setTextAndPlaceCursorAtEnd(ticketSaleInput.applicationUrl)
            saleMethod = ticketSaleInput.saleMethod
            applicationStartAt = ticketSaleInput.applicationStartAt
            applicationDeadlineAt = ticketSaleInput.applicationDeadlineAt
            resultAnnouncementAt = ticketSaleInput.resultAnnouncementAt

            initialInput = ticketSaleInput

            inputStatus = InputStatus.EDITING
        }
    }

    companion object {
        /**
         * [ticketSaleId] の受付を入力する ViewModel の factory を返却する。登録の場合は、 `null` を渡す。
         *
         * Repository は、部品の置き場 (`AppContainer`) から取り出す。
         */
        fun createFactory(ticketSaleId: Long?): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as SkyPleiadesApplication
                TicketSaleInputViewModel(
                    ticketSaleRepository = application.appContainer.ticketSaleRepository,
                    ticketSaleId = ticketSaleId,
                    savedStateHandle = createSavedStateHandle(),
                )
            }
        }
    }
}
