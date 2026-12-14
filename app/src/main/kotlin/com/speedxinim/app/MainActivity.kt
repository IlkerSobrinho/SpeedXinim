package com.speedxinim.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.speedxinim.app.ui.SpeedXinimViewModel
import com.speedxinim.app.ui.screens.AboutUpdatesScreen
import com.speedxinim.app.ui.screens.HealthCheckScreen
import com.speedxinim.app.ui.screens.HomeBoostScreen
import com.speedxinim.app.ui.screens.SpeedTestScreen
import com.speedxinim.app.ui.theme.SpeedXinimTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SpeedXinimTheme {
                SpeedXinimApp()
            }
        }
    }
}

private data class NavTab(
    val label: String,
    val icon: ImageVector
)

@Composable
fun SpeedXinimApp(
    viewModel: SpeedXinimViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDashboard()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val tabs = listOf(
        NavTab("Respiro", Icons.Rounded.AutoAwesome),
        NavTab("Check-up", Icons.Rounded.HealthAndSafety),
        NavTab("Internet", Icons.Rounded.Speed),
        NavTab("Sobre", Icons.Rounded.Info)
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> HomeBoostScreen(
                    state = state,
                    onRefreshClick = viewModel::refreshDashboard,
                    onRequestUsagePermission = viewModel::openUsageAccessSettings,
                    onOpenAppSettings = viewModel::openAppSettings
                )
                1 -> HealthCheckScreen(
                    state = state,
                    onRunCheckup = viewModel::runHealthCheckup,
                    onOpenAppSettings = viewModel::openAppSettings,
                    onTrustApp = viewModel::trustApp,
                    onUntrustApp = viewModel::untrustApp
                )
                2 -> SpeedTestScreen(
                    state = state,
                    onStartTest = viewModel::startSpeedTest,
                    onClearHistory = viewModel::clearSpeedHistory
                )
                3 -> AboutUpdatesScreen(
                    state = state,
                    onCheckUpdates = viewModel::checkUpdates
                )
            }
        }
    }
}
