package com.soa.homecare.customer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.soa.homecare.customer.navigation.AppNavHost
import com.soa.homecare.customer.ui.theme.CustomerappTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CustomerappTheme {
                AppNavHost()
            }
        }
    }
}