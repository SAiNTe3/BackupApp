package com.example.backup

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.backup.network.MyViewModel
import com.example.backup.ui.theme.BackupTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BackupTheme {
                BackupApp()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}

@PreviewScreenSizes
@Composable
fun BackupApp() {
    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.HOME) }
    var settings by remember { mutableStateOf(Settings(3,false))}
    val onSettingsChange:(Settings)->Unit={
        newSettings->settings=newSettings
    }
    val viewModel: MyViewModel = viewModel()

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppDestinations.entries.forEach {
                item(
                    icon = {
                        Icon(
                            it.icon,
                            contentDescription = it.label
                        )
                    },
                    label = { Text(it.label) },
                    selected = it == currentDestination,
                    onClick = { currentDestination = it }
                )
            }
        }
    ) {
        when(currentDestination){
            AppDestinations.HOME -> {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    HomePage(modifier = Modifier.padding(innerPadding),settings,viewModel,onSettingsChange)
                }
            }
            AppDestinations.CLOUD -> {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    CloudPage(modifier = Modifier.padding(innerPadding),viewModel)
                }
            }
            AppDestinations.SETTINGS -> {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    SettingsPage(modifier = Modifier.padding(innerPadding),onSettingsChange,settings,viewModel)
                }
            }
        }
    }
}

enum class AppDestinations(
    val label: String,
    val icon: ImageVector,
) {
    HOME("首页", Icons.Default.Home),
    CLOUD("云端", Icons.Default.Favorite),
    SETTINGS("设置", Icons.Default.Settings),
}



