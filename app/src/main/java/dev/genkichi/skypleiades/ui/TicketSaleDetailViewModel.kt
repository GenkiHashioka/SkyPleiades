package dev.genkichi.skypleiades.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.genkichi.skypleiades.SkyPleiadesApplication
import dev.genkichi.skypleiades.data.TicketSaleRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * 受付詳細画面の ViewModel。
 *
 * [ticketSaleId] の受付を監視し、変更があるたびに [uiState] に流す。
 */
class TicketSaleDetailViewModel(
    private val ticketSaleRepository: TicketSaleRepository,
    ticketSaleId: Long,
) : ViewModel() {
    /**
     * 詳細画面に渡す状態。読み込み中 ([TicketSaleDetailUiState.Loading]) から始まる。
     *
     * 画面が見えなくなって 5 秒経過したら、受付の監視を停止する。
     */
    val uiState: StateFlow<TicketSaleDetailUiState> =
        ticketSaleRepository.observeById(ticketSaleId).map { ticketSale ->
            if (ticketSale == null) {
                TicketSaleDetailUiState.NotFound
            } else {
                TicketSaleDetailUiState.Loaded(
                    ticketSale = ticketSale,
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TicketSaleDetailUiState.Loading,
        )

    companion object {
        /**
         * [ticketSaleId] の受付を表示する ViewModel の factory を返却する。
         *
         * Repository は、部品の置き場 (`AppContainer`) から取り出す。
         */
        fun createFactory(ticketSaleId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as SkyPleiadesApplication
                TicketSaleDetailViewModel(
                    ticketSaleRepository = application.appContainer.ticketSaleRepository,
                    ticketSaleId = ticketSaleId,
                )
            }
        }
    }
}
