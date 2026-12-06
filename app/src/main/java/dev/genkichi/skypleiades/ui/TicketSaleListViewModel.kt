package dev.genkichi.skypleiades.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.genkichi.skypleiades.SkyPleiadesApplication
import dev.genkichi.skypleiades.data.TicketSaleRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * 毎分 0 秒に今の時刻を流す。
 * 初回は、待たずにすぐ流す。
 */
private fun everyMinuteFlow(): Flow<Instant> = flow {
    while (true) {
        val now = Clock.System.now()
        emit(now)

        val nextMinute = Instant.fromEpochSeconds(
            (now.epochSeconds / 60 + 1) * 60
        )
        delay(nextMinute - now)
    }
}

/**
 * 受付一覧画面の ViewModel。
 *
 * 受付と現在日時を監視し、どちらかに変更があるたびに受付を並べなおして[uiState]に流す。
 */
class TicketSaleListViewModel(
    private val ticketSaleRepository: TicketSaleRepository,
) : ViewModel() {
    /**
     * 一覧の画面に渡す状態。読み込み中（[TicketSaleListUiState.Loading]）から始まる。
     *
     * 画面が見えなくなって 5 秒経過したら、受付と現在日時の監視を停止する。
     */
    val uiState: StateFlow<TicketSaleListUiState> =
        combine(ticketSaleRepository.observeAll(), everyMinuteFlow()) { ticketSales, now ->
            arrangeTicketSales(
                ticketSales = ticketSales,
                now = now,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TicketSaleListUiState.Loading,
        )

    companion object {
        /** 部品の置き場（`AppContainer`）から Repository を取り出して、この ViewModel を作成する。 */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as SkyPleiadesApplication
                TicketSaleListViewModel(application.appContainer.ticketSaleRepository)
            }
        }
    }
}
