package com.zipcheck.android.ui.screen

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.zipcheck.android.R
import com.zipcheck.android.ui.component.CustomTopBar
import com.zipcheck.android.ui.theme.MainBlue
import com.zipcheck.android.ui.Fraud.FraudRegInquiryDetailViewModel
import kotlinx.coroutines.withContext
import android.util.Log
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.viewinterop.AndroidView
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.kakao.vectormap.KakaoMap
import com.kakao.vectormap.KakaoMapReadyCallback
import com.kakao.vectormap.LatLng
import com.kakao.vectormap.MapLifeCycleCallback
import com.kakao.vectormap.MapView
import com.kakao.vectormap.camera.CameraUpdateFactory
import java.util.Locale


// ---- Local colors ----
private val LightBlack = Color(0xFF0B0D0E)
private val DarkBlack = Color(0xFF444C55)
private val Gray = Color(0xFFE3E5E8)
private val PlaceholderGray = Color(0xFF757575)
private val SectionGray = Color(0xFFF1F2F4)
private val White = Color(0xFFFFFFFF)
private val PdfGrey = Color(0xFF8B96A2)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FraudRegInquiryDetailScreen(
    navController: NavHostController,
    reportId: Long,
    viewModel: FraudRegInquiryDetailViewModel
) {
    val ui = viewModel.ui.collectAsStateWithLifecycle().value
    val context = LocalContext.current // ⬅️ Composable 스코프에서 미리 뽑아온다 (hoist)

    LaunchedEffect(reportId) {
        viewModel.load(reportId)
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showSheet by remember { mutableStateOf(true) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var showRejectDialog by remember { mutableStateOf(false) }
    var rejectReason by remember { mutableStateOf("") }

    Scaffold(
        topBar = { CustomTopBar("사기 접수 수락", navController) },
        containerColor = White,
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(White)
                .padding(paddingValues)
        ) {
            // 지도 자리(외부 SDK 제거한 플레이스홀더)
            MapSection(viewModel)

            if (showSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showSheet = false },
                    sheetState = sheetState,
                    containerColor = White,
                ) {
                    when {
                        ui.isLoading -> {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                contentAlignment = Alignment.Center
                            ) { androidx.compose.material3.CircularProgressIndicator() }
                        }
                        ui.error != null -> {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) { Text("오류: ${ui.error}", color = Color.Red) }
                        }
                        ui.detail != null -> {
                            val d = ui.detail
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                AddressSection(
                                    reportStatus = when (d.classification) {
                                        1 -> "깡통전세"
                                        else -> "분류:${d.classification}"
                                    },
                                    addressRoad = d.addr,
                                    addressDetail = d.addrDetail ?: ""
                                )

                                Spacer(Modifier.height(10.dp))

                                ReportInfoSection(
                                    name = d.name,
                                    reportDate = d.createdAt.take(10).replace("-", "."),
                                    contractTypeText = when (d.contractType) {
                                        1 -> "전세금"
                                        2 -> "월세보증금"
                                        else -> "기타"
                                    },
                                    contractDate = (d.contractAt ?: "").take(10).replace("-", "."),
                                    recognitionDate = (d.recognitionAt ?: "").take(10).replace("-", ".")
                                )

                                Spacer(Modifier.height(10.dp))

                                ContentSection(content = d.content ?: "")

                                Spacer(Modifier.height(24.dp))

                                EvidenceSection_DownloadWithApi(
                                    fileName = "evidence_${d.reportId}.pdf",
                                    onDownload = {
                                        // ⬇️ ViewModel의 실제 메서드명에 맞춰 호출
                                        viewModel.downloadPdfWithDownloadManager(
                                            context = context,
                                            documentKey = d.documentKey,
                                            fileName = "evidence_${d.reportId}.pdf"
                                        )
                                    }
                                )

                                Spacer(Modifier.height(24.dp))

                                BottomActionButtons(
                                    onDenyClick = { showRejectDialog = true },
                                    onAcceptClick = { showConfirmDialog = true }
                                )
                            }
                        }
                    }
                }
            }

            // 수락 확인 다이얼로그
            if (showConfirmDialog) {
                BasicAlertDialog(onDismissRequest = { showConfirmDialog = false }) {
                    Surface(shape = RoundedCornerShape(16.dp), color = White) {
                        Column(Modifier.fillMaxWidth()) {
                            Text(
                                text = "정말 수락 하시겠습니까?",
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 40.dp, bottom = 40.dp, start = 24.dp, end = 24.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                horizontalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                Button(
                                    onClick = { showConfirmDialog = false },
                                    shape = RoundedCornerShape(0.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = Color.Black
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) { Text("취소") }

                                Button(
                                    onClick = {
                                        showConfirmDialog = false
                                        viewModel.approve(reportId) {
                                            navController.navigate("fraudRegInquiry?showPopup=true") {
                                                launchSingleTop = true
                                                popUpTo("fraudRegInquiry") { inclusive = true }
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(0.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MainBlue,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) { Text("확인", fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }

            // 반려 사유 입력
            if (showRejectDialog) {
                BasicAlertDialog(onDismissRequest = { showRejectDialog = false }) {
                    Surface(shape = RoundedCornerShape(16.dp), color = White) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Text("반려 사유를 입력하세요", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = rejectReason,
                                onValueChange = { rejectReason = it },
                                placeholder = { Text("예: 근거 자료 신뢰성 미흡") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(16.dp))
                            Row(Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { showRejectDialog = false },
                                    modifier = Modifier.weight(1f)
                                ) { Text("취소") }

                                Spacer(Modifier.height(0.dp))

                                Button(
                                    onClick = {
                                        val trimmed = rejectReason.trim()
                                        if (trimmed.isEmpty() || trimmed.equals("string", ignoreCase = true)) return@Button
                                        viewModel.reject(reportId, trimmed) {
                                            navController.navigate("fraudRegInquiry?showPopup=true") {
                                                launchSingleTop = true
                                                popUpTo("fraudRegInquiry") { inclusive = true }
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MainBlue,
                                        contentColor = Color.White
                                    )
                                ) { Text("반려 확정") }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 지도 플레이스홀더(외부 SDK 의존 제거용) */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun MapPlaceholder() {
    val context = LocalContext.current

    // 1. MapView 인스턴스를 remember로 유지
    val mapView = remember {
        MapView(context)
    }
    val locationManager = remember {
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }

    val perms = rememberMultiplePermissionsState(
        listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    )

    var kakaoMap by remember { mutableStateOf<KakaoMap?>(null) }

    Box(
        modifier = Modifier
            .height(220.dp),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { mapView } // MapView 인스턴스 반환
        )

        // 2. DisposableEffect로 MapView 생명주기 관리
        DisposableEffect(perms.allPermissionsGranted) {
            if (perms.allPermissionsGranted) { // 위치 권한 부여된 경우
                // 화면 진입 시 MapView 시작
                mapView.start(
                    object : MapLifeCycleCallback() {
                        override fun onMapDestroy() {
                            Log.d("MapScreen", "Kakao Map Destroyed")
                        }

                        override fun onMapError(error: Exception?) {
                            Log.e("MapScreen", "Kakao Map Error: ${error?.message}", error)
                        }
                    },
                    object : KakaoMapReadyCallback() {
                        @SuppressLint("MissingPermission")
                        override fun onMapReady(map: KakaoMap) {
                            kakaoMap = map

                            // 위치 업데이트를 요청하고, 위치가 업데이트되면 맵을 이동시킵니다.
                            locationManager.requestLocationUpdates(
                                LocationManager.GPS_PROVIDER,
                                1000L, 10f,
                                object :
                                    LocationListener { // DisposableEffect 내에서 새로운 Listener를 정의하여 map을 캡처
                                    override fun onLocationChanged(location: Location) {
                                        val newPosition =
                                            LatLng.from(location.latitude, location.longitude)
                                        map.moveCamera(
                                            CameraUpdateFactory.newCenterPosition(
                                                newPosition
                                            )
                                        )
                                        Log.d("Location", "위치 업데이트: $newPosition")
                                    }

                                    override fun onProviderEnabled(provider: String) {}
                                    override fun onProviderDisabled(provider: String) {}
                                }
                            )

                            locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let { last ->
                                val init = LatLng.from(last.latitude, last.longitude)
                                map.moveCamera(CameraUpdateFactory.newCenterPosition(init))
                            }
                        }
                    }
                )
            }

            // Composable이 화면에서 제거될 때 정리
            onDispose {
                mapView.resume()
                mapView.pause()
            }
        }

        // 3) 권한 없을 때는 UI만 보여주고, 버튼으로 재요청(자동 호출 금지!)
        if (!perms.allPermissionsGranted) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("지도와 현재 위치를 표시하려면 위치 권한이 필요합니다.")
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { perms.launchMultiplePermissionRequest() }) {
                        Text("권한 허용하기")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddressSection(
    reportStatus: String,
    addressRoad: String?,
    addressDetail: String
) {
    Column(modifier = Modifier.padding(top = 20.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = reportStatus,
                color = Color.White,
                modifier = Modifier
                    .background(MainBlue, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(0.dp))
            Column(modifier = Modifier.padding(start = 10.dp)) {
                if (addressRoad != null) {
                    Text(
                        text = addressRoad,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = LightBlack
                        )
                    )
                }
                Text(
                    text = addressDetail,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = PlaceholderGray,
                        fontSize = 14.sp
                    )
                )
            }
        }
    }
}

@Composable
private fun ReportInfoSection(
    name: String,
    reportDate: String,
    contractTypeText: String,
    contractDate: String,
    recognitionDate: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = PlaceholderGray
                )
            )
            Box(
                modifier = Modifier.background(Gray, shape = RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = reportDate,
                    style = LocalTextStyle.current.copy(
                        color = PlaceholderGray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        InfoRow(label = "계약 형태", value = contractTypeText)
        Spacer(Modifier.height(16.dp))
        InfoRow(label = "계약 일자", value = contractDate)
        Spacer(Modifier.height(16.dp))
        InfoRow(label = "사기 인지 일자", value = recognitionDate)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = PlaceholderGray))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = LightBlack,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

@Composable
private fun ContentSection(content: String) {
    Column(
        modifier = Modifier
            .height(90.dp)
            .fillMaxWidth()
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            colors = CardDefaults.cardColors(containerColor = SectionGray),
            shape = RoundedCornerShape(8.dp),
            elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Text(
                text = content,
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium.copy(color = DarkBlack)
            )
        }
    }
}

@Composable
private fun EvidenceSection_DownloadWithApi(
    fileName: String,
    onDownload: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Text("근거 자료", style = MaterialTheme.typography.bodySmall.copy(color = PlaceholderGray))
        Spacer(Modifier.height(10.dp))
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clickable { onDownload() },
            colors = CardDefaults.cardColors(containerColor = PdfGrey),
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = fileName,
                    style = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                    modifier = Modifier.padding(top = 2.dp)
                )
                androidx.compose.material3.Icon(
                    painter = painterResource(id = R.drawable.icon_download),
                    contentDescription = "다운로드",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomActionButtons(
    onDenyClick: () -> Unit,
    onAcceptClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(White)
            .padding()
    ) {
        OutlinedButton(
            onClick = onDenyClick,
            modifier = Modifier
                .weight(2f)
                .height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = LightBlack
            ),
        ) { Text("반려 하기", fontWeight = FontWeight.SemiBold) }

        Spacer(modifier = Modifier.weight(0.5f))

        Button(
            onClick = onAcceptClick,
            modifier = Modifier
                .weight(2f)
                .height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MainBlue)
        ) {
            Text("수락 하기", color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}
@Composable
fun MapSection(viewModel: FraudRegInquiryDetailViewModel) {
    val context = LocalContext.current

    // 1) MapView는 remember로 1회만 생성
    val mapView = remember { MapView(context) }

    // 2) 주소를 위경도로 바꿔서 카메라 이동 (기본은 서울시청)
    var targetLatLng by remember {
        // detail이 null이 아님을 보장하므로, 초기값으로 해당 주소의 좌표 계산을 시작합니다.
        mutableStateOf(com.kakao.vectormap.LatLng.from(37.5665, 126.9780))
    }
    val detail = viewModel.ui.collectAsStateWithLifecycle().value.detail

    // 4) 주소 → 좌표 변환 (IO에서 처리) - detail.addr이 변경될 때만 실행
    LaunchedEffect(detail?.addr) {
        val address = detail?.addr // detail이 null이 아님을 확인했으므로 안전하게 접근 가능

        runCatching {
            withContext(kotlinx.coroutines.Dispatchers.IO) {
                Geocoder(context, Locale.getDefault())
                    .getFromLocationName(address ?: "인천광역시 중구", 1)
            }?.firstOrNull()?.let { addr ->
                targetLatLng = com.kakao.vectormap.LatLng.from(addr.latitude, addr.longitude)
            } ?: Log.w("MapSection", "Geocoding failed for address: $address")
        }.onFailure { e ->
            Log.e("MapSection", "Geocoding exception for $address: ${e.message}", e)
        }
    }

    // 3) 실제 지도 뷰
    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)),
        factory = { mapView }
    )

    // 4) MapView 생명주기: start / stop 만! (pause/resume 쓰지 말기)
    DisposableEffect(targetLatLng) {
        mapView.start(
            object : MapLifeCycleCallback() {
                override fun onMapDestroy() { /* no-op */ }
                override fun onMapError(error: Exception?) {
                    Log.e("Map", "Kakao Map error: ${error?.message}", error)
                }
            },
            object : KakaoMapReadyCallback() {
                override fun onMapReady(map: KakaoMap) {
                    map.moveCamera(
                        CameraUpdateFactory.newCenterPosition(targetLatLng)
                    )
                }
            }
        )
        onDispose { mapView.finish() }
    }
}

