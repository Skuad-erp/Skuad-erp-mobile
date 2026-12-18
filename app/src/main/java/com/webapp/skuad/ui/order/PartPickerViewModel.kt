package com.webapp.skuad.ui.order

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.core.common.AppError
import com.webapp.skuad.core.network.ApiResult
import com.webapp.skuad.data.item.ItemRepository
import com.webapp.skuad.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// 부품 선택 시트의 목록. 서버 페이지를 이어 붙임
data class PartPickerState(
    val parts: List<OrderPartOption>,
    val keyword: String = "", // 이 목록을 만든 검색어
    val totalCount: Int = parts.size,
    val page: Int = 1,
    val totalPages: Int = 1,
    val isLoadingMore: Boolean = false,
    val loadMoreFailed: Boolean = false,
)

@OptIn(FlowPreview::class)
@HiltViewModel
class PartPickerViewModel @Inject constructor(
    private val itemRepository: ItemRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<PartPickerState>>(UiState.Loading)
    val uiState: StateFlow<UiState<PartPickerState>> = _uiState.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private var loadJob: Job? = null
    private var generation = 0 // load()마다 올려서, 이전 검색어의 늦은 응답을 버림
    private var requestedKeyword = "" // 마지막으로 첫 페이지를 요청한 검색어
    private var loadedKeyword = "" // 지금 목록을 만든 검색어. 추가 조회는 이 조건으로만

    init {
        // 검색어는 입력이 멈춘 뒤에 서버로 보냄. 화면을 로딩으로 바꾸면 키보드가 닫혀서 목록은 그대로 둠
        viewModelScope.launch {
            _query.drop(1).debounce(300).collect { if (it != requestedKeyword) load(showLoading = false) }
        }
    }

    // 시트를 열 때마다 호출: 검색어를 비우고 첫 페이지부터 다시 불러옴
    // shortcut: 시트가 열린 채 프로세스가 죽었다 복구되면 열기 호출이 없어 로딩이 계속됨, 필요해지면 시트에서 호출
    fun open() {
        _query.value = ""
        load()
    }

    fun load(showLoading: Boolean = true) {
        loadJob?.cancel()
        generation++
        if (showLoading) _uiState.value = UiState.Loading
        val keyword = _query.value
        requestedKeyword = keyword
        loadJob = viewModelScope.launch {
            when (val result = itemRepository.items(keyword, page = 1)) {
                is ApiResult.Success -> {
                    generation++ // 이 조회 도중에 시작된 추가 조회(옛 목록 기준)의 응답을 버림
                    loadedKeyword = keyword
                    _uiState.value = UiState.Success(
                        PartPickerState(
                            result.data.items,
                            keyword = keyword,
                            totalCount = result.data.totalCount,
                            totalPages = result.data.totalPages,
                        ),
                    )
                }

                is ApiResult.Failure -> _uiState.value = UiState.Error(
                    when (result.code) {
                        401 -> AppError.Unauthorized
                        null -> AppError.Network
                        else -> AppError.Unknown(result.message)
                    },
                )
            }
        }
    }

    // 목록 끝에 가까워지면 호출. retry는 실패 뒤 "다시 시도" 버튼에서만 true
    fun loadMore(retry: Boolean = false) {
        val current = (_uiState.value as? UiState.Success)?.data ?: return
        if (current.isLoadingMore || current.page >= current.totalPages) return
        if (current.loadMoreFailed && !retry) return
        update { it.copy(isLoadingMore = true, loadMoreFailed = false) }
        val startedAt = generation
        viewModelScope.launch {
            val result = itemRepository.items(loadedKeyword, current.page + 1)
            if (startedAt != generation) return@launch // 그 사이 검색어가 바뀜
            when (result) {
                is ApiResult.Success -> update {
                    it.copy(
                        parts = (it.parts + result.data.items).distinctBy { part -> part.sku },
                        totalCount = result.data.totalCount,
                        page = it.page + 1,
                        totalPages = result.data.totalPages,
                        isLoadingMore = false,
                    )
                }

                is ApiResult.Failure -> update { it.copy(isLoadingMore = false, loadMoreFailed = true) }
            }
        }
    }

    private fun update(transform: (PartPickerState) -> PartPickerState) {
        val data = (_uiState.value as? UiState.Success)?.data ?: return
        _uiState.value = UiState.Success(transform(data))
    }

    fun onQueryChange(query: String) = _query.update { query }
}
