package dev.genkichi.skypleiades

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import dev.genkichi.skypleiades.ui.TicketSaleListRoute
import dev.genkichi.skypleiades.ui.theme.SkyPleiadesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkyPleiadesTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    TicketSaleListRoute(
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}
