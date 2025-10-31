package com.zipcheck.android.ui.Fraud

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class DetailUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val detail: ReportDetailResult? = null
)

class FraudRegInquiryDetailViewModel(
    private val repo: ReportRepository,
    private val baseUrl: String,               // ex) "https://api.yourserver.com"
    private val tokenProvider: () -> String    // "Bearer xxx"
) : ViewModel() {

    private val _ui = MutableStateFlow(DetailUiState())
    val ui: StateFlow<DetailUiState> = _ui

    fun load(reportId: Long) {
        viewModelScope.launch {
            runCatching {
                _ui.value = _ui.value.copy(isLoading = true, error = null)
                val d = repo.getReportDetail(reportId)
                _ui.value = _ui.value.copy(isLoading = false, detail = d)
            }.onFailure {
                _ui.value = _ui.value.copy(isLoading = false, error = it.message)
            }
        }
    }

    fun approve(reportId: Long, onSuccess: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                repo.changeStatus(reportId, changeStatus = "APPROVED", rejectReason = null)
            }.onSuccess {
                onSuccess()
            }.onFailure {
                _ui.value = _ui.value.copy(error = it.message)
            }
        }
    }

    fun reject(reportId: Long, reason: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                repo.changeStatus(reportId, changeStatus = "REJECTED", rejectReason = reason)
            }.onSuccess {
                onSuccess()
            }.onFailure {
                _ui.value = _ui.value.copy(error = it.message)
            }
        }
    }

    /**
     * DownloadManager 사용(권장). 서버가 Authorization을 요구하므로 헤더를 ‘반드시’ 추가.
     * fileName은 적절히 documentKey 기반으로 정해줘.
     */
    fun downloadPdfWithDownloadManager(
        context: Context,
        documentKey: String,
        fileName: String = "evidence.pdf"
    ) {
        // GET /api/pdfs/download?key=...
        val url = (if (baseUrl.endsWith("/")) baseUrl.dropLast(1) else baseUrl) + "/api/pdfs/download?key=$documentKey"
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val req = DownloadManager.Request(url.toUri())
            .setTitle(fileName)
            .setMimeType("application/pdf")
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            // ✅ 토큰 헤더 추가
            .addRequestHeader("Authorization", tokenProvider())

        dm.enqueue(req)
    }
}