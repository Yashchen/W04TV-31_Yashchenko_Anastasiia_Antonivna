package ua.kpi.powerquality.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ua.kpi.powerquality.ui.navigation.Routes
import ua.kpi.powerquality.ui.screens.HistoryScreen
import ua.kpi.powerquality.ui.screens.EnergyObjectsMapScreen
import ua.kpi.powerquality.ui.screens.MeasurementFormScreen
import ua.kpi.powerquality.viewmodel.AuthState
import ua.kpi.powerquality.viewmodel.PowerQualityViewModel

/** Граф навігації: welcome → auth/register → dashboard → history/form. */
@Composable
fun PowerQualityApp(viewModel: PowerQualityViewModel) {
    val navController = rememberNavController()
    val measurements by viewModel.measurements.collectAsState()
    val visibleMeasurements by viewModel.visibleMeasurements.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val selectedSort by viewModel.selectedSort.collectAsState()
    val refreshMessage by viewModel.refreshMessage.collectAsState()
    val isRemoteLoading by viewModel.isRemoteLoading.collectAsState()
    val authState by viewModel.authState.collectAsState()
    val liveTelemetryState by viewModel.liveTelemetry.collectAsState()
    val visibleEnergyObjects by viewModel.visibleEnergyObjects.collectAsState()
    val energySearchQuery by viewModel.energySearchQuery.collectAsState()
    val energyTypeFilter by viewModel.energyTypeFilter.collectAsState()
    val energyStatusFilter by viewModel.energyStatusFilter.collectAsState()
    val energySort by viewModel.energySort.collectAsState()
    val selectedEnergyObjectId by viewModel.selectedEnergyObjectId.collectAsState()

    LaunchedEffect(authState) {
        if (authState is AuthState.Authenticated) viewModel.startLiveTelemetry()
    }

    NavHost(navController = navController, startDestination = Routes.WELCOME) {
        composable(Routes.WELCOME) {
            WelcomeScreen(onContinue = { navController.navigate(Routes.AUTH) })
        }
        composable(Routes.AUTH) {
            LaunchedEffect(authState) {
                if (authState is AuthState.Authenticated) {
                    navController.navigate(Routes.DASHBOARD) {
                        popUpTo(Routes.AUTH) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            AuthScreen(
                isLoading = authState is AuthState.Loading,
                errorMessage = (authState as? AuthState.Error)?.message,
                onLogin = viewModel::login,
                onNavigateToRegister = {
                    viewModel.clearAuthState()
                    navController.navigate(Routes.REGISTER)
                }
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(
                onNavigateToLogin = { navController.popBackStack(Routes.AUTH, inclusive = false) }
            )
        }
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                measurements = measurements,
                accountLabel = (authState as? AuthState.Authenticated)?.let {
                    "${it.displayName} • роль: ${it.role}"
                },
                refreshMessage = refreshMessage,
                onRefresh = { viewModel.refreshDemoMeasurement() },
                onAddMeasurement = { navController.navigate(Routes.measurementForm()) },
                onOpenHistory = { navController.navigate(Routes.HISTORY) },
                onOpenEnergyObjects = { navController.navigate(Routes.ENERGY_OBJECTS) },
                liveTelemetryState = liveTelemetryState,
                onStartLiveTelemetry = viewModel::startLiveTelemetry,
                onStopLiveTelemetry = viewModel::stopLiveTelemetry,
                onSignOut = {
                    viewModel.logout()
                    navController.navigate(Routes.AUTH) {
                        popUpTo(Routes.DASHBOARD) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(Routes.ENERGY_OBJECTS) {
            EnergyObjectsMapScreen(
                objects = visibleEnergyObjects,
                searchQuery = energySearchQuery,
                typeFilter = energyTypeFilter,
                statusFilter = energyStatusFilter,
                sortOption = energySort,
                selectedObjectId = selectedEnergyObjectId,
                onSearchChange = viewModel::setEnergySearchQuery,
                onTypeFilterChange = viewModel::setEnergyTypeFilter,
                onStatusFilterChange = viewModel::setEnergyStatusFilter,
                onSortChange = viewModel::setEnergySort,
                onObjectSelected = viewModel::selectEnergyObject,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.HISTORY) {
            HistoryScreen(
                measurements = visibleMeasurements,
                selectedFilter = selectedFilter,
                selectedSort = selectedSort,
                isRemoteLoading = isRemoteLoading,
                refreshMessage = refreshMessage,
                onFilterChange = viewModel::setFilter,
                onSortChange = viewModel::setSort,
                onRefresh = viewModel::refreshFromRemote,
                onAdd = { navController.navigate(Routes.measurementForm()) },
                onEdit = { id -> navController.navigate(Routes.measurementForm(id)) },
                onDelete = viewModel::deleteMeasurement,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Routes.MEASUREMENT_FORM,
            arguments = listOf(navArgument(Routes.ARG_MEASUREMENT_ID) {
                type = NavType.LongType
                defaultValue = 0L
            })
        ) { entry ->
            val id = entry.arguments?.getLong(Routes.ARG_MEASUREMENT_ID)?.takeIf { it > 0L }
            MeasurementFormScreen(
                viewModel = viewModel,
                measurementId = id,
                onSaved = { navController.popBackStack() },
                onCancel = { navController.popBackStack() }
            )
        }
    }
}
