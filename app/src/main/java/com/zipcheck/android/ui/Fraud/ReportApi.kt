package com.zipcheck.android.ui.Fraud

import okhttp3.ResponseBody
import retrofit2.http.*

interface ReportApi {

    // 1. 목록
    @GET("/api/report/admin")
    suspend fun getReports(
        @Header("Authorization") bearer: String,
        @Query("status") status: String, // PENDING / APPROVED / REJECTED
        @Query("page") page: Int,
        @Query("size") size: Int
    ): ApiEnvelope<ReportListResult>

    // 2. 상세
    @GET("/api/report/admin/{reportId}")
    suspend fun getReportDetail(
        @Header("Authorization") bearer: String,
        @Path("reportId") reportId: Long
    ): ApiEnvelope<ReportDetailResult>

    // 3. 상태 변경
    @PATCH("/api/report/admin/{reportId}")
    suspend fun changeStatus(
        @Header("Authorization") bearer: String,
        @Path("reportId") reportId: Long,
        @Body body: ChangeStatusBody
    ): ApiEnvelope<ChangeStatusResult>

    // 4. PDF 다운로드 (스트림으로 받고 싶을 때 — DownloadManager 쓸 거면 헤더만 필요)
    @GET("/api/pdfs/download")
    suspend fun downloadPdf(
        @Header("Authorization") bearer: String,
        @Query("key") key: String
    ): ResponseBody
}