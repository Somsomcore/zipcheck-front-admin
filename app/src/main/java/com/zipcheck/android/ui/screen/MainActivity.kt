package com.zipcheck.android.ui.screen

import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.zipcheck.android.R
import com.zipcheck.android.ui.theme.White
import com.zipcheck.android.ui.theme.ZipcheckfrontTheme
import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.zIndex
import com.zipcheck.android.data.model.riskAnalysis.RiskAnalysisResult
import com.zipcheck.android.ui.Fraud.FraudRegInquiryDetailViewModel
import com.zipcheck.android.ui.component.BottomNavigationBar
import com.zipcheck.android.ui.component.TopReportsCarousel
import com.zipcheck.android.ui.theme.BGGray
import com.zipcheck.android.ui.theme.Black
import com.zipcheck.android.ui.theme.HomeBGLinear0
import com.zipcheck.android.ui.theme.HomeBGLinear1
import java.time.LocalDate
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zipcheck.android.ui.Fraud.FraudRegInquiryViewModel
import com.zipcheck.android.ui.Fraud.ReportRepository
import com.zipcheck.android.ui.Fraud.SimpleFactory
import com.zipcheck.android.ui.network.RetrofitClient
import java.security.MessageDigest

class MainActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

                try {
            val info = packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
            for (signature in info.signatures!!) {
                val md: MessageDigest = MessageDigest.getInstance("SHA")
                md.update(signature.toByteArray())
                val keyHash = String(Base64.encode(md.digest(), Base64.NO_WRAP))
                Log.d("KeyHash", "키 해시: $keyHash")
            }
        } catch (e: Exception) {
            Log.e("KeyHash", "키 해시 얻기 실패", e)
        }

        setContent {
            ZipcheckfrontTheme {
                val navController = rememberNavController()
                val showBottomBar = rememberSaveable { mutableStateOf(true) }

                Scaffold(
                    containerColor = White,   // 배경 흰색
                    contentColor = Color.Black,
                    bottomBar = {
                        if (showBottomBar.value) {
                            BottomNavigationBar(navController = navController)
                        }
                    }
                ) { innerPadding ->
                    // NavController로 화면 전환 설정
                    NavHost(
                        navController = navController,
                        startDestination = "login_screen",
                        modifier = Modifier
                            .padding(innerPadding)
                            .fillMaxSize()
                    ) {
                        //LoginScreen route
                        composable("login_screen") {
                            LaunchedEffect(Unit) {
                                showBottomBar.value = false
                            }
                            LoginScreen(navController = navController)
                        }
                        composable(
                            route = "login_screen_telecom/{name}",
                            arguments = listOf(navArgument("name") { type = NavType.StringType })
                        ) { backStackEntry ->
                            LaunchedEffect(Unit) {
                                showBottomBar.value = false
                            }
                            val name = backStackEntry.arguments?.getString("name")
                            if (name != null) {
                                CarrierInputScreen(navController = navController, name = name)
                            } else {
                                navController.popBackStack()
                            }
                        }

                        composable(
                            "fraudRegInquiryDetail/{reportId}",
                            arguments = listOf(navArgument("reportId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            LaunchedEffect(Unit) { showBottomBar.value = false }

                            val context = LocalContext.current
                            val reportId = backStackEntry.arguments?.getLong("reportId") ?: -1L

                            // ✅ 공통 토큰 제공자 (로그인 붙이면 "Bearer $token" 리턴하게 바꿔주면 됨)
                            val tokenProvider: () -> String = {
                                val prefs = context.getSharedPreferences("app_prefs", MODE_PRIVATE)
                                val token = prefs.getString("access_token", "") ?: ""
                                if (token.isNotEmpty()) "Bearer $token" else ""
                            }

                            // ✅ remember로 repo 재생성 방지 + tokenProvider 전달
                            val detailRepo = remember {
                                ReportRepository(
                                    api = RetrofitClient.reportApi,
                                    tokenProvider = tokenProvider
                                )
                            }

                            val dvm: FraudRegInquiryDetailViewModel = viewModel(
                                factory = SimpleFactory {
                                    FraudRegInquiryDetailViewModel(
                                        repo = detailRepo,
                                        baseUrl = RetrofitClient.BASE_URL,
                                        // ViewModel 쪽에서도 토큰 함수 필요하면 그대로 넘겨줌
                                        tokenProvider = tokenProvider
                                    )
                                }
                            )

                            FraudRegInquiryDetailScreen(
                                navController = navController,
                                reportId = reportId,
                                viewModel = dvm
                            )
                        }
                        composable(
                            route = "fraudRegInquiry?showPopup={showPopup}",
                            arguments = listOf(navArgument("showPopup") { defaultValue = "false" })
                        ) { backStackEntry ->
                            LaunchedEffect(Unit) { showBottomBar.value = false }

                            val context = LocalContext.current
                            val showPopup = backStackEntry.arguments?.getString("showPopup") == "true"

                            val tokenProvider: () -> String = {
                                val prefs = context.getSharedPreferences("app_prefs", MODE_PRIVATE)
                                val token = prefs.getString("access_token", "") ?: ""
                                if (token.isNotEmpty()) "Bearer $token" else ""
                            }

                            // ✅ remember로 repo 고정 + tokenProvider 전달
                            val listRepo = remember {
                                ReportRepository(
                                    api = RetrofitClient.reportApi,
                                    tokenProvider = tokenProvider
                                )
                            }

                            val vm: FraudRegInquiryViewModel = viewModel(
                                factory = SimpleFactory {
                                    FraudRegInquiryViewModel(listRepo)
                                }
                            )

                            FraudRegInquiryScreen(
                                navController = navController,
                                showPopup = showPopup,
                                viewModel = vm
                            )
                        }
                    }
                }
            }
        }
    }
}