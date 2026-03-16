package me.ganto.markdown.navigation

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import me.ganto.markdown.ui.screen.CommitDetailScreen
import me.ganto.markdown.ui.screen.CommitListScreen
import me.ganto.markdown.ui.screen.ConfigScreen
import me.ganto.markdown.ui.screen.DocumentDetailScreen
import me.ganto.markdown.ui.screen.DocumentListScreen
import me.ganto.markdown.ui.viewmodel.GitHubViewModel
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private const val ROUTE_LIST = "list"
private const val ROUTE_CHANGELOG = "changelog"
private const val ROUTE_CONFIG = "config"
private const val ROUTE_DETAIL = "detail/{path}"
private const val ROUTE_DIFF = "diff/{sha}"

@Composable
fun NavGraph() {
    val activity = LocalContext.current as? Activity
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val viewModel: GitHubViewModel = viewModel()
    
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var lastBackPressAt by remember { mutableStateOf(0L) }

    BackHandler(enabled = true) {
        if (navController.previousBackStackEntry != null) {
            navController.popBackStack()
            return@BackHandler
        }

        val now = System.currentTimeMillis()
        if (now - lastBackPressAt < 2000) {
            activity?.finish()
        } else {
            lastBackPressAt = now
            scope.launch {
                snackbarHostState.showSnackbar("再按一次退出")
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0), // 不在根层级消费 Insets，交给子页面处理
        bottomBar = {
            if (currentRoute == ROUTE_LIST || currentRoute == ROUTE_CHANGELOG || currentRoute == ROUTE_CONFIG) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == ROUTE_LIST,
                        onClick = { 
                            if (currentRoute != ROUTE_LIST) {
                                navController.navigate(ROUTE_LIST) {
                                    popUpTo(ROUTE_LIST) { inclusive = true }
                                }
                            }
                        },
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                        label = { Text("文档") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == ROUTE_CHANGELOG,
                        onClick = { 
                            if (currentRoute != ROUTE_CHANGELOG) {
                                navController.navigate(ROUTE_CHANGELOG) {
                                    popUpTo(ROUTE_LIST)
                                }
                            }
                        },
                        icon = { Icon(Icons.Filled.History, contentDescription = null) },
                        label = { Text("日志") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == ROUTE_CONFIG,
                        onClick = { 
                            if (currentRoute != ROUTE_CONFIG) {
                                navController.navigate(ROUTE_CONFIG) {
                                    popUpTo(ROUTE_LIST)
                                }
                            }
                        },
                        icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        label = { Text("配置") }
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        // NavHost 始终全屏，避免因 BottomBar 出现/消失导致的布局跳动
        NavHost(
            navController = navController,
            startDestination = ROUTE_LIST,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(ROUTE_LIST) {
                DocumentListScreen(
                    viewModel = viewModel,
                    onFileClick = { file ->
                        val encodedPath = URLEncoder.encode(file.path, StandardCharsets.UTF_8.toString())
                        navController.navigate("detail/$encodedPath")
                    },
                    onPathChange = { /* 路径变化已在 ViewModel 中处理 */ },
                    bottomPadding = innerPadding.calculateBottomPadding()
                )
            }
            composable(ROUTE_CHANGELOG) {
                CommitListScreen(
                    viewModel = viewModel,
                    onCommitClick = { commit ->
                        navController.navigate("diff/${commit.sha}")
                    },
                    bottomPadding = innerPadding.calculateBottomPadding()
                )
            }
            composable(ROUTE_CONFIG) {
                ConfigScreen(
                    viewModel = viewModel,
                    bottomPadding = innerPadding.calculateBottomPadding()
                )
            }
            composable(
                route = ROUTE_DETAIL,
                arguments = listOf(navArgument("path") { type = NavType.StringType })
            ) { backStackEntry ->
                val path = backStackEntry.arguments?.getString("path") ?: ""
                DocumentDetailScreen(
                    viewModel = viewModel,
                    filePath = path,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = ROUTE_DIFF,
                arguments = listOf(navArgument("sha") { type = NavType.StringType })
            ) { backStackEntry ->
                val sha = backStackEntry.arguments?.getString("sha") ?: ""
                CommitDetailScreen(
                    viewModel = viewModel,
                    sha = sha,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
