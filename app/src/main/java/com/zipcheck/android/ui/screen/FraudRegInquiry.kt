package com.zipcheck.android.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.zipcheck.android.R
import com.zipcheck.android.ui.Fraud.FraudRegInquiryViewModel
import com.zipcheck.android.ui.Fraud.ReportSummary
import com.zipcheck.android.ui.component.CustomTopBar

// ---- Local colors (디자인 값이 테마에 없다면 로컬 정의) ----
private val LightBlack = Color(0xFF0B0D0E)
private val DarkBlack = Color(0xFF444C55)
private val Gray = Color(0xFFE3E5E8)
private val PlaceholderGray = Color(0xFF757575)
private val SectionGray = Color(0xFFF1F2F4)
private val White = Color(0xFFFFFFFF)
private val PdfGrey = Color(0xFF8B96A2)
private val PurpleGrey80 = Color(0xFFB0B3B8)

@Composable
fun FraudRegInquiryScreen(
    navController: NavHostController,
    showPopup: Boolean,
    viewModel: FraudRegInquiryViewModel
) {
    var selectedTabIndex by remember { mutableStateOf(0) }
    val tabs = listOf("수락 전", "수락 후")
    val snackbarHostState = remember { SnackbarHostState() }

    val ui = viewModel.ui.collectAsStateWithLifecycle().value

    // 탭 ↔ 상태 매핑
    LaunchedEffect(selectedTabIndex) {
        val status = if (selectedTabIndex == 0) "PENDING" else "APPROVED"
        if (ui.status != status) viewModel.changeTab(status)
    }

    LaunchedEffect(showPopup) {
        if (showPopup) {
            snackbarHostState.showSnackbar(
                "사기 접수 요청이 수락되었습니다.",
                duration = SnackbarDuration.Short
            )
        }
    }

    Scaffold(
        topBar = { CustomTopBar(title = "사기 접수 수락", navController = navController) },
        containerColor = White,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = PdfGrey,
                    contentColor = Color.White
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(SectionGray)
                .padding(paddingValues)
        ) {
            FraudInquiryTabs(
                tabs = tabs,
                selectedTabIndex = selectedTabIndex,
                onTabSelected = { selectedTabIndex = it }
            )

            Spacer(Modifier.height(8.dp))

            val totalText = if (selectedTabIndex == 0)
                "총 ${ui.totalElements}건의 신고가 접수되었어요"
            else
                "총 ${ui.totalElements}건의 신고가 등록되었어요"

            Text(
                text = totalText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                style = LocalTextStyle.current.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = LightBlack
                )
            )

            when {
                ui.isLoading && ui.reports.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                ui.error != null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("오류: ${ui.error}")
                    }
                }
                else -> {
                    ReportList(
                        reports = ui.reports,
                        onClick = { reportId ->
                            navController.navigate("fraudRegInquiryDetail/$reportId")
                        },
                        loadMore = { viewModel.nextPage() }
                    )
                }
            }
        }
    }
}

@Composable
private fun FraudInquiryTabs(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit
) {
    TabRow(
        selectedTabIndex = selectedTabIndex,
        containerColor = White,
        contentColor = LightBlack,
        indicator = { tabPositions ->
            TabRowDefaults.Indicator(
                Modifier
                    .tabIndicatorOffset(tabPositions[selectedTabIndex])
                    .height(2.dp),
                color = Color(0xFF448AFF) // MainBlue 비슷한 색상
            )
        },
        divider = { Divider(color = Color(0xFFE0E0E0), thickness = 1.dp) }
    ) {
        tabs.forEachIndexed { index, title ->
            val isSelected = selectedTabIndex == index
            Tab(
                selected = isSelected,
                onClick = { onTabSelected(index) },
                text = {
                    Text(
                        text = title,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) LightBlack else PlaceholderGray
                    )
                }
            )
        }
    }
}

@Composable
private fun ReportList(
    reports: List<ReportSummary>,
    onClick: (Long) -> Unit,
    loadMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(reports) { report ->
            ReportItem(
                report = report,
                onClick = { onClick(report.reportId) }
            )
        }
        item {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = loadMore,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("더 불러오기")
            }
        }
    }
}

@Composable
private fun ReportItem(
    report: ReportSummary,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .height(210.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            // 상단: 라벨 + 날짜
            androidx.compose.foundation.layout.Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("신고자 이름", color = Color.Black, fontSize = 12.sp)
                Box(
                    modifier = Modifier
                        .background(SectionGray, shape = RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = report.createdAt.take(10).replace("-", "."), // yyyy.MM.dd
                        color = PurpleGrey80,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // 신고자 이름
            Text(
                text = report.name,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = LightBlack,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // 계약 정보
            androidx.compose.foundation.layout.Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("계약 일자", color = PlaceholderGray, fontSize = 12.sp)
                    Text("계약 형태", color = PlaceholderGray, fontSize = 12.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = (report.contractAt ?: "").take(10).replace("-", "."),
                        fontWeight = FontWeight.SemiBold, color = DarkBlack, fontSize = 13.sp
                    )
                    Text(
                        text = when (report.contractType) {
                            1 -> "전세금"
                            2 -> "월세보증금"
                            else -> "기타"
                        },
                        fontWeight = FontWeight.SemiBold, color = DarkBlack, fontSize = 13.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = report.content ?: "",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.SemiBold,
                color = DarkBlack,
                fontSize = 12.sp
            )
        }
    }
}
