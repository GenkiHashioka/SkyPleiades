package dev.genkichi.skypleiades

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.genkichi.skypleiades.ui.TicketSaleListRoute
import dev.genkichi.skypleiades.ui.theme.SkyPleiadesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkyPleiadesTheme {
                TicketSaleListRoute(onAddClick = {})
            }
        }
    }
}
