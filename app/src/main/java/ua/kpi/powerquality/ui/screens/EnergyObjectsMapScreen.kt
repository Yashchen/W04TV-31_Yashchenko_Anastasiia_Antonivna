package ua.kpi.powerquality.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale
import ua.kpi.powerquality.data.energy.EnergyObject
import ua.kpi.powerquality.data.energy.EnergyObjectSort
import ua.kpi.powerquality.data.energy.EnergyObjectStatusFilter
import ua.kpi.powerquality.data.energy.EnergyObjectType
import ua.kpi.powerquality.ui.maps.OpenStreetMapView

private data class GeoCoordinates(val latitude: Double, val longitude: Double)

@Composable
fun EnergyObjectsMapScreen(
    objects: List<EnergyObject>,
    searchQuery: String,
    typeFilter: EnergyObjectType,
    statusFilter: EnergyObjectStatusFilter,
    sortOption: EnergyObjectSort,
    selectedObjectId: Long?,
    onSearchChange: (String) -> Unit,
    onTypeFilterChange: (EnergyObjectType) -> Unit,
    onStatusFilterChange: (EnergyObjectStatusFilter) -> Unit,
    onSortChange: (EnergyObjectSort) -> Unit,
    onObjectSelected: (Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val locationManager = remember(context) {
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }
    var locationPermissionGranted by remember(context) {
        mutableStateOf(hasLocationPermission(context))
    }
    var currentLocation by remember { mutableStateOf<GeoCoordinates?>(null) }
    var locationMessage by remember {
        mutableStateOf("Надайте дозвіл, щоб показати ваше місцезнаходження на мапі.")
    }
    var focusUserRequest by remember { mutableIntStateOf(0) }
    var locationRefreshRequest by remember { mutableIntStateOf(0) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        locationPermissionGranted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true || hasLocationPermission(context)
        locationMessage = if (locationPermissionGranted) {
            "Дозвіл на геолокацію надано. Очікуємо координати пристрою…"
        } else {
            "Доступ до геолокації не надано. Об'єкти мережі залишаються доступними на мапі."
        }
    }

    // Реактивно відстежуємо координати, поки екран мапи відкритий.
    DisposableEffect(locationPermissionGranted, locationManager, locationRefreshRequest) {
        val listener = if (locationPermissionGranted) {
            registerLocationUpdates(locationManager) { location ->
                currentLocation = GeoCoordinates(location.latitude, location.longitude)
                locationMessage = "Поточна позиція: ${String.format(Locale.US, "%.5f", location.latitude)}, ${String.format(Locale.US, "%.5f", location.longitude)}"
            }
        } else {
            null
        }
        if (locationPermissionGranted && listener == null) {
            locationMessage = "GPS або мережевий провайдер геолокації недоступний. Перевірте налаштування емулятора."
        }
        onDispose {
            listener?.let { locationManager.removeUpdates(it) }
        }
    }

    LaunchedEffect(selectedObjectId, objects) {
        val selectedIndex = objects.indexOfFirst { it.id == selectedObjectId }
        if (selectedIndex >= 0) {
            // Перший елемент LazyColumn містить заголовок, фільтри та мапу.
            listState.animateScrollToItem(selectedIndex + 1)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack) { Text("← Назад") }
            Text("Варіант 20", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "map-controls") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Енергетичні об’єкти",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Динамічний список контролю якості електроенергії. Вибір картки та маркера синхронізований.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Пошук за назвою, типом або описом") }
                    )

                    Text("Тип об'єкта", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        EnergyObjectType.entries.forEach { type ->
                            FilterChip(
                                selected = typeFilter == type,
                                onClick = { onTypeFilterChange(type) },
                                label = { Text(type.title, fontSize = 11.sp) }
                            )
                        }
                    }

                    Text("Стан якості", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        EnergyObjectStatusFilter.entries.forEach { status ->
                            FilterChip(
                                selected = statusFilter == status,
                                onClick = { onStatusFilterChange(status) },
                                label = { Text(status.title, fontSize = 11.sp) }
                            )
                        }
                    }

                    Box {
                        OutlinedButton(onClick = { sortMenuExpanded = true }) {
                            Text("Сортування: ${sortOption.title}", fontSize = 12.sp)
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            EnergyObjectSort.entries.forEach { sort ->
                                DropdownMenuItem(
                                    text = { Text(sort.title) },
                                    onClick = {
                                        onSortChange(sort)
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(10.dp)) {
                            Text("Мапа енергетичних об'єктів", fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            OpenStreetMapView(
                                objects = objects,
                                selectedObjectId = selectedObjectId,
                                userLatitude = currentLocation?.latitude,
                                userLongitude = currentLocation?.longitude,
                                focusUserRequest = focusUserRequest,
                                onObjectSelected = onObjectSelected,
                                modifier = Modifier.fillMaxWidth().height(270.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(onClick = {
                                    if (!locationPermissionGranted) {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    } else if (currentLocation != null) {
                                        focusUserRequest++
                                    } else {
                                        locationMessage = "Повторно запитуємо позицію. Перевірте, чи ввімкнено Location у налаштуваннях емулятора."
                                        locationRefreshRequest++
                                    }
                                }) {
                                    Text(
                                        when {
                                            !locationPermissionGranted -> "Дозволити GPS"
                                            currentLocation == null -> "Оновити GPS"
                                            else -> "Показати мене"
                                        },
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    locationMessage,
                                    modifier = Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Координати об'єктів демонстраційні. Мапа використовує OpenStreetMap; для GPS потрібен дозвіл користувача.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10.sp
                            )
                        }
                    }
                    Text(
                        "Знайдено об'єктів: ${objects.size}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }

            if (objects.isEmpty()) {
                item(key = "empty-state") {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Text(
                            "За заданими параметрами об'єктів не знайдено. Змініть пошук або фільтри.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(objects, key = { it.id }) { item ->
                    EnergyObjectCard(
                        item = item,
                        selected = item.id == selectedObjectId,
                        onClick = { onObjectSelected(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EnergyObjectCard(
    item: EnergyObject,
    selected: Boolean,
    onClick: () -> Unit
) {
    val statusColor = when (item.qualityStatus) {
        "GOOD" -> MaterialTheme.colorScheme.primary
        "CRITICAL" -> MaterialTheme.colorScheme.error
        else -> androidx.compose.ui.graphics.Color(0xFFE6A23C)
    }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, fontWeight = FontWeight.Bold)
                    Text(item.type.title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(item.statusTitle, color = statusColor, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
            }
            Spacer(Modifier.height(7.dp))
            Text(item.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("U ${item.nominalVoltageKv} кВ", fontSize = 11.sp)
                Text("P ${item.activePowerKw} кВт", fontSize = 11.sp)
                Text("THD ${item.thdPercent}%", fontSize = 11.sp)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                if (selected) "Об'єкт вибрано — мапа сфокусована на маркері" else "Натисніть, щоб сфокусувати мапу",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 10.sp
            )
        }
    }
}

private fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
private fun registerLocationUpdates(
    manager: LocationManager,
    onLocationUpdate: (Location) -> Unit
): LocationListener? {
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .filter { provider -> runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false) }
    if (providers.isEmpty()) return null

    val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) = onLocationUpdate(location)
        override fun onProviderDisabled(provider: String) = Unit
        override fun onProviderEnabled(provider: String) = Unit
        @Deprecated("Deprecated by Android")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }

    var registered = false
    providers.forEach { provider ->
        runCatching { manager.getLastKnownLocation(provider) }
            .getOrNull()
            ?.let(onLocationUpdate)
        registered = runCatching {
            manager.requestLocationUpdates(provider, 5_000L, 5f, listener, Looper.getMainLooper())
            true
        }.getOrDefault(registered)
    }
    return if (registered) listener else null
}
