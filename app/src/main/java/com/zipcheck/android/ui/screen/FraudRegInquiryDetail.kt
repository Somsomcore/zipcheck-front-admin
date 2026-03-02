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
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.rememberBottomSheetScaffoldState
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
    val context = LocalContext.current // ⬅️ Composable 스코프에서 미리 뽑아온다 (hoist)
    // BottomSheetScaffold 상태 관리
    val scaffoldState = rememberBottomSheetScaffoldState()

    LaunchedEffect(reportId) {
        viewModel.load(reportId)
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var showSheet by remember { mutableStateOf(true) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var showRejectDialog by remember { mutableStateOf(false) }
    var rejectReason by remember { mutableStateOf("") }

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        topBar = { CustomTopBar("사기 접수 수락", navController) },
        sheetContainerColor = White,
        sheetPeekHeight = 150.dp, // 시트를 내렸을 때 남겨둘 높이
        sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        sheetContent = {
            // 바텀시트 내용 영역
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.8f) // 최대 확장 시 높이 조절
            ) {
                DetailSheetScrollableContent(
                    context = context,
                    viewModel = viewModel,
                    onDenyClick = { showRejectDialog = true },
                    onAcceptClick = { showConfirmDialog = true }
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(White)
                .padding(paddingValues)
        ) {
            // 지도 자리(외부 SDK 제거한 플레이스홀더)
            MapSection(viewModel)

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

            // 반려 사유 옵션 리스트
            val rejectionOptions = listOf(
                "근거 자료 신뢰성 및 타당성 미흡",
                "거짓정보 포함",
                "욕설/비하/혐오/차별적 표현",
                "스팸홍보/도배",
                "불법정보 포함",
                "유출/사칭/사기"
            )
            var selectedReason by remember { mutableStateOf("") } // 선택된 사유 상태

            if (showRejectDialog) {
                BasicAlertDialog(onDismissRequest = { showRejectDialog = false }) {
                    Surface(
                        shape = RoundedCornerShape(24.dp), // 이미지처럼 둥근 모서리
                        color = White,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            // 1. 제목
                            Text(
                                text = "반려 사유 선택",
                                fontSize = 18.sp,
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )

                            // 2. 사유 목록
                            Column(modifier = Modifier.fillMaxWidth()) {
                                rejectionOptions.forEachIndexed { index, reason ->
                                    val isSelected = selectedReason == reason

                                    // 각 항목 (클릭 가능)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedReason = reason }
                                            .padding(horizontal = 24.dp, vertical = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // 커스텀 라디오 버튼 아이콘
                                        androidx.compose.material3.Icon(
                                            painter = painterResource(
                                                id = if (isSelected) R.drawable.ic_radio_selected else R.drawable.ic_radio_unselected
                                                // ⚠️ 해당 아이콘 리소스가 없다면 기본 RadioButton 컴포넌트를 사용하세요.
                                            ),
                                            contentDescription = null,
                                            tint = if (isSelected) MainBlue else Color(0xFFD1D5D9),
                                            modifier = Modifier.size(20.dp)
                                        )

                                        Spacer(Modifier.size(12.dp))

                                        Text(
                                            text = reason,
                                            color = if (isSelected) MainBlue else Color.Black,
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }

                                    // 항목 사이 구분선 (마지막 항목 제외)
                                    if (index < rejectionOptions.lastIndex) {
                                        androidx.compose.material3.HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 24.dp),
                                            thickness = 0.5.dp,
                                            color = Color(0xFFF1F2F4)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(24.dp))

                            // 3. 하단 버튼 (취소 | 확인)
                            androidx.compose.material3.HorizontalDivider(thickness = 1.dp, color = Color(0xFFF1F2F4))
                            Row(
                                modifier = Modifier.fillMaxWidth().height(60.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 취소 버튼
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable { showRejectDialog = false },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("취소", fontSize = 16.sp, color = Color.Black)
                                }

                                // 수직 구분선
                                Box(modifier = Modifier.size(1.dp, 30.dp).background(Color(0xFFF1F2F4)))

                                // 확인 버튼
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(if (selectedReason.isNotEmpty()) MainBlue else Color.White)
                                        .clickable(enabled = selectedReason.isNotEmpty()) {
                                            viewModel.reject(reportId, selectedReason) {
                                                navController.navigate("fraudRegInquiry?showPopup=true") {
                                                    launchSingleTop = true
                                                    popUpTo("fraudRegInquiry") { inclusive = true }
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "확인",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedReason.isNotEmpty()) Color.White else Color(0xFFD1D5D9)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSheetScrollableContent(
    context: Context,
    viewModel: FraudRegInquiryDetailViewModel,
    onDenyClick: () -> Unit,
    onAcceptClick: () -> Unit
) {
    val ui = viewModel.ui.collectAsStateWithLifecycle().value

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 32.dp) // 하단 여유 공간
    ) {
        when {
            ui.isLoading -> {
                Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.CircularProgressIndicator()
                }
            }
            ui.detail != null -> {
                val d = ui.detail
                AddressSection(
                    reportStatus = if(d.classification == 1) "깡통전세" else "분류:${d.classification}",
                    addressRoad = d.addr,
                    addressDetail = d.addrDetail ?: ""
                )
                Spacer(Modifier.height(10.dp))
                ReportInfoSection(
                    name = d.name,
                    reportDate = d.createdAt.take(10).replace("-", "."),
                    contractTypeText = if(d.contractType == 1) "전세금" else "월세보증금",
                    contractDate = (d.contractAt ?: "").take(10).replace("-", "."),
                    recognitionDate = (d.recognitionAt ?: "").take(10).replace("-", ".")
                )
                Spacer(Modifier.height(10.dp))
                ContentSection(content = d.content ?: "")
                Spacer(Modifier.height(24.dp))
                EvidenceSection_DownloadWithApi(
                    fileName = "evidence_${d.reportId}.pdf",
                    onDownload = {
                        viewModel.downloadPdfWithDownloadManager(context, d.documentKey, "evidence_${d.reportId}.pdf")
                    }
                )
                if (d.isRegistration == "PENDING") {
                    Spacer(Modifier.height(24.dp))
                    BottomActionButtons(
                        onDenyClick = onDenyClick,
                        onAcceptClick = onAcceptClick
                    )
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
    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp)) {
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
            .padding(start = 16.dp, end = 16.dp)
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
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, )
    ) {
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
            .padding(start = 16.dp, end = 16.dp, )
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
    val ui = viewModel.ui.collectAsStateWithLifecycle().value
    val detail = ui.detail

    // 1) MapView 인스턴스 유지
    val mapView = remember { MapView(context) }
    var kakaoMapInstance by remember { mutableStateOf<KakaoMap?>(null) }

    // 2) 주소 -> 좌표 변환 (IO 스레드)
    var targetLatLng by remember { mutableStateOf(LatLng.from(37.5665, 126.9780)) }

    // 핵심 수정: LaunchedEffect의 Key에 kakaoMapInstance를 추가해야 합니다.
    LaunchedEffect(detail?.addr, kakaoMapInstance) {
        val address = detail?.addr
        val map = kakaoMapInstance

        Log.d("MapDebug", "LaunchedEffect 실행 - 주소: $address, 지도객체존재: ${map != null}")

        if (address == null || map == null) {
            Log.w("MapDebug", "주소 또는 지도 객체가 준비되지 않아 중단합니다.")
            return@LaunchedEffect
        }

        try {
            Log.d("MapDebug", "지오코딩 시작: $address")
            val addresses = withContext(kotlinx.coroutines.Dispatchers.IO) {
                Geocoder(context, Locale.getDefault()).getFromLocationName(address, 1)
            }

            if (addresses.isNullOrEmpty()) {
                Log.e("MapDebug", "지오코딩 결과가 없습니다.")
            } else {
                val addr = addresses[0]
                val newPos = LatLng.from(addr.latitude, addr.longitude)
                Log.d("MapDebug", "좌표 변환 성공: ${newPos.latitude}, ${newPos.longitude}")

                // 카메라 이동
                map.moveCamera(CameraUpdateFactory.newCenterPosition(newPos, 15))

                // 마커 추가
                addCustomMarker(map, newPos)
            }
        } catch (e: Exception) {
            Log.e("MapDebug", "지오코딩 중 에러 발생: ${e.message}", e)
        }
    }
    // 3) MapView 생명주기 관리 (딱 한 번만 start)
    DisposableEffect(mapView) {
        mapView.start(object : MapLifeCycleCallback() {
            override fun onMapDestroy() {}
            override fun onMapError(e: Exception?) { Log.e("Map", "Error: ${e?.message}") }
        }, object : KakaoMapReadyCallback() {
            override fun onMapReady(map: KakaoMap) {
                kakaoMapInstance = map
            }
        })
        onDispose {
            // ⚠️ finish()는 뷰가 완전히 파괴될 때만 호출
            mapView.pause()
        }
    }

    // 4) 실제 UI 렌더링
    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)),
        factory = { mapView }
    )
}

private fun addCustomMarker(map: KakaoMap, position: LatLng) {
    Log.d("MapDebug", "addCustomMarker 호출됨 - 좌표: $position")
    val manager = map.labelManager ?: run {
        Log.e("MapDebug", "labelManager가 null입니다.")
        return
    }
    val layer = manager.layer ?: run {
        Log.e("MapDebug", "layer가 null입니다.")
        return
    }

    layer.removeAll()

    try {
        val style = manager.addLabelStyles(
            com.kakao.vectormap.label.LabelStyles.from(
                com.kakao.vectormap.label.LabelStyle.from(R.drawable.icon_pin)
                    .setAnchorPoint(0.5f, 1.0f)
                    .setApplyDpScale(true)
            )
        )

        layer.addLabel(
            com.kakao.vectormap.label.LabelOptions.from(position)
                .setStyles(style)
                .setVisible(true) // 명시적 가시성 설정
                .setRank(1)
        )
        Log.d("MapDebug", "마커가 지도에 추가되었습니다.")
    } catch (e: Exception) {
        Log.e("MapDebug", "마커 추가 중 에러: ${e.message}", e)
    }
}
