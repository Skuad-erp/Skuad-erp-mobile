package com.webapp.skuad.ui.drafts

import androidx.lifecycle.ViewModel
import com.webapp.skuad.data.drafts.Draft
import com.webapp.skuad.data.drafts.DraftStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class DraftsViewModel @Inject constructor(private val store: DraftStore) : ViewModel() {
    val drafts: StateFlow<List<Draft>> = store.drafts

    fun delete(id: String) = store.delete(id)
}
