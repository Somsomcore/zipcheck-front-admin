package com.zipcheck.android.ui.Fraud


import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class InquiryUiState(
    val status: String = "PENDING",
    val isLoading: Boolean = false,
    val error: String? = null,
    val reports: List<ReportSummary> = emptyList(),
    val totalElements: Int = 0,
    val page: Int = 0,
    val size: Int = 10,
    val isLast: Boolean = true
)

class FraudRegInquiryViewModel(
    private val repo: ReportRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(InquiryUiState())
    val ui: StateFlow<InquiryUiState> = _ui

    init {
        refresh()
    }

    fun changeTab(status: String) {
        _ui.value = _ui.value.copy(status = status, page = 0)
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            runCatching {
                _ui.value = _ui.value.copy(isLoading = true, error = null)
                val r = repo.getReports(
                    status = _ui.value.status,
                    page = 0,
                    size = _ui.value.size
                )
                _ui.value.copy(
                    isLoading = false,
                    reports = r.reports,
                    totalElements = r.totalElements,
                    page = r.currentPage,
                    isLast = r.isLast
                ).also { _ui.value = it }
            }.onFailure {
                _ui.value = _ui.value.copy(isLoading = false, error = it.message)
            }
        }
    }

    fun nextPage() {
        if (_ui.value.isLast || _ui.value.isLoading) return
        viewModelScope.launch {
            runCatching {
                _ui.value = _ui.value.copy(isLoading = true, error = null)
                val next = _ui.value.page + 1
                val r = repo.getReports(_ui.value.status, next, _ui.value.size)
                _ui.value.copy(
                    isLoading = false,
                    reports = _ui.value.reports + r.reports,
                    totalElements = r.totalElements,
                    page = r.currentPage,
                    isLast = r.isLast
                ).also { _ui.value = it }
            }.onFailure {
                _ui.value = _ui.value.copy(isLoading = false, error = it.message)
            }
        }
    }
}