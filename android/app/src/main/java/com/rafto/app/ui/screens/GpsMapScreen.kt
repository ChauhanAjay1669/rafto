package com.rafto.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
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
import com.rafto.app.ui.theme.RaftoAmber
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
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class MapPoi(val name: String, val point: GeoPoint, val kind: String)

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

    var selectedTripId by remember(activeTripId, trips) {
        mutableStateOf(
            activeTripId
                ?: trips.firstOrNull { it.status == TripStatus.STARTED || it.status == TripStatus.IN_PROGRESS }?.id
                ?: trips.firstOrNull()?.id
        )
    }
    val selectedTrip = trips.firstOrNull { it.id == selectedTripId }
    val tripIdForMap = selectedTrip?.id ?: activeTripId ?: "manual-trip"
    val gpsPoints by observePoints(tripIdForMap).collectAsState(initial = emptyList())
    val latestPoint = gpsPoints.lastOrNull()
    val speedKmh = ((latestPoint?.speedMps ?: 0f) * 3.6f).toInt()
    val driver = drivers.firstOrNull { it.id == selectedTrip?.driverId } ?: drivers.firstOrNull()
    val vehicle = vehicles.firstOrNull { it.id == selectedTrip?.vehicleId } ?: vehicles.firstOrNull()

    var phoneLocation by remember { mutableStateOf<GeoPoint?>(null) }
    var osrmRoutePoints by remember { mutableStateOf<List<GeoPoint>>(emptyList()) }
    var osrmSummary by remember { mutableStateOf<String?>(null) }
    var routeLoading by remember { mutableStateOf(false) }
    var nearbyPois by remember { mutableStateOf<List<MapPoi>>(emptyList()) }
    var activePoiKind by remember { mutableStateOf<String?>(null) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    @SuppressLint("MissingPermission")
    fun fetchPhoneLastLocation(recenter: Boolean) {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) return
        LocationServices.getFusedLocationProviderClient(context).lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                val pt = GeoPoint(loc.latitude, loc.longitude)
                phoneLocation = pt
                if (recenter) {
                    mapViewRef?.controller?.animateTo(pt, 15.0, 600L)
                }
            }
        }
    }

    LaunchedEffect(Unit) { fetchPhoneLastLocation(recenter = true) }

    // Auto-fetch free OSRM route when selected trip changes
    LaunchedEffect(selectedTrip?.id) {
        osrmRoutePoints = emptyList()
        osrmSummary = null
        if (selectedTrip != null) {
            routeLoading = true
            val res = fetchFreeOsrmRoute(selectedTrip.pickupLocation, selectedTrip.destination)
            if (res != null) {
                osrmRoutePoints = res.first
                osrmSummary = res.second
                if (res.first.size >= 2) {
                    runCatching {
                        mapViewRef?.zoomToBoundingBox(BoundingBox.fromGeoPoints(res.first), true, 90)
                    }
                }
            }
            routeLoading = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            fetchPhoneLastLocation(recenter = true)
            TripLocationService.start(context, tripIdForMap, vehicle?.id ?: "default-veh")
            onTrackingChanged(true, tripIdForMap)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            if (role == UserRole.OWNER) tr(lang, "Live Fleet & Route", "लाइव वाहन और रूट")
                            else tr(lang, "Trip GPS & Route", "ट्रिप GPS और रूट"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${driver?.name ?: "Driver"} • ${vehicle?.registrationNumber ?: "No Vehicle"}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    AssistChip(
                        onClick = {},
                        leadingIcon = { Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("$speedKmh km/h", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            )
        }
    ) { padding ->
        if (!BuildConfig.GPS_MODULE_ENABLED) {
            Text("GPS module disabled in configuration.", modifier = Modifier.padding(padding).padding(16.dp))
            return@Scaffold
        }

        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Trip Selector + Live GPS Toggle Strip
            if (trips.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    trips.take(6).forEach { t ->
                        FilterChip(
                            selected = t.id == selectedTripId,
                            onClick = { selectedTripId = t.id },
                            label = { Text("${t.pickupLocation} → ${t.destination}") }
                        )
                    }
                }
            }

            // Full-weight Map with Floating Controls
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    factory = { ctx ->
                        MapView(ctx).apply {
                            setTileSource(
                                XYTileSource("OSM", 0, 19, 256, ".png", arrayOf(BuildConfig.MAP_TILE_URL))
                            )
                            setMultiTouchControls(true)
                            setBuiltInZoomControls(false)
                            controller.setZoom(13.0)
                            controller.setCenter(phoneLocation ?: GeoPoint(23.0225, 72.5714))
                            mapViewRef = this
                        }
                    },
                    update = { mapView ->
                        mapView.overlays.clear()
                        val geoPoints = gpsPoints.map { GeoPoint(it.latitude, it.longitude) }

                        if (osrmRoutePoints.isNotEmpty()) {
                            mapView.overlays.add(Polyline().apply {
                                setPoints(osrmRoutePoints)
                                outlinePaint.color = Color.parseColor("#64748B")
                                outlinePaint.strokeWidth = 8f
                            })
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
                            mapView.overlays.add(Polyline().apply {
                                setPoints(geoPoints)
                                outlinePaint.color = Color.parseColor("#1565C0")
                                outlinePaint.strokeWidth = 10f
                            })
                            mapView.overlays.add(Marker(mapView).apply {
                                position = geoPoints.last()
                                title = "${driver?.name ?: "Driver"} ($speedKmh km/h)"
                                snippet = "${vehicle?.registrationNumber ?: ""} • ${selectedTrip?.customerName ?: ""}"
                            })
                        } else if (phoneLocation != null) {
                            mapView.overlays.add(Marker(mapView).apply {
                                position = phoneLocation
                                title = tr(lang, "Current Phone GPS", "वर्तमान फ़ोन लोकेशन")
                            })
                        }

                        nearbyPois.forEach { poi ->
                            mapView.overlays.add(Marker(mapView).apply {
                                position = poi.point
                                title = poi.name
                                snippet = poi.kind
                            })
                        }
                        mapView.invalidate()
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Top-left Live GPS Status Pill
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 4.dp,
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isTrackingActive) LivePulseDot(RaftoGreen)
                        else Icon(Icons.Default.LocationOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            if (isTrackingActive) tr(lang, "GPS Live", "GPS चालू") else tr(lang, "GPS Paused", "GPS बंद"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Right-side Map Controls (My Location, Fit Route, Zoom +/-)
                Column(
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmallFloatingActionButton(
                        onClick = { fetchPhoneLastLocation(recenter = true) },
                        shape = CircleShape
                    ) { Icon(Icons.Default.MyLocation, contentDescription = "My Location") }

                    if (osrmRoutePoints.size >= 2) {
                        SmallFloatingActionButton(
                            onClick = {
                                runCatching {
                                    mapViewRef?.zoomToBoundingBox(BoundingBox.fromGeoPoints(osrmRoutePoints), true, 90)
                                }
                            },
                            shape = CircleShape
                        ) { Icon(Icons.Default.Route, contentDescription = "Fit Route") }
                    }
                    SmallFloatingActionButton(
                        onClick = { mapViewRef?.controller?.zoomIn() },
                        shape = CircleShape
                    ) { Icon(Icons.Default.Add, contentDescription = "Zoom In") }
                    SmallFloatingActionButton(
                        onClick = { mapViewRef?.controller?.zoomOut() },
                        shape = CircleShape
                    ) { Icon(Icons.Default.Remove, contentDescription = "Zoom Out") }
                }
            }

            // Bottom Control & Client Telemetry Sheet
            Surface(tonalElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (selectedTrip != null) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${selectedTrip.pickupLocation} → ${selectedTrip.destination}", fontWeight = FontWeight.Bold, color = RaftoBlue)
                                Text(
                                    "${selectedTrip.customerName} • ${selectedTrip.goodsType} • ${formatInr(selectedTrip.freightAmount)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (routeLoading) {
                                    Text(tr(lang, "Calculating free OSRM route...", "रूट खोजा जा रहा है..."), style = MaterialTheme.typography.labelSmall)
                                } else if (osrmSummary != null) {
                                    Text(osrmSummary!!, style = MaterialTheme.typography.labelSmall, color = RaftoGreen, fontWeight = FontWeight.SemiBold)
                                }
                                if (latestPoint != null) {
                                    val timeStr = SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(Date(latestPoint.recordedAt))
                                    Text("${gpsPoints.size} GPS pts • $timeStr", style = MaterialTheme.typography.labelSmall, color = RaftoAmber)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (selectedTrip.customerContact.isNotBlank()) {
                                    IconButton(onClick = {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${selectedTrip.customerContact}")))
                                    }) {
                                        Icon(Icons.Default.Call, contentDescription = "Call Client", tint = RaftoGreen)
                                    }
                                }
                                Button(onClick = {
                                    if (isTrackingActive) {
                                        TripLocationService.stop(context)
                                        onTrackingChanged(false, null)
                                    } else {
                                        showConsentDialog = true
                                    }
                                }) {
                                    Text(if (isTrackingActive) tr(lang, "Stop GPS", "रोकें") else tr(lang, "Start GPS", "GPS शुरू"))
                                }
                            }
                        }
                    }

                    // Free Overpass POI Pins (Petrol Pumps, Parking, Repair)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        val center = latestPoint?.let { GeoPoint(it.latitude, it.longitude) }
                            ?: phoneLocation
                            ?: osrmRoutePoints.firstOrNull()
                            ?: GeoPoint(23.0225, 72.5714)

                        listOf(
                            Triple("fuel", tr(lang, "Pumps", "पंप"), "amenity=fuel"),
                            Triple("parking", tr(lang, "Parking", "पार्किंग"), "amenity=parking"),
                            Triple("repair", tr(lang, "Repair", "मरम्मत"), "shop=car_repair")
                        ).forEach { (kind, label, tag) ->
                            FilterChip(
                                selected = activePoiKind == kind,
                                onClick = {
                                    activePoiKind = kind
                                    scope.launch {
                                        nearbyPois = fetchFreeOverpassPois(center, tag, label)
                                        mapViewRef?.controller?.animateTo(center, 13.0, 500L)
                                    }
                                },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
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
                pts to "Free OSRM Route: ${"%.1f".format(distKm)} km • ~$durMin min"
            }
        }.getOrNull()
    }

private suspend fun fetchFreeOverpassPois(center: GeoPoint, osmTag: String, kindLabel: String): List<MapPoi> =
    withContext(Dispatchers.IO) {
        runCatching {
            val client = OkHttpClient()
            val query = "[out:json][timeout:10];node[$osmTag](around:8000,${center.latitude},${center.longitude});out body 15;"
            val url = "https://overpass-api.de/api/interpreter?data=${URLEncoder.encode(query, "UTF-8")}"
            val req = Request.Builder().url(url).header("User-Agent", "RaftoTransportApp/1.0").build()
            client.newCall(req).execute().use { res ->
                val elements = JSONObject(res.body?.string() ?: "{}").optJSONArray("elements") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until elements.length()) {
                        val el = elements.getJSONObject(i)
                        val lat = el.optDouble("lat")
                        val lon = el.optDouble("lon")
                        val name = el.optJSONObject("tags")?.optString("name")?.takeIf { it.isNotBlank() } ?: kindLabel
                        add(MapPoi(name, GeoPoint(lat, lon), kindLabel))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
