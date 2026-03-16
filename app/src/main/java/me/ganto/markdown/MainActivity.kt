package me.ganto.markdown

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import me.ganto.markdown.theme.KeepingTheme
import me.ganto.markdown.navigation.NavGraph

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        enableEdgeToEdge() // 允许内容延伸到系统栏下方
        
        // 安装启动画面
        val splashScreen = installSplashScreen()        
        
        // 立即设置主题，避免白屏
        val window = window
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        
        setContent {
            // 立即应用主题，避免白屏
            val systemDarkTheme = isSystemInDarkTheme()
            
            // 保持启动画面直到数据加载完成
            var keepSplashScreen by remember { mutableStateOf(true) }
            
            LaunchedEffect(Unit) {
                // 延迟一小段时间确保界面完全加载
                kotlinx.coroutines.delay(100)
                keepSplashScreen = false
            }
            
            // 控制启动画面
            splashScreen.setKeepOnScreenCondition { keepSplashScreen }
            
            KeepingTheme(darkTheme = systemDarkTheme) {
                NavGraph()
            }
        }
    }
} 
