package com.soa.homecare.customer

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.soa.homecare.customer.core.network.RetrofitProvider
import com.soa.homecare.customer.core.session.SessionManager
import com.soa.homecare.customer.core.session.TokenStorage
import com.soa.homecare.customer.feature.booking.data.repository.BookingRepository
import com.soa.homecare.customer.feature.booking.ui.BookingViewModel
import com.soa.homecare.customer.feature.booking.ui.CreateBookingScreen
import com.soa.homecare.customer.feature.profile.data.repository.ProfileRepository
import com.soa.homecare.customer.feature.profile.ui.EditProfileScreen
import com.soa.homecare.customer.feature.profile.ui.ProfileViewModel
import com.soa.homecare.customer.ui.theme.CustomerappTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CustomerappTheme {
                CustomerMainApp()
            }
        }
    }
}

@Composable
fun CustomerMainApp() {
    val context = LocalContext.current

    val bookingViewModel = remember {
        val sessionManager = SessionManager(TokenStorage(context))
        val okHttpClient = RetrofitProvider.createOkHttpClient(sessionManager)
        val retrofit = RetrofitProvider.createRetrofit(okHttpClient)
        val bookingApi = RetrofitProvider.createBookingApi(retrofit)
        BookingViewModel(BookingRepository(bookingApi))
    }

    val profileViewModel = remember {
        val sessionManager = SessionManager(TokenStorage(context))
        val okHttpClient = RetrofitProvider.createOkHttpClient(sessionManager)
        val retrofit = RetrofitProvider.createRetrofit(okHttpClient)
        val profileApi = RetrofitProvider.createProfileApi(retrofit)
        ProfileViewModel(ProfileRepository(profileApi))
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Đặt lịch", "Hồ sơ")

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Text(if (index == 0) "📅" else "👤") },
                        label = { Text(title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (selectedTab) {
                0 -> CreateBookingScreen(
                    viewModel = bookingViewModel,
                    onBookingCreated = { bookingId ->
                        Toast.makeText(
                            context,
                            "Đặt lịch thành công! Mã yêu cầu: $bookingId",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                )
                1 -> EditProfileScreen(
                    viewModel = profileViewModel,
                    onNavigateBack = { selectedTab = 0 }
                )
            }
        }
    }
}