package com.webapp.skuad.ui.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.core.common.AppError
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.data.stock.StockPageResult
import com.webapp.skuad.data.stock.StockRepository
import com.webapp.skuad.ui.common.UiState
import com.webapp.skuad.ui.component.row.StockStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// 샘플 · 스캔 화면이 쓰는 단순 목록
data class StockData(
    val stockItem: List<StockItem>
)

data class StockItem(
    val sku: String,
    val itemName: String,
    val amount: Int,
    val amountState: StockStatus, // 정상이면 Normal → 표시 안 함
    val warehouseCode: String = "",
    val active: Boolean = true,
) {
    // 한 부품이 여러 창고에 있으면 sku만으로는 겹침
    val key get() = "$warehouseCode/$sku"
}

// 탭 순서 = 필터 순서. null = 전체
val StockFilters = listOf<StockStatus?>(null, StockStatus.Low, StockStatus.Out)

// 한 탭의 목록. totalCount는 탭 건수로 씀
data class StockTabPage(
    val items: List<StockItem>,
    val totalCount: Int,
    val page: Int,
    val totalPages: Int,
    val isLoadingMore: Boolean = false,
    val loadMoreFailed: Boolean = false,
)

data class StockTabs(val pages: Map<StockStatus?, StockTabPage>)

private fun StockPageResult.toTabPage() = StockTabPage(items, totalCount, page = 1, totalPages = totalPages)

private fun ApiResult.Failure.toAppError() = when (code) {
    401 -> AppError.Unauthorized
    null -> AppError.Network
    else -> AppError.Unknown(message)
}

@OptIn(FlowPreview::class)
@HiltViewModel
class StockViewModel @Inject constructor(
    private val stockRepository: StockRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<StockTabs>>(UiState.Loading)
    val uiState: StateFlow<UiState<StockTabs>> = _uiState.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    // 상세 시트. null = 닫힘. 화면을 돌려도 유지되도록 ViewModel이 들고 있음
    private val _detail = MutableStateFlow<UiState<StockDetail>?>(null)
    val detail: StateFlow<UiState<StockDetail>?> = _detail.asStateFlow()
    private var detailSku: String? = null
    private var detailWarehouse = ""
    private var detailJob: Job? = null

    private var loadJob: Job? = null
    private var generation = 0 // load()마다 올려서, 이전 검색어의 늦은 응답을 버림
    private var loadedKeyword = "" // 지금 화면의 목록을 만든 검색어. 추가 조회는 이 조건으로만

    init {
        load()
        // 검색어는 입력이 멈춘 뒤에 서버로 보냄. 화면을 로딩으로 바꾸면 키보드가 닫혀서 목록은 그대로 둠
        viewModelScope.launch { _query.drop(1).debounce(300).collect { load(showLoading = false) } }
    }

    // 처음 진입 · 오류 화면 "다시 시도" · 검색어 변경. 탭 3개의 첫 페이지를 함께 불러와 건수도 같이 맞춤
    // keepOnError: 당겨서 새로고침이 실패해도 보고 있던 목록은 그대로 둠
    fun load(showLoading: Boolean = true, keepOnError: Boolean = false) {
        loadJob?.cancel()
        generation++
        clearLoadingMore() // 버려질 추가 조회의 진행 표시가 남지 않게
        if (showLoading) _uiState.value = UiState.Loading
        val keyword = _query.value
        loadJob = viewModelScope.launch {
            val results = StockFilters.map { filter ->
                async { filter to stockRepository.stocks(keyword, filter, page = 1) }
            }.awaitAll()
            val pages = mutableMapOf<StockStatus?, StockTabPage>()
            for ((filter, result) in results) {
                when (result) {
                    is ApiResult.Success -> pages[filter] = result.data.toTabPage()
                    is ApiResult.Failure -> {
                        if (!(keepOnError && _uiState.value is UiState.Success)) {
                            _uiState.value = UiState.Error(result.toAppError())
                        }
                        return@launch
                    }
                }
            }
            generation++ // 이 조회 도중에 시작된 추가 조회(옛 목록 기준)의 응답을 버림
            loadedKeyword = keyword
            _uiState.value = UiState.Success(StockTabs(pages))
        }
        // 성공 · 실패 어느 쪽이든 새로고침 표시는 끔. 새 조회로 대체된(취소된) 이전 조회는 끄지 않음
        loadJob?.let { job -> job.invokeOnCompletion { if (loadJob === job) _isRefreshing.value = false } }
    }

    fun refresh() {
        if (_isRefreshing.value) return
        _isRefreshing.value = true
        load(showLoading = false, keepOnError = true)
    }

    // 화면으로 돌아왔거나 연결이 돌아왔을 때: 처음 불러오는 중이면 그대로, 오류였으면 다시 시도, 아니면 목록은 두고 새로고침
    fun refreshIfNeeded() {
        when (_uiState.value) {
            is UiState.Loading -> Unit
            is UiState.Error -> load()
            else -> refresh()
        }
    }

    // 목록 끝에 가까워지면 호출. retry는 실패 뒤 "다시 시도" 버튼에서만 true
    fun loadMore(filter: StockStatus?, retry: Boolean = false) {
        val current = (_uiState.value as? UiState.Success)?.data?.pages?.get(filter) ?: return
        if (current.isLoadingMore || current.page >= current.totalPages) return
        if (current.loadMoreFailed && !retry) return
        updatePage(filter) { it.copy(isLoadingMore = true, loadMoreFailed = false) }
        val startedAt = generation
        viewModelScope.launch {
            val result = stockRepository.stocks(loadedKeyword, filter, current.page + 1)
            if (startedAt != generation) return@launch // 그 사이 검색어가 바뀜
            when (result) {
                is ApiResult.Success -> updatePage(filter) {
                    it.copy(
                        items = (it.items + result.data.items).distinctBy { item -> item.key },
                        totalCount = result.data.totalCount,
                        page = it.page + 1,
                        totalPages = result.data.totalPages,
                        isLoadingMore = false,
                    )
                }

                is ApiResult.Failure -> updatePage(filter) {
                    it.copy(isLoadingMore = false, loadMoreFailed = true)
                }
            }
        }
    }

    // 목록 행을 누르면 호출. 시트는 바로 열고 안에서 불러오는 중 · 오류를 보여줌
    fun openDetail(sku: String, warehouseCode: String) {
        detailSku = sku
        detailWarehouse = warehouseCode
        detailJob?.cancel()
        _detail.value = UiState.Loading
        detailJob = viewModelScope.launch {
            _detail.value = when (val result = stockRepository.stockDetail(sku, warehouseCode)) {
                is ApiResult.Success -> UiState.Success(result.data)
                is ApiResult.Failure -> UiState.Error(result.toAppError())
            }
        }
    }

    fun retryDetail() {
        openDetail(detailSku ?: return, detailWarehouse)
    }

    fun closeDetail() {
        detailJob?.cancel()
        detailSku = null
        _detail.value = null
    }

    private fun clearLoadingMore() {
        val tabs = (_uiState.value as? UiState.Success)?.data ?: return
        _uiState.value = UiState.Success(
            StockTabs(tabs.pages.mapValues { it.value.copy(isLoadingMore = false) }),
        )
    }

    private fun updatePage(filter: StockStatus?, transform: (StockTabPage) -> StockTabPage) {
        val tabs = (_uiState.value as? UiState.Success)?.data ?: return
        val page = tabs.pages[filter] ?: return
        _uiState.value = UiState.Success(StockTabs(tabs.pages + (filter to transform(page))))
    }

    fun onQueryChange(query: String) = _query.update { query }
}
