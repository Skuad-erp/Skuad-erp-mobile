package com.webapp.skuad.ui.drafts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.webapp.skuad.data.drafts.DraftStore
import com.webapp.skuad.data.drafts.model.ArrivalDraft
import com.webapp.skuad.data.drafts.model.Draft
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DraftsViewModel @Inject constructor(private val store: DraftStore) : ViewModel() {
    val drafts: StateFlow<List<Draft>> = store.drafts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun delete(draft: Draft) {
        viewModelScope.launch {
            if (draft is ArrivalDraft) store.deleteArrival(draft.orderNo) else store.delete(draft.id)
        }
    }
}
