package me.ganto.markdown

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import coil.ImageLoader
import coil.compose.LocalImageLoader
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import me.ganto.markdown.data.local.ConfigStore
import me.ganto.markdown.theme.KeepingTheme
import me.ganto.markdown.navigation.NavGraph
import okhttp3.OkHttpClient

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installSplashScreen()
        enableEdgeToEdge()

        val configStore = ConfigStore(this)
        
        // 创建全局 ImageLoader，它会为每个请求动态获取最新的 Token
        val imageLoader = ImageLoader.Builder(this)
            .okHttpClient {
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val config = runBlocking { configStore.configFlow.first() }
                        val originalRequest = chain.request()
                        val request = originalRequest.newBuilder()
                            .apply {
                                if (originalRequest.url.host == "raw.githubusercontent.com" || originalRequest.url.host == "api.github.com") {
                                    if (!config.token.isNullOrBlank()) {
                                        addHeader("Authorization", "Bearer ${config.token}")
                                    }
                                    addHeader("User-Agent", "MarkdownReader-App")
                                }
                            }
                            .build()
                        chain.proceed(request)
                    }
                    .build()
            }
            .build()

        setContent {
            val isSystemInDarkTheme = isSystemInDarkTheme()
            val isDarkTheme by remember { mutableStateOf(isSystemInDarkTheme) }

            CompositionLocalProvider(LocalImageLoader provides imageLoader) {
                KeepingTheme(darkTheme = isDarkTheme) {
                    NavGraph()
                }
            }
        }
    }
}
