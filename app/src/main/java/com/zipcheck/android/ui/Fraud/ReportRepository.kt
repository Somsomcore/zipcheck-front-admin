package com.zipcheck.android.ui.Fraud

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ReportRepository(
    private val api: ReportApi,
    private val tokenProvider: () -> String // ex) { "Bearer $accessToken" }
) {
    suspend fun getReports(status: String, page: Int, size: Int): ReportListResult =
        withContext(Dispatchers.IO) {
            val res = api.getReports(tokenProvider(), status, page, size)
            if (res.isSuccess && res.result != null) return@withContext res.result
            error(res.message ?: "Failed to load reports")
        }

    suspend fun getReportDetail(reportId: Long): ReportDetailResult =
        withContext(Dispatchers.IO) {
            val res = api.getReportDetail(tokenProvider(), reportId)
            if (res.isSuccess && res.result != null) return@withContext res.result
            error(res.message ?: "Failed to load report detail")
        }

    suspend fun changeStatus(reportId: Long, changeStatus: String, rejectReason: String?): ChangeStatusResult =
        withContext(Dispatchers.IO) {
            val body = ChangeStatusBody(changeStatus = changeStatus, rejectReason = rejectReason)
            val res = api.changeStatus(tokenProvider(), reportId, body)
            if (res.isSuccess && res.result != null) return@withContext res.result
            error(res.message ?: "Failed to change status")
        }

    // 스트림 받기 (선택). 이번 구현은 DownloadManager를 권장
    suspend fun downloadPdfStream(documentKey: String) =
        withContext(Dispatchers.IO) {
            api.downloadPdf(tokenProvider(), documentKey)
        }
}