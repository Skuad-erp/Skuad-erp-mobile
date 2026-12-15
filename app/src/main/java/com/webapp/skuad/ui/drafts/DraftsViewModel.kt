package com.webapp.skuad.ui.drafts

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import com.webapp.skuad.data.drafts.Draft
import com.webapp.skuad.data.drafts.DraftStore

@HiltViewModel
class DraftsViewModel @Inject constructor(private val store: DraftStore) : ViewModel() {
    val drafts: StateFlow<List<Draft>> = store.drafts

    fun delete(id: String) = store.delete(id)
}
