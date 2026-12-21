package com.soa.homecare.caregiver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.soa.homecare.caregiver.core.network.AccountApiService
import com.soa.homecare.caregiver.core.network.AuthApiService
import com.soa.homecare.caregiver.core.network.CaregiverApiService
import com.soa.homecare.caregiver.core.network.RetrofitProvider
import com.soa.homecare.caregiver.core.session.SessionManager
import com.soa.homecare.caregiver.core.session.TokenStorage
import com.soa.homecare.caregiver.data.repository.RemoteCaregiverAuthRepository
import com.soa.homecare.caregiver.navigation.AppNavHost
import com.soa.homecare.caregiver.ui.theme.CaregiverDashboardTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CaregiverDashboardTheme(darkTheme = false) {
                val context = LocalContext.current
                val tokenStorage = remember(context) {
                    TokenStorage(context.applicationContext)
                }
                val sessionManager = remember(tokenStorage) {
                    SessionManager(tokenStorage)
                }
                val okHttpClient = remember(sessionManager) {
                    RetrofitProvider.createOkHttpClient(
                        sessionManager = sessionManager,
                        enableLogging = BuildConfig.DEBUG,
                        clearSessionOnUnauthorized = true
                    )
                }
                val retrofit = remember(okHttpClient) {
                    RetrofitProvider.createRetrofit(okHttpClient = okHttpClient)
                }
                val authApi = remember(retrofit) {
                    retrofit.create(AuthApiService::class.java)
                }
                val accountApi = remember(retrofit) {
                    retrofit.create(AccountApiService::class.java)
                }
                val caregiverApi = remember(retrofit) {
                    retrofit.create(CaregiverApiService::class.java)
                }
                val repository = remember(context, authApi, accountApi, caregiverApi, sessionManager) {
                    RemoteCaregiverAuthRepository(
                        context = context.applicationContext,
                        authApi = authApi,
                        accountApi = accountApi,
                        caregiverApi = caregiverApi,
                        sessionManager = sessionManager
                    )
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AppNavHost(
                        repository = repository,
                        sessionManager = sessionManager,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}