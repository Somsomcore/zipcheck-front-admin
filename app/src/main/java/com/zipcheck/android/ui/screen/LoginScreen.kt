package com.zipcheck.android.ui.screen

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.material3.Divider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.kakao.sdk.common.model.ClientError
import com.kakao.sdk.common.model.ClientErrorCause
import com.zipcheck.android.R
import com.kakao.sdk.user.UserApiClient
import com.navercorp.nid.NaverIdLoginSDK
import com.navercorp.nid.oauth.OAuthLoginCallback
import com.zipcheck.android.ui.network.AuthService
import com.zipcheck.android.ui.network.RetrofitClient
import kotlinx.coroutines.launch
import retrofit2.Call
import retrofit2.Response

@Composable
fun LoginScreen(navController: NavController) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val service = RetrofitClient.authService
    // NameInputScreen으로부터 결과를 받아서 처리하는 부분
    val signupResult = navController.currentBackStackEntry
        ?.savedStateHandle
        ?.getLiveData<String>("signup_result_key")?.observeAsState()

    LaunchedEffect(signupResult?.value) {
        if (signupResult?.value == "success") {
            scope.launch {
                snackbarHostState.showSnackbar("회원가입이 완료되었습니다. 로그인을 진행해 주세요.")
            }
            navController.currentBackStackEntry?.savedStateHandle?.remove<String>("signup_result_key")
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = Color.White
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 상단 뒤로가기 아이콘
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_back),
                        contentDescription = "Back"
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // 로고
            Image(
                painter = painterResource(id = R.drawable.login_icon),
                contentDescription = "App Logo",
                modifier = Modifier.size(180.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 로그인 / 회원가입 텍스트 + 구분선
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Divider(modifier = Modifier.weight(1f), color = Color.Gray, thickness = 1.dp)
                Text(
                    text = "로그인 / 회원가입",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                Divider(modifier = Modifier.weight(1f), color = Color.Gray, thickness = 1.dp)
            }

            Spacer(modifier = Modifier.height(40.dp))

            Image(
                painter = painterResource(id = R.drawable.icon_kakao),
                contentDescription = "카카오 로그인",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clickable {
                        // ✅ 실제 로그인 대신 바로 fraudRegInquiry로 이동
                        navController.navigate("fraudRegInquiry?showPopup=false") {
                            launchSingleTop = true
                            popUpTo("login_screen") { inclusive = true }
                        }
                    }
            )


            Spacer(modifier = Modifier.height(16.dp))

            Image(
                painter = painterResource(id = R.drawable.icon_naver),
                contentDescription = "네이버 로그인",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clickable {
                        // ✅ 네이버 로그인도 그냥 바로 fraudRegInquiry로 이동
                        navController.navigate("fraudRegInquiry?showPopup=false") {
                            launchSingleTop = true
                            popUpTo("login_screen") { inclusive = true }
                        }
                    }
            )

            Spacer(modifier = Modifier.weight(2f)) // 화면 하단과 버튼 사이 여유 공간
        }
    }
}