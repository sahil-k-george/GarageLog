package com.sahil.vehicletracker.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sahil.vehicletracker.VehicleTrackerApp
import com.sahil.vehicletracker.ui.screens.dashboard.DashboardScreen
import com.sahil.vehicletracker.ui.screens.dashboard.DashboardViewModel
import com.sahil.vehicletracker.ui.screens.documents.AddEditDocumentScreen
import com.sahil.vehicletracker.ui.screens.documents.AddEditDocumentViewModel
import com.sahil.vehicletracker.ui.screens.documents.DocumentDetailScreen
import com.sahil.vehicletracker.ui.screens.documents.DocumentDetailViewModel
import com.sahil.vehicletracker.ui.screens.documents.DocumentListScreen
import com.sahil.vehicletracker.ui.screens.documents.DocumentListViewModel
import com.sahil.vehicletracker.ui.screens.documents.DocumentTypesScreen
import com.sahil.vehicletracker.ui.screens.documents.DocumentTypesViewModel
import com.sahil.vehicletracker.ui.screens.export.ExportScreen
import com.sahil.vehicletracker.ui.screens.export.ExportViewModel
import com.sahil.vehicletracker.ui.screens.legal.AboutScreen
import com.sahil.vehicletracker.ui.screens.legal.ContactSupportScreen
import com.sahil.vehicletracker.ui.screens.legal.LegalContent
import com.sahil.vehicletracker.ui.screens.legal.LegalDocumentScreen
import com.sahil.vehicletracker.ui.screens.legal.LegalHubScreen
import com.sahil.vehicletracker.ui.screens.legal.OpenSourceLicencesScreen
import com.sahil.vehicletracker.ui.screens.maintenance.AddEditMaintenanceRecordScreen
import com.sahil.vehicletracker.ui.screens.maintenance.AddEditMaintenanceRecordViewModel
import com.sahil.vehicletracker.ui.screens.maintenance.MaintenanceCategoriesScreen
import com.sahil.vehicletracker.ui.screens.maintenance.MaintenanceCategoriesViewModel
import com.sahil.vehicletracker.ui.screens.maintenance.MaintenanceDetailScreen
import com.sahil.vehicletracker.ui.screens.maintenance.MaintenanceDetailViewModel
import com.sahil.vehicletracker.ui.screens.maintenance.MaintenanceOverviewScreen
import com.sahil.vehicletracker.ui.screens.maintenance.MaintenanceOverviewViewModel
import com.sahil.vehicletracker.ui.screens.maintenance.MaintenanceScheduleConfigScreen
import com.sahil.vehicletracker.ui.screens.maintenance.MaintenanceScheduleConfigViewModel
import com.sahil.vehicletracker.ui.screens.odometer.OdometerManagementScreen
import com.sahil.vehicletracker.ui.screens.odometer.OdometerManagementViewModel
import com.sahil.vehicletracker.ui.screens.settings.BackupRestoreScreen
import com.sahil.vehicletracker.ui.screens.settings.BackupRestoreViewModel
import com.sahil.vehicletracker.ui.screens.settings.CalendarSettingsScreen
import com.sahil.vehicletracker.ui.screens.settings.CalendarSettingsViewModel
import com.sahil.vehicletracker.ui.screens.settings.NotificationPreferencesScreen
import com.sahil.vehicletracker.ui.screens.settings.NotificationPreferencesViewModel
import com.sahil.vehicletracker.ui.screens.settings.SettingsScreen
import com.sahil.vehicletracker.ui.screens.settings.SettingsViewModel
import com.sahil.vehicletracker.ui.screens.vehicles.AddEditVehicleScreen
import com.sahil.vehicletracker.ui.screens.vehicles.AddEditVehicleViewModel
import com.sahil.vehicletracker.ui.screens.vehicles.VehicleDetailScreen
import com.sahil.vehicletracker.ui.screens.vehicles.VehicleDetailViewModel
import com.sahil.vehicletracker.ui.screens.vehicles.VehicleListScreen
import com.sahil.vehicletracker.ui.screens.vehicles.VehicleListViewModel

sealed class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Dashboard : TopLevelDestination("dashboard", "Dashboard", Icons.Rounded.Dashboard)
    data object Vehicles : TopLevelDestination("vehicles", "Vehicles", Icons.Rounded.DirectionsCar)
    data object Documents : TopLevelDestination("documents", "Documents", Icons.Rounded.Description)
    data object Maintenance : TopLevelDestination("maintenance", "Service", Icons.Rounded.Build)
}

object Routes {
    const val SETTINGS = "settings"
    const val VEHICLE_FORM = "vehicle/form?vehicleId={vehicleId}"
    const val VEHICLE_DETAIL = "vehicle/{vehicleId}"
    const val VEHICLE_ODOMETER = "vehicle/{vehicleId}/odometer"
    const val DOCUMENT_FORM = "document/form?documentId={documentId}&vehicleId={vehicleId}"
    const val DOCUMENT_DETAIL = "document/{documentId}"
    const val DOCUMENT_TYPES = "settings/document-types"
    const val MAINTENANCE_SCHEDULE = "maintenance/schedule?scheduleId={scheduleId}&vehicleId={vehicleId}"
    const val MAINTENANCE_RECORD_FORM = "maintenance/record/form?recordId={recordId}&vehicleId={vehicleId}&categoryId={categoryId}"
    const val MAINTENANCE_DETAIL = "maintenance/record/{recordId}"
    const val MAINTENANCE_CATEGORIES = "settings/maintenance-categories"
    const val NOTIFICATION_PREFERENCES = "settings/notifications"
    const val BACKUP_RESTORE = "settings/backup-restore"
    const val EXPORT = "settings/export?vehicleId={vehicleId}"
    const val CALENDAR_SETTINGS = "settings/calendar"
    const val LEGAL_HUB = "settings/legal"
    const val LEGAL_TERMS = "settings/legal/terms"
    const val LEGAL_PRIVACY = "settings/legal/privacy"
    const val LEGAL_DISCLAIMER = "settings/legal/disclaimer"
    const val LEGAL_CREDITS = "settings/legal/credits"
    const val LEGAL_LICENCES = "settings/legal/licences"
    const val LEGAL_ABOUT = "settings/legal/about"
    const val LEGAL_SUPPORT = "settings/legal/support"

    fun vehicleForm(vehicleId: Long = 0L): String = "vehicle/form?vehicleId=$vehicleId"
    fun vehicleDetail(vehicleId: Long): String = "vehicle/$vehicleId"
    fun vehicleOdometer(vehicleId: Long): String = "vehicle/$vehicleId/odometer"
    fun documentForm(documentId: Long = 0L, vehicleId: Long = 0L): String =
        "document/form?documentId=$documentId&vehicleId=$vehicleId"
    fun documentDetail(documentId: Long): String = "document/$documentId"
    fun maintenanceSchedule(scheduleId: Long = 0L, vehicleId: Long = 0L): String =
        "maintenance/schedule?scheduleId=$scheduleId&vehicleId=$vehicleId"
    fun maintenanceRecordForm(recordId: Long = 0L, vehicleId: Long = 0L, categoryId: Long = 0L): String =
        "maintenance/record/form?recordId=$recordId&vehicleId=$vehicleId&categoryId=$categoryId"
    fun maintenanceDetail(recordId: Long): String = "maintenance/record/$recordId"
    fun export(vehicleId: Long = 0L): String = "settings/export?vehicleId=$vehicleId"
}

private val topLevelDestinations = listOf(
    TopLevelDestination.Dashboard,
    TopLevelDestination.Vehicles,
    TopLevelDestination.Documents,
    TopLevelDestination.Maintenance
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageLogAppShell(
    pendingRoute: String? = null,
    onPendingRouteConsumed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = (context.applicationContext as VehicleTrackerApp).container

    val navController = rememberNavController()
    LaunchedEffect(pendingRoute) {
        if (!pendingRoute.isNullOrBlank()) {
            navController.navigate(pendingRoute) {
                launchSingleTop = true
            }
            onPendingRouteConsumed()
        }
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val routePattern = currentDestination?.route

    val isTopLevel = topLevelDestinations.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    }

    val currentTitle = when (routePattern) {
        TopLevelDestination.Dashboard.route -> "GarageLog"
        TopLevelDestination.Vehicles.route -> "Vehicles"
        TopLevelDestination.Documents.route -> "Documents"
        TopLevelDestination.Maintenance.route -> "Maintenance"
        Routes.SETTINGS -> "Settings"
        Routes.VEHICLE_FORM -> {
            val editId = navBackStackEntry?.arguments?.getLong("vehicleId") ?: 0L
            if (editId > 0L) "Edit Vehicle" else "Add Vehicle"
        }
        Routes.VEHICLE_DETAIL -> "Vehicle Details"
        Routes.VEHICLE_ODOMETER -> "Odometer"
        Routes.DOCUMENT_FORM -> {
            val editId = navBackStackEntry?.arguments?.getLong("documentId") ?: 0L
            if (editId > 0L) "Edit Document" else "Add Document"
        }
        Routes.DOCUMENT_DETAIL -> "Document Details"
        Routes.DOCUMENT_TYPES -> "Document Categories"
        Routes.MAINTENANCE_SCHEDULE -> {
            val editId = navBackStackEntry?.arguments?.getLong("scheduleId") ?: 0L
            if (editId > 0L) "Edit Schedule" else "Add Schedule"
        }
        Routes.MAINTENANCE_RECORD_FORM -> {
            val editId = navBackStackEntry?.arguments?.getLong("recordId") ?: 0L
            if (editId > 0L) "Edit Service Record" else "Log Maintenance"
        }
        Routes.MAINTENANCE_DETAIL -> "Service Details"
        Routes.MAINTENANCE_CATEGORIES -> "Maintenance Categories"
        Routes.NOTIFICATION_PREFERENCES -> "Notification Preferences"
        Routes.BACKUP_RESTORE -> "Backup & Restore"
        Routes.EXPORT -> "Export Reports & Data"
        Routes.CALENDAR_SETTINGS -> "Calendar Integration"
        Routes.LEGAL_HUB -> "Legal & Information"
        Routes.LEGAL_TERMS -> "Terms & Conditions"
        Routes.LEGAL_PRIVACY -> "Privacy Policy"
        Routes.LEGAL_DISCLAIMER -> "Application Disclaimer"
        Routes.LEGAL_CREDITS -> "Credits & Acknowledgements"
        Routes.LEGAL_LICENCES -> "Open-Source Licences"
        Routes.LEGAL_ABOUT -> "About GarageLog"
        Routes.LEGAL_SUPPORT -> "Contact & Support"
        else -> "GarageLog"
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            val isDashboard = routePattern == TopLevelDestination.Dashboard.route
            TopAppBar(
                title = {
                    if (isDashboard) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsCar,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = currentTitle,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Text(
                            text = currentTitle,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isTopLevel) {
                        MaterialTheme.colorScheme.background
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                navigationIcon = {
                    if (!isTopLevel) {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Navigate back"
                            )
                        }
                    }
                },
                actions = {
                    if (isTopLevel) {
                        IconButton(onClick = { navController.navigate(Routes.SETTINGS) }) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (isTopLevel) {
                Column {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        val navItemColors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        topLevelDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                colors = navItemColors,
                                icon = { Icon(imageVector = dest.icon, contentDescription = dest.label) },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(TopLevelDestination.Dashboard.route) {
                val vm: DashboardViewModel = viewModel(
                    factory = DashboardViewModel.factory(
                        container.vehicleRepository,
                        container.documentRepository,
                        container.maintenanceRepository,
                        container.preferencesManager
                    )
                )
                DashboardScreen(
                    viewModel = vm,
                    onAddVehicle = { navController.navigate(Routes.vehicleForm()) },
                    onVehicleClick = { id -> navController.navigate(Routes.vehicleDetail(id)) },
                    onViewAllVehicles = {
                        navController.navigate(TopLevelDestination.Vehicles.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onDocumentClick = { id -> navController.navigate(Routes.documentDetail(id)) },
                    onViewAllDocuments = {
                        navController.navigate(TopLevelDestination.Documents.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onScheduleClick = { id -> navController.navigate(Routes.maintenanceSchedule(scheduleId = id)) },
                    onRecordClick = { id -> navController.navigate(Routes.maintenanceDetail(id)) },
                    onViewAllMaintenance = {
                        navController.navigate(TopLevelDestination.Maintenance.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable(TopLevelDestination.Vehicles.route) {
                val vm: VehicleListViewModel = viewModel(
                    factory = VehicleListViewModel.factory(
                        container.vehicleRepository,
                        container.preferencesManager
                    )
                )
                VehicleListScreen(
                    viewModel = vm,
                    onAddVehicle = { navController.navigate(Routes.vehicleForm()) },
                    onVehicleClick = { id -> navController.navigate(Routes.vehicleDetail(id)) }
                )
            }

            composable(
                route = Routes.VEHICLE_FORM,
                arguments = listOf(navArgument("vehicleId") { type = NavType.LongType; defaultValue = 0L })
            ) { backStackEntry ->
                val vehicleId = backStackEntry.arguments?.getLong("vehicleId") ?: 0L
                val vm: AddEditVehicleViewModel = viewModel(
                    factory = AddEditVehicleViewModel.factory(
                        vehicleId = vehicleId,
                        vehicleRepository = container.vehicleRepository,
                        attachmentManager = container.attachmentManager,
                        preferencesManager = container.preferencesManager,
                        vehicleImageProvider = container.vehicleImageProvider
                    )
                )
                AddEditVehicleScreen(
                    viewModel = vm,
                    onSaved = { savedId ->
                        navController.popBackStack()
                        if (vehicleId == 0L) {
                            navController.navigate(Routes.vehicleDetail(savedId))
                        }
                    }
                )
            }

            composable(
                route = Routes.VEHICLE_DETAIL,
                arguments = listOf(navArgument("vehicleId") { type = NavType.LongType })
            ) { backStackEntry ->
                val vehicleId = backStackEntry.arguments?.getLong("vehicleId") ?: 0L
                val vm: VehicleDetailViewModel = viewModel(
                    factory = VehicleDetailViewModel.factory(
                        vehicleId = vehicleId,
                        vehicleRepository = container.vehicleRepository,
                        documentRepository = container.documentRepository,
                        maintenanceRepository = container.maintenanceRepository,
                        preferencesManager = container.preferencesManager
                    )
                )
                VehicleDetailScreen(
                    viewModel = vm,
                    onEditVehicle = { id -> navController.navigate(Routes.vehicleForm(id)) },
                    onAddDocument = { vId -> navController.navigate(Routes.documentForm(vehicleId = vId)) },
                    onDocumentClick = { docId -> navController.navigate(Routes.documentDetail(docId)) },
                    onAddSchedule = { vId -> navController.navigate(Routes.maintenanceSchedule(vehicleId = vId)) },
                    onScheduleClick = { sId -> navController.navigate(Routes.maintenanceSchedule(scheduleId = sId)) },
                    onLogService = { vId -> navController.navigate(Routes.maintenanceRecordForm(vehicleId = vId)) },
                    onRecordClick = { rId -> navController.navigate(Routes.maintenanceDetail(rId)) },
                    onOpenOdometer = { vId -> navController.navigate(Routes.vehicleOdometer(vId)) },
                    onDeleted = { navController.popBackStack() }
                )
            }

            composable(
                route = Routes.VEHICLE_ODOMETER,
                arguments = listOf(navArgument("vehicleId") { type = NavType.LongType })
            ) { backStackEntry ->
                val vehicleId = backStackEntry.arguments?.getLong("vehicleId") ?: 0L
                val vm: OdometerManagementViewModel = viewModel(
                    factory = OdometerManagementViewModel.factory(
                        vehicleId = vehicleId,
                        odometerRepository = container.odometerRepository,
                        vehicleRepository = container.vehicleRepository,
                        preferencesManager = container.preferencesManager
                    )
                )
                OdometerManagementScreen(viewModel = vm)
            }

            composable(TopLevelDestination.Documents.route) {
                val vm: DocumentListViewModel = viewModel(
                    factory = DocumentListViewModel.factory(
                        initialVehicleId = null,
                        documentRepository = container.documentRepository,
                        vehicleRepository = container.vehicleRepository,
                        preferencesManager = container.preferencesManager
                    )
                )
                DocumentListScreen(
                    viewModel = vm,
                    onAddDocument = { navController.navigate(Routes.documentForm()) },
                    onDocumentClick = { id -> navController.navigate(Routes.documentDetail(id)) }
                )
            }

            composable(
                route = Routes.DOCUMENT_FORM,
                arguments = listOf(
                    navArgument("documentId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("vehicleId") { type = NavType.LongType; defaultValue = 0L }
                )
            ) { backStackEntry ->
                val documentId = backStackEntry.arguments?.getLong("documentId") ?: 0L
                val vehicleId = backStackEntry.arguments?.getLong("vehicleId") ?: 0L
                val vm: AddEditDocumentViewModel = viewModel(
                    factory = AddEditDocumentViewModel.factory(
                        documentId = documentId,
                        preselectedVehicleId = vehicleId,
                        documentRepository = container.documentRepository,
                        vehicleRepository = container.vehicleRepository,
                        attachmentManager = container.attachmentManager
                    )
                )
                AddEditDocumentScreen(
                    viewModel = vm,
                    onSaved = { savedId ->
                        navController.popBackStack()
                        if (documentId == 0L) {
                            navController.navigate(Routes.documentDetail(savedId))
                        }
                    }
                )
            }

            composable(
                route = Routes.DOCUMENT_DETAIL,
                arguments = listOf(navArgument("documentId") { type = NavType.LongType })
            ) { backStackEntry ->
                val documentId = backStackEntry.arguments?.getLong("documentId") ?: 0L
                val vm: DocumentDetailViewModel = viewModel(
                    factory = DocumentDetailViewModel.factory(
                        documentId = documentId,
                        documentRepository = container.documentRepository,
                        vehicleRepository = container.vehicleRepository,
                        preferencesManager = container.preferencesManager
                    )
                )
                DocumentDetailScreen(
                    viewModel = vm,
                    onEditDocument = { id -> navController.navigate(Routes.documentForm(documentId = id)) },
                    onDeleted = { navController.popBackStack() }
                )
            }

            composable(Routes.DOCUMENT_TYPES) {
                val vm: DocumentTypesViewModel = viewModel(
                    factory = DocumentTypesViewModel.factory(container.documentRepository)
                )
                DocumentTypesScreen(viewModel = vm)
            }

            composable(TopLevelDestination.Maintenance.route) {
                val vm: MaintenanceOverviewViewModel = viewModel(
                    factory = MaintenanceOverviewViewModel.factory(
                        container.maintenanceRepository,
                        container.vehicleRepository,
                        container.preferencesManager
                    )
                )
                MaintenanceOverviewScreen(
                    viewModel = vm,
                    onAddSchedule = { navController.navigate(Routes.maintenanceSchedule()) },
                    onScheduleClick = { id -> navController.navigate(Routes.maintenanceSchedule(scheduleId = id)) },
                    onLogService = { navController.navigate(Routes.maintenanceRecordForm()) },
                    onRecordClick = { id -> navController.navigate(Routes.maintenanceDetail(id)) }
                )
            }

            composable(
                route = Routes.MAINTENANCE_SCHEDULE,
                arguments = listOf(
                    navArgument("scheduleId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("vehicleId") { type = NavType.LongType; defaultValue = 0L }
                )
            ) { backStackEntry ->
                val scheduleId = backStackEntry.arguments?.getLong("scheduleId") ?: 0L
                val vehicleId = backStackEntry.arguments?.getLong("vehicleId") ?: 0L
                val vm: MaintenanceScheduleConfigViewModel = viewModel(
                    factory = MaintenanceScheduleConfigViewModel.factory(
                        scheduleId = scheduleId,
                        preselectedVehicleId = vehicleId,
                        maintenanceRepository = container.maintenanceRepository,
                        vehicleRepository = container.vehicleRepository,
                        preferencesManager = container.preferencesManager
                    )
                )
                MaintenanceScheduleConfigScreen(
                    viewModel = vm,
                    onDone = { navController.popBackStack() }
                )
            }

            composable(
                route = Routes.MAINTENANCE_RECORD_FORM,
                arguments = listOf(
                    navArgument("recordId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("vehicleId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("categoryId") { type = NavType.LongType; defaultValue = 0L }
                )
            ) { backStackEntry ->
                val recordId = backStackEntry.arguments?.getLong("recordId") ?: 0L
                val vehicleId = backStackEntry.arguments?.getLong("vehicleId") ?: 0L
                val categoryId = backStackEntry.arguments?.getLong("categoryId") ?: 0L
                val vm: AddEditMaintenanceRecordViewModel = viewModel(
                    factory = AddEditMaintenanceRecordViewModel.factory(
                        recordId = recordId,
                        preselectedVehicleId = vehicleId,
                        preselectedCategoryId = categoryId,
                        maintenanceRepository = container.maintenanceRepository,
                        vehicleRepository = container.vehicleRepository,
                        attachmentManager = container.attachmentManager
                    )
                )
                AddEditMaintenanceRecordScreen(
                    viewModel = vm,
                    onSaved = { savedId ->
                        navController.popBackStack()
                        if (recordId == 0L) {
                            navController.navigate(Routes.maintenanceDetail(savedId))
                        }
                    }
                )
            }

            composable(
                route = Routes.MAINTENANCE_DETAIL,
                arguments = listOf(navArgument("recordId") { type = NavType.LongType })
            ) { backStackEntry ->
                val recordId = backStackEntry.arguments?.getLong("recordId") ?: 0L
                val vm: MaintenanceDetailViewModel = viewModel(
                    factory = MaintenanceDetailViewModel.factory(
                        recordId = recordId,
                        maintenanceRepository = container.maintenanceRepository,
                        vehicleRepository = container.vehicleRepository,
                        preferencesManager = container.preferencesManager
                    )
                )
                MaintenanceDetailScreen(
                    viewModel = vm,
                    onEditRecord = { id -> navController.navigate(Routes.maintenanceRecordForm(recordId = id)) },
                    onDeleted = { navController.popBackStack() }
                )
            }

            composable(Routes.MAINTENANCE_CATEGORIES) {
                val vm: MaintenanceCategoriesViewModel = viewModel(
                    factory = MaintenanceCategoriesViewModel.factory(container.maintenanceRepository)
                )
                MaintenanceCategoriesScreen(viewModel = vm)
            }

            composable(Routes.SETTINGS) {
                val vm: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.factory(container.preferencesManager)
                )
                SettingsScreen(
                    viewModel = vm,
                    onOpenNotifications = { navController.navigate(Routes.NOTIFICATION_PREFERENCES) },
                    onOpenDocumentCategories = { navController.navigate(Routes.DOCUMENT_TYPES) },
                    onOpenMaintenanceCategories = { navController.navigate(Routes.MAINTENANCE_CATEGORIES) },
                    onOpenBackupRestore = { navController.navigate(Routes.BACKUP_RESTORE) },
                    onOpenExport = { navController.navigate(Routes.export()) },
                    onOpenCalendarSettings = { navController.navigate(Routes.CALENDAR_SETTINGS) },
                    onOpenLegalAndInfo = { navController.navigate(Routes.LEGAL_HUB) }
                )
            }

            composable(Routes.CALENDAR_SETTINGS) {
                val vm: CalendarSettingsViewModel = viewModel(
                    factory = CalendarSettingsViewModel.factory(
                        container.preferencesManager,
                        container.calendarSyncManager
                    )
                )
                CalendarSettingsScreen(viewModel = vm)
            }

            composable(
                route = Routes.EXPORT,
                arguments = listOf(navArgument("vehicleId") { type = NavType.LongType; defaultValue = 0L })
            ) { backStackEntry ->
                val vehicleId = backStackEntry.arguments?.getLong("vehicleId") ?: 0L
                val vm: ExportViewModel = viewModel(
                    factory = ExportViewModel.factory(
                        initialVehicleId = vehicleId,
                        vehicleRepository = container.vehicleRepository,
                        exportManager = container.exportManager
                    )
                )
                ExportScreen(viewModel = vm)
            }

            composable(Routes.BACKUP_RESTORE) {
                val vm: BackupRestoreViewModel = viewModel(
                    factory = BackupRestoreViewModel.factory(
                        container.backupManager,
                        container.preferencesManager
                    )
                )
                BackupRestoreScreen(viewModel = vm)
            }

            composable(Routes.NOTIFICATION_PREFERENCES) {
                val vm: NotificationPreferencesViewModel = viewModel(
                    factory = NotificationPreferencesViewModel.factory(
                        container.preferencesManager,
                        container.reminderScheduler
                    )
                )
                NotificationPreferencesScreen(viewModel = vm)
            }

            composable(Routes.LEGAL_HUB) {
                LegalHubScreen(
                    onOpenTerms = { navController.navigate(Routes.LEGAL_TERMS) },
                    onOpenPrivacy = { navController.navigate(Routes.LEGAL_PRIVACY) },
                    onOpenDisclaimer = { navController.navigate(Routes.LEGAL_DISCLAIMER) },
                    onOpenCredits = { navController.navigate(Routes.LEGAL_CREDITS) },
                    onOpenLicences = { navController.navigate(Routes.LEGAL_LICENCES) },
                    onOpenAbout = { navController.navigate(Routes.LEGAL_ABOUT) },
                    onOpenSupport = { navController.navigate(Routes.LEGAL_SUPPORT) }
                )
            }

            composable(Routes.LEGAL_TERMS) {
                LegalDocumentScreen(sections = LegalContent.termsSections)
            }

            composable(Routes.LEGAL_PRIVACY) {
                LegalDocumentScreen(sections = LegalContent.privacySections)
            }

            composable(Routes.LEGAL_DISCLAIMER) {
                LegalDocumentScreen(sections = LegalContent.disclaimerSections)
            }

            composable(Routes.LEGAL_CREDITS) {
                LegalDocumentScreen(
                    sections = LegalContent.creditsSections,
                    subtitleBanner = null
                )
            }

            composable(Routes.LEGAL_LICENCES) {
                OpenSourceLicencesScreen()
            }

            composable(Routes.LEGAL_ABOUT) {
                AboutScreen()
            }

            composable(Routes.LEGAL_SUPPORT) {
                ContactSupportScreen()
            }
        }
    }
}
