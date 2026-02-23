package com.zipcheck.android.ui.Fraud

import com.google.gson.annotations.SerializedName


// 공통 래퍼
data class ApiEnvelope<T>(
    // ▼▼▼▼▼▼▼▼▼▼ 모든 @Json을 @SerializedName으로 변경합니다 (1/21) ▼▼▼▼▼▼▼▼▼▼
    @SerializedName("isSuccess") val isSuccess: Boolean,
    @SerializedName("code") val code: String?,
    @SerializedName("message") val message: String?,
    @SerializedName("result") val result: T?
)

// 목록 조회 결과
data class ReportListResult(
    @SerializedName("reports") val reports: List<ReportSummary>,
    @SerializedName("totalPages") val totalPages: Int,
    @SerializedName("currentPage") val currentPage: Int,
    @SerializedName("totalElements") val totalElements: Int,
    @SerializedName("isLast") val isLast: Boolean
)

data class ReportSummary(
    @SerializedName("reportId") val reportId: Long,
    @SerializedName("name") val name: String,
    @SerializedName("addr") val addr: String,
    @SerializedName("addrDetail") val addrDetail: String?,
    @SerializedName("contractType") val contractType: Int,
    @SerializedName("content") val content: String?,
    @SerializedName("contractAt") val contractAt: String?,
    @SerializedName("isRegistration") val isRegistration: String, // PENDING/APPROVED/REJECTED
    @SerializedName("createdAt") val createdAt: String
)

data class ReportDetailResult(
    @SerializedName("reportId") val reportId: Long,
    @SerializedName("name") val name: String,
    @SerializedName("addr") val addr: String?,
    @SerializedName("addrDetail") val addrDetail: String?,
    @SerializedName("classification") val classification: Int,
    @SerializedName("contractType") val contractType: Int,
    @SerializedName("content") val content: String?,
    @SerializedName("document_key") val documentKey: String,
    @SerializedName("isRegistration") val isRegistration: String,
    @SerializedName("recognitionAt") val recognitionAt: String?,
    @SerializedName("contractAt") val contractAt: String?,
    @SerializedName("createdAt") val createdAt: String
)

// 상태 변경 PATCH 바디
data class ChangeStatusBody(
    @SerializedName("changeStatus") val changeStatus: String, // "APPROVED" or "REJECTED"
    @SerializedName("rejectReason") val rejectReason: String? // REJECTED일 때 필수
)

// 상태 변경 성공 응답
data class ChangeStatusResult(
    @SerializedName("reportId") val reportId: Long,
    @SerializedName("registrationStatus") val registrationStatus: String,
    @SerializedName("updatedAt") val updatedAt: String
)
