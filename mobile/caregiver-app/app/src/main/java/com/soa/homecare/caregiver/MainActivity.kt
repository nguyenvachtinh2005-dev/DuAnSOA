package com.soa.homecare.caregiver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.soa.homecare.caregiver.core.network.RetrofitProvider
import com.soa.homecare.caregiver.core.session.SessionManager
import com.soa.homecare.caregiver.core.session.TokenStorage
import com.soa.homecare.caregiver.data.remote.CaregiverLoginApi
import com.soa.homecare.caregiver.data.remote.CaregiverProfileApi
import com.soa.homecare.caregiver.data.repository.CaregiverProfileRepository
import com.soa.homecare.caregiver.data.repository.GatewayCaregiverAuthRepository
import com.soa.homecare.caregiver.navigation.CaregiverAppNavHost
import com.soa.homecare.caregiver.ui.theme.CaregiverDashboardTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CaregiverDashboardTheme {
                val context = LocalContext.current
                val tokenStorage = remember(context) {
                    TokenStorage(context.applicationContext)
                }
                val sessionManager = remember(tokenStorage) {
                    SessionManager(tokenStorage)
                }
                val retrofit = remember(sessionManager) {
                    val client = RetrofitProvider.createOkHttpClient(
                        sessionManager,
                        enableLogging = false
                    )
                    RetrofitProvider.createRetrofit(client)
                }
                val repository = remember(retrofit, sessionManager) {
                    GatewayCaregiverAuthRepository(retrofit.create(CaregiverLoginApi::class.java), sessionManager)
                }
                val profileRepository = remember(retrofit) {
                    CaregiverProfileRepository(retrofit.create(CaregiverProfileApi::class.java))
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    CaregiverAppNavHost(
                        repository = repository,
                        profileRepository = profileRepository,
                        retrofit = retrofit,
                        sessionManager = sessionManager,
                        modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
                    )
                }
            }
        }
    }
}
