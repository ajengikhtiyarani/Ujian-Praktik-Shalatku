package com.example.shalatku

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.filled.Menu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.shalatku.data.DatabaseProvider
import com.example.shalatku.data.LocationProvider
import com.example.shalatku.data.ShalatkuSettingsRepository
import com.example.shalatku.ui.theme.ShalatkuTheme

private const val EXPANDED_WIDTH_DP = 840
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShalatkuTheme {
                ShalatkuApp()
            }
        }
    }
}
private fun shalatkuViewModelFactory(context: android.content.Context): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val dao = DatabaseProvider.getDatabase(context).prayerLogDao()
            val settingsRepository = ShalatkuSettingsRepository(context)
            val locationProvider = LocationProvider(context)
            return ShalatkuViewModel(dao, settingsRepository, settingsRepository, locationProvider) as T
        }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShalatkuApp() {
    val context = LocalContext.current
    val viewModel: ShalatkuViewModel = viewModel(factory = shalatkuViewModelFactory(context))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val expanded = LocalConfiguration.current.screenWidthDp >= EXPANDED_WIDTH_DP
    var locationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        locationGranted = granted
        if (granted) {
            viewModel.onEvent(ShalatkuEvent.DataLoadRequested)
            viewModel.onEvent(ShalatkuEvent.QiblaLoadRequested)
        }
    }
    LaunchedEffect(Unit) {
        if (!locationGranted) {
            permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        viewModel.onEvent(ShalatkuEvent.DataLoadRequested)
        viewModel.onEvent(ShalatkuEvent.QiblaLoadRequested)
    }

    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val showBottomBar = destination?.hasRoute<PrayerDetail>() != true &&
        destination?.hasRoute<Settings>() != true

    Scaffold(
        topBar = {
            if (destination?.hasRoute<Home>() == true || destination == null) {
                TopAppBar(
                    title = { Text("Shalatku") },
                    navigationIcon = {
                        IconButton(onClick = { navController.navigate(Settings) }) {
                            Icon(Icons.Default.Menu, contentDescription = "Settings menu")
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = destination?.hasRoute<Home>() == true,
                        onClick = { navController.navigateToTopLevel(Home) },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = destination?.hasRoute<Tracker>() == true,
                        onClick = { navController.navigateToTopLevel(Tracker) },
                        icon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                        label = { Text("Tracker") }
                    )
                    NavigationBarItem(
                        selected = destination?.hasRoute<Tasbih>() == true,
                        onClick = { navController.navigateToTopLevel(Tasbih) },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        label = { Text("Tasbih") }
                    )
                    NavigationBarItem(
                        selected = destination?.hasRoute<Qibla>() == true,
                        onClick = { navController.navigateToTopLevel(Qibla) },
                        icon = { Icon(Icons.Default.Explore, contentDescription = null) },
                        label = { Text("Qibla") }
                    )
                    NavigationBarItem(
                        selected = destination?.hasRoute<Log>() == true,
                        onClick = { navController.navigateToTopLevel(Log) },
                        icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
                        label = { Text("Log") }
                    )
                }
            }
        }
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        NavHost(navController = navController, startDestination = Home, modifier = contentModifier) {
            composable<Home> {
                HomeScreen(
                    prayers = uiState.prayers,
                    selectedDay = uiState.selectedDay,
                    onSelectDay = { viewModel.onEvent(ShalatkuEvent.DaySelected(it)) },
                    isLoading = uiState.isLoading,
                    errorMessage = uiState.errorMessage,
                    reminder = uiState.reminder,
                    locationName = uiState.locationName,
                    locationCoords = uiState.locationCoords,
                    isUpdatingLocation = uiState.isUpdatingLocation,
                    onRefreshLocation = { viewModel.onEvent(ShalatkuEvent.RefreshLocationRequested) },
                    onRetry = { viewModel.onEvent(ShalatkuEvent.DataLoadRequested) },
                    expanded = expanded
                )
            }
            composable<Tracker> {
                TrackerScreen(
                    prayers = uiState.prayers,
                    donePrayers = uiState.donePrayers,
                    doneCount = uiState.doneCount,
                    onToggle = { viewModel.onEvent(ShalatkuEvent.PrayerToggled(it)) },
                    onClear = { viewModel.onEvent(ShalatkuEvent.PrayersCleared) },
                    onPrayerClick = { name -> navController.navigate(PrayerDetail(name)) }
                )
            }
            composable<Tasbih> {
                TasbihScreen(
                    count = uiState.tasbihCount,
                    rounds = uiState.completedRounds,
                    roundSize = uiState.roundSize,
                    onIncrement = { viewModel.onEvent(ShalatkuEvent.TasbihIncremented) },
                    onReset = { viewModel.onEvent(ShalatkuEvent.TasbihReset) },
                    onSelectRoundSize = { viewModel.onEvent(ShalatkuEvent.RoundSizeSelected(it)) }
                )
            }
            composable<Qibla> {
                QiblaScreen(
                    direction = uiState.qiblaDirection,
                    errorMessage = uiState.errorMessage,
                    onRetry = { viewModel.onEvent(ShalatkuEvent.QiblaLoadRequested) }
                )
            }
            composable<Log> {
                LogScreen(cells = uiState.weekLog)
            }
            composable<Settings> {
                SettingsScreen(
                    madhab = uiState.madhab,
                    calculationMethod = uiState.calculationMethod,
                    adzanNotificationsEnabled = uiState.adzanNotificationsEnabled,
                    onMadhabSelected = { viewModel.onEvent(ShalatkuEvent.MadhabSelected(it)) },
                    onCalculationMethodSelected = { viewModel.onEvent(ShalatkuEvent.CalculationMethodSelected(it)) },
                    onAdzanNotificationsToggled = { viewModel.onEvent(ShalatkuEvent.AdzanNotificationsToggled(it)) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable<PrayerDetail> { backStackEntry ->
                val route = backStackEntry.toRoute<PrayerDetail>()
                PrayerDetailScreen(
                    prayer = getPrayerByName(uiState.prayers, route.name),
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
private fun NavController.navigateToTopLevel(route: Any) {
    navigate(route) {
        popUpTo(Home) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
