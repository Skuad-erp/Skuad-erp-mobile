package com.webapp.skuad

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.compose.rememberNavController
import com.webapp.skuad.ui.navigation.SkuadNavHost
import com.webapp.skuad.ui.theme.SkuadTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkuadTheme {
                SkuadTheme {
                    val navController = rememberNavController()
                    Scaffold { padding ->
                        SkuadNavHost(navController, Modifier.padding(padding))
                    }
                }
            }
        }
    }
}


@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    SkuadTheme {
        val navController = rememberNavController()
        Scaffold { padding ->
            SkuadNavHost(navController, Modifier.padding(padding))
        }
    }
}