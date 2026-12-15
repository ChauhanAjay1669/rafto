package com.rafto.app.ui.screens

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.rafto.app.BuildConfig
import com.rafto.app.data.local.entity.DriverEntity
import com.rafto.app.data.local.entity.GpsPointEntity
import com.rafto.app.data.local.entity.TripEntity
import com.rafto.app.data.local.entity.VehicleEntity
import com.rafto.app.domain.model.AppLanguage
import com.rafto.app.domain.model.TripStatus
import com.rafto.app.domain.model.UserRole
import com.rafto.app.gps.TripLocationService
import com.rafto.app.ui.common.LivePulseDot
import com.rafto.app.ui.common.formatInr
import com.rafto.app.ui.common.tr
import com.rafto.app.ui.theme.RaftoBlue
import com.rafto.app.ui.theme.RaftoGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GpsMapScreen(
    lang: AppLanguage,
    role: UserRole,
    trips: List<TripEntity>,
    drivers: List<DriverEntity>,
    vehicles: List<VehicleEntity>,
    isTrackingActive: Boolean,
    activeTripId: String?,
    observePoints: (String) -> kotlinx.coroutines.flow.Flow<List<GpsPointEntity>>,
    onTrackingChanged: (Boolean, String?) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showConsentDialog by remember { mutableStateOf(false) }
    var osrmRoutePoints by remember { mutableStateOf<List<GeoPoint>>(emptyList()) }
    var osrmSummary by remember { mutableStateOf<String?>(null) }
    var routeLoading by remember { mutableStateOf(false) }

    val selectedTrip = remember(trips, activeTripId) {
        trips.firstOrNull { it.id == activeTripId }
            ?: trips.firstOrNull { it.status == TripStatus.STARTED || it.status == TripStatus.IN_PROGRESS }
            ?: trips.firstOrNull()
    }
    val tripIdForMap = selectedTrip?.id ?: activeTripId ?: "manual-trip"
    val gpsPoints by observePoints(tripIdForMap).collectAsState(initial = emptyList())
    val latestPoint = gpsPoints.lastOrNull()
    val speedKmh = ((latestPoint?.speedMps ?: 0f) * 3.6f).toInt()
    val driver = drivers.firstOrNull { it.id == selectedTrip?.driverId } ?: drivers.firstOrNull()
    val vehicle = vehicles.firstOrNull { it.id == selectedTrip?.vehicleId } ?: vehicles.firstOrNull()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val fine = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (fine) {
            TripLocationService.start(context, tripIdForMap, vehicle?.id ?: "default-veh")
            onTrackingChanged(true, tripIdForMap)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (role == UserRole.OWNER) tr(lang, "Live Driver & Route View", "लाइव ड्राइवर और रूट")
                        else tr(lang, "GPS & Trip Route", "GPS और ट्रिप रूट")
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!BuildConfig.GPS_MODULE_ENABLED) {
                Text("GPS module disabled in configuration.", modifier = Modifier.padding(16.dp))
                return@Column
            }

            // Live Driver + Speed + Tracking Bar
            Surface(
                color = if (isTrackingActive) RaftoGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (isTrackingActive) LivePulseDot(RaftoGreen)
                            else Icon(Icons.Default.MyLocation, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            Text(
                                if (isTrackingActive) tr(lang, "Driver GPS Live", "ड्राइवर GPS चालू")
                                else tr(lang, "GPS Off", "GPS बंद"),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            "${driver?.name ?: "Driver"} • ${vehicle?.registrationNumber ?: "Vehicle"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = {},
                            leadingIcon = { Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("$speedKmh km/h", fontWeight = FontWeight.Bold) }
                        )
                        if (isTrackingActive) {
                            Button(onClick = {
                                TripLocationService.stop(context)
                                onTrackingChanged(false, null)
                            }) { Text(tr(lang, "Stop", "रोकें")) }
                        } else {
                            Button(onClick = { showConsentDialog = true }) { Text(tr(lang, "Start", "शुरू")) }
                        }
                    }
                }
            }

            // Client & Trip Details Card (Start -> End, Client, Goods, Freight)
            if (selectedTrip != null) {
                ElevatedCard(
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${selectedTrip.pickupLocation} → ${selectedTrip.destination}", fontWeight = FontWeight.Bold, color = RaftoBlue)
                            Text(selectedTrip.status.labelEn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${tr(lang, "Client", "ग्राहक")}: ${selectedTrip.customerName} (${selectedTrip.customerContact.ifBlank { "N/A" }})", style = MaterialTheme.typography.bodySmall)
                            if (selectedTrip.customerContact.isNotBlank()) {
                                IconButton(
                                    onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${selectedTrip.customerContact}"))) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = "Call Client", modifier = Modifier.size(16.dp), tint = RaftoGreen)
                                }
                            }
                        }
                        Text(
                            "${selectedTrip.goodsType} (${selectedTrip.goodsWeightKg} kg) • ${tr(lang, "Freight", "भाड़ा")}: ${formatInr(selectedTrip.freightAmount)} • ${tr(lang, "Due", "बाकी")}: ${formatInr(selectedTrip.remainingPayment)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (osrmSummary != null) {
                            Text(
                                osrmSummary!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = RaftoBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (latestPoint != null) {
                            val timeStr = SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(Date(latestPoint.recordedAt))
                            Text(
                                "${tr(lang, "Track Points", "ट्रैक पॉइंट्स")}: ${gpsPoints.size} • ${tr(lang, "Last Update", "अंतिम अपडेट")}: $timeStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = RaftoGreen
                            )
                        }
                    }
                }
            }

            // OpenStreetMap with Live Driver Marker + Route Polyline
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    factory = { ctx ->
                        MapView(ctx).apply {
                            setTileSource(
                                XYTileSource("ConfigurableOSM", 0, 19, 256, ".png", arrayOf(BuildConfig.MAP_TILE_URL))
                            )
                            setMultiTouchControls(true)
                            controller.setZoom(12.0)
                        }
                    },
                    update = { mapView ->
                        mapView.overlays.clear()
                        val defaultCenter = GeoPoint(23.0225, 72.5714)
                        val geoPoints = gpsPoints.map { GeoPoint(it.latitude, it.longitude) }

                        if (osrmRoutePoints.isNotEmpty()) {
                            val plannedLine = Polyline().apply {
                                setPoints(osrmRoutePoints)
                                outlinePaint.color = Color.parseColor("#64748B")
                                outlinePaint.strokeWidth = 7f
                            }
                            mapView.overlays.add(plannedLine)
                            mapView.overlays.add(Marker(mapView).apply {
                                position = osrmRoutePoints.first()
                                title = "Pickup: ${selectedTrip?.pickupLocation ?: "Start"}"
                            })
                            mapView.overlays.add(Marker(mapView).apply {
                                position = osrmRoutePoints.last()
                                title = "Drop: ${selectedTrip?.destination ?: "End"}"
                            })
                        }

                        if (geoPoints.isNotEmpty()) {
                            val polyline = Polyline().apply {
                                setPoints(geoPoints)
                                outlinePaint.color = Color.parseColor("#1565C0")
                                outlinePaint.strokeWidth = 9f
                            }
                            mapView.overlays.add(polyline)

                            val startMarker = Marker(mapView).apply {
                                position = geoPoints.first()
                                title = "Start: ${selectedTrip?.pickupLocation ?: "Origin"}"
                            }
                            mapView.overlays.add(startMarker)

                            val driverMarker = Marker(mapView).apply {
                                position = geoPoints.last()
                                title = "${driver?.name ?: "Driver"} ($speedKmh km/h)"
                                snippet = "${vehicle?.registrationNumber ?: ""} • ${selectedTrip?.customerName ?: ""}"
                            }
                            mapView.overlays.add(driverMarker)
                            mapView.controller.setCenter(geoPoints.last())
                        } else {
                            val marker = Marker(mapView).apply {
                                position = defaultCenter
                                title = "${driver?.name ?: "Driver"} • ${vehicle?.registrationNumber ?: "Vehicle"}"
                                snippet = "Waiting for GPS fix..."
                            }
                            mapView.overlays.add(marker)
                            mapView.controller.setCenter(osrmRoutePoints.firstOrNull() ?: defaultCenter)
                        }
                        mapView.invalidate()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (selectedTrip != null && !routeLoading) {
                            routeLoading = true
                            scope.launch {
                                val res = fetchFreeOsrmRoute(selectedTrip.pickupLocation, selectedTrip.destination)
                                if (res != null) {
                                    osrmRoutePoints = res.first
                                    osrmSummary = res.second
                                } else {
                                    osrmSummary = "Could not fetch free OSRM route (check internet)"
                                }
                                routeLoading = false
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) { Text(if (routeLoading) "..." else tr(lang, "Free Route", "मुफ़्त रूट")) }
                OutlinedButton(
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=petrol+pump"))) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) { Text(tr(lang, "Pumps", "पंप")) }
                OutlinedButton(
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=truck+parking"))) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) { Text(tr(lang, "Parking", "पार्किंग")) }
                OutlinedButton(
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=truck+repair"))) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) { Text(tr(lang, "Repair", "मरम्मत")) }
            }
        }
    }

    if (showConsentDialog) {
        AlertDialog(
            onDismissRequest = { showConsentDialog = false },
            title = { Text(tr(lang, "Location Permission Disclosure", "लोकेशन अनुमति सूचना")) },
            text = {
                Text(
                    tr(
                        lang,
                        "Rafto collects driver location and speed during an active trip so the owner can view live route progress. A persistent notification is shown and tracking stops when the trip ends.",
                        "सक्रिय ट्रिप के दौरान रफ़्तो ड्राइवर की लोकेशन और स्पीड रिकॉर्ड करता है ताकि मालिक लाइव रूट देख सके। एक सूचना हमेशा दिखेगी और ट्रिप खत्म होने पर ट्रैकिंग बंद हो जाएगी।"
                    )
                )
            },
            confirmButton = {
                Button(onClick = {
                    showConsentDialog = false
                    permissionLauncher.launch(
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                    )
                }) { Text(tr(lang, "Allow & Start", "अनुमति दें")) }
            },
            dismissButton = { TextButton(onClick = { showConsentDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }
}

private suspend fun fetchFreeOsrmRoute(pickup: String, destination: String): Pair<List<GeoPoint>, String>? =
    withContext(Dispatchers.IO) {
        runCatching {
            val client = OkHttpClient()
            fun geocode(query: String): GeoPoint? {
                val url = "https://nominatim.openstreetmap.org/search?format=json&limit=1&q=${URLEncoder.encode(query, "UTF-8")}"
                val req = Request.Builder().url(url).header("User-Agent", "RaftoTransportApp/1.0").build()
                client.newCall(req).execute().use { res ->
                    val arr = JSONArray(res.body?.string() ?: "[]")
                    if (arr.length() == 0) return null
                    val obj = arr.getJSONObject(0)
                    return GeoPoint(obj.getDouble("lat"), obj.getDouble("lon"))
                }
            }

            val start = geocode(pickup) ?: return@runCatching null
            val end = geocode(destination) ?: return@runCatching null
            val osrmUrl = "${BuildConfig.OSRM_BASE_URL}route/v1/driving/${start.longitude},${start.latitude};${end.longitude},${end.latitude}?overview=full&geometries=geojson"
            val req = Request.Builder().url(osrmUrl).header("User-Agent", "RaftoTransportApp/1.0").build()
            client.newCall(req).execute().use { res ->
                val json = JSONObject(res.body?.string() ?: "{}")
                val routes = json.optJSONArray("routes") ?: return@runCatching null
                if (routes.length() == 0) return@runCatching null
                val r0 = routes.getJSONObject(0)
                val distKm = r0.getDouble("distance") / 1000.0
                val durMin = (r0.getDouble("duration") / 60.0).toInt()
                val coords = r0.getJSONObject("geometry").getJSONArray("coordinates")
                val pts = buildList {
                    for (i in 0 until coords.length()) {
                        val c = coords.getJSONArray(i)
                        add(GeoPoint(c.getDouble(1), c.getDouble(0)))
                    }
                }
                pts to "OSRM Route: ${"%.1f".format(distKm)} km • ~$durMin min"
            }
        }.getOrNull()
    }
