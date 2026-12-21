package com.soa.homecare.customer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.soa.homecare.customer.core.network.AuthApiService
import com.soa.homecare.customer.core.network.RetrofitProvider
import com.soa.homecare.customer.core.session.SessionManager
import com.soa.homecare.customer.core.session.TokenStorage
import com.soa.homecare.customer.data.repository.RemoteAuthRepository
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import com.soa.homecare.customer.navigation.AppNavHost
import com.soa.homecare.customer.ui.theme.CustomerappTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as? CustomerApplication
        val tokenStorage = app?.tokenStorage ?: TokenStorage(applicationContext)
        val sessionManager = app?.sessionManager ?: SessionManager(tokenStorage)

        val okHttpClient = RetrofitProvider.createOkHttpClient(
            sessionManager = sessionManager,
            enableLogging = true,
            clearSessionOnUnauthorized = false
        )
        val retrofit = RetrofitProvider.createRetrofit(okHttpClient)
        val authApiService = retrofit.create(AuthApiService::class.java)

        val authRepository = RemoteAuthRepository(
            apiService = authApiService,
            sessionManager = sessionManager
        )

        setContent {
            CustomerappTheme(dynamicColor = false) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavHost(
                        authRepository = authRepository,
                        sessionManager = sessionManager
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    CustomerappTheme {
        Greeting("Android")
    }
}