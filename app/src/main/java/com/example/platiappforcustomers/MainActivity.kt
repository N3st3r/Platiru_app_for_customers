package com.example.platiappforcustomers

import android.Manifest
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.platiappforcustomers.core.storage.AppSettingsStorage
import com.example.platiappforcustomers.domain.model.AppSettings
import com.example.platiappforcustomers.domain.model.AppThemeMode
import com.example.platiappforcustomers.domain.repository.AuthRepository
import com.example.platiappforcustomers.presentation.auth.AuthScreen
import com.example.platiappforcustomers.presentation.dashboard.DashboardScreen
import com.example.platiappforcustomers.presentation.products.ProductsScreen
import com.example.platiappforcustomers.ui.theme.PlatiappforcustomersTheme
import com.example.platiappforcustomers.worker.SalesSyncWorker
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

private enum class MainTab(val title: String, val shortTitle: String, val icon: ImageVector) {
    DASHBOARD("Финансы", "Финансы", Icons.Rounded.Home),
    PRODUCTS("Товары и их себестоимость", "Товары", Icons.Rounded.ShoppingCart)
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var settingsStorage: AppSettingsStorage

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settings by settingsStorage.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())

            val useDarkTheme = when (settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            PlatiappforcustomersTheme(darkTheme = useDarkTheme, dynamicColor = false) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {

                    var isAuthorized by remember {
                        mutableStateOf<Boolean?>(null)
                    }

                    var currentTab by rememberSaveable {
                        mutableStateOf(MainTab.DASHBOARD)
                    }

                    val coroutineScope = rememberCoroutineScope()

                    val isLandscape =
                        LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

                    LaunchedEffect(Unit) {
                        isAuthorized = authRepository.hasSavedCredentials()
                    }

                    when (isAuthorized) {
                        null -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }

                        false -> {
                            AuthScreen(onAuthorized = { isAuthorized = true })
                        }

                        true -> {

                            val context = LocalContext.current
                            val permissionLauncher = rememberLauncherForActivityResult(
                                contract = ActivityResultContracts.RequestPermission(),
                                onResult = {}
                            )

                            LaunchedEffect(settings.syncInterval) {
                                SalesSyncWorker.schedule(context, settings.syncInterval)
                            }

                            val onLogout: () -> Unit = {
                                coroutineScope.launch {
                                    authRepository.logout()
                                    isAuthorized = false
                                }
                            }

                            Scaffold(
                                containerColor = MaterialTheme.colorScheme.background,
                                bottomBar = {
                                    if (!isLandscape) {
                                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                            MainTab.entries.forEach { tab ->
                                                NavigationBarItem(
                                                    selected = currentTab == tab,
                                                    onClick = { currentTab = tab },
                                                    icon = {
                                                        Icon(
                                                            imageVector = tab.icon,
                                                            contentDescription = tab.title
                                                        )
                                                    },
                                                    label = { Text(tab.title) }
                                                )
                                            }
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    if (isLandscape) {
                                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                            MainTab.entries.forEach { tab ->
                                                NavigationRailItem(
                                                    selected = currentTab == tab,
                                                    onClick = { currentTab = tab },
                                                    icon = {
                                                        Icon(
                                                            imageVector = tab.icon,
                                                            contentDescription = tab.shortTitle
                                                        )
                                                    },
                                                    label = { Text(tab.shortTitle) }
                                                )
                                            }
                                        }
                                    }

                                    Box(modifier = Modifier.weight(1f)) {
                                        when (currentTab) {
                                            MainTab.DASHBOARD -> DashboardScreen(onLogout = onLogout)
                                            MainTab.PRODUCTS -> ProductsScreen()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
