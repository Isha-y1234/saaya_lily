package com.project.saaya.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompletePrediction
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.project.saaya.data.model.UserProfile
import com.project.saaya.ui.components.HomeTab
import com.project.saaya.ui.components.SaayaBottomNavigationBar
import com.project.saaya.ui.sos.rememberSosCallAction
import com.project.saaya.ui.theme.SaayaBlack
import com.project.saaya.ui.theme.SaayaBorder
import com.project.saaya.ui.theme.SaayaEmergencyRed
import com.project.saaya.ui.theme.SaayaSuccessGreen
import com.project.saaya.ui.theme.SaayaSurface
import com.project.saaya.ui.theme.SaayaTextSecondary
import com.project.saaya.ui.theme.SaayaWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/* ================================================================
   TRANSPORT
   ================================================================ */

private enum class TransportMode(
    val title: String,
    val icon: ImageVector,
    val routesMode: String
) {

    WALKING(
        "Walking",
        Icons.AutoMirrored.Outlined.DirectionsWalk,
        "WALK"
    ),

    CAB(
        "Cab / Auto",
        Icons.Outlined.DirectionsCar,
        "DRIVE"
    ),

    TWO_WHEELER(
        "2-Wheeler",
        Icons.Outlined.DirectionsBike,
        "TWO_WHEELER"
    ),

    CAR(
        "Car",
        Icons.Outlined.DirectionsCar,
        "DRIVE"
    ),

    BUS(
        "Bus",
        Icons.Outlined.DirectionsBus,
        "TRANSIT"
    ),

    METRO(
        "Metro / Train",
        Icons.Outlined.Train,
        "TRANSIT"
    )
}


/* ================================================================
   ROUTE DATA
   ================================================================ */

private data class RouteInfo(
    val durationSeconds: Long,
    val distanceMeters: Int,
    val polyline: List<LatLng>
) {

    val etaText: String
        get() {

            val minutes =
                ((durationSeconds + 59) / 60)

            return if (minutes < 60) {
                "$minutes min"
            } else {

                val hours =
                    minutes / 60

                val remaining =
                    minutes % 60

                if (remaining == 0L) {
                    "$hours hr"
                } else {
                    "$hours hr $remaining min"
                }
            }
        }

    val distanceText: String
        get() {

            val km =
                distanceMeters / 1000.0

            return if (km < 1.0) {
                "$distanceMeters m"
            } else {
                String.format(
                    Locale.US,
                    "%.1f km",
                    km
                )
            }
        }
}


/* ================================================================
   MAIN SCREEN
   ================================================================ */

@Composable
fun HomeScreen(
    userProfile: UserProfile,
    onSaveSosContact: (String) -> Unit,
    onResetOnboarding: () -> Unit
) {
    val context = LocalContext.current

    var showCallConfirmation by rememberSaveable {
        mutableStateOf(false)
    }

    var sosError by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    val callSosContact =
        rememberSosCallAction(
            phoneNumber =
                userProfile.sosContactNumber,
            onError = {
                sosError = it
            }
        )

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            Log.d(
                "SAAYA_CHECKIN",
                "Notification permission result: $granted"
            )
        }


    LaunchedEffect(Unit) {
        initializePlaces(context)
    }

    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.Home) }
    var showJourneySetup by rememberSaveable { mutableStateOf(false) }
    var journeyActive by rememberSaveable { mutableStateOf(false) }
    var journeyDestination by rememberSaveable { mutableStateOf("") }
    var journeyStartLocation by rememberSaveable { mutableStateOf("") }
    var startLat by rememberSaveable { mutableStateOf<Double?>(null) }
    var startLng by rememberSaveable { mutableStateOf<Double?>(null) }
    var destinationLat by rememberSaveable { mutableStateOf<Double?>(null) }
    var destinationLng by rememberSaveable { mutableStateOf<Double?>(null) }
    var selectedTransport by rememberSaveable { mutableStateOf(TransportMode.WALKING.name) }
    var vehicleNumber by rememberSaveable { mutableStateOf("") }
    var activeRoute by remember { mutableStateOf<RouteInfo?>(null) }
    var liveLocation by remember { mutableStateOf<Location?>(null) }

    LaunchedEffect(journeyActive, destinationLat, destinationLng, selectedTransport) {
        while (journeyActive && destinationLat != null && destinationLng != null) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                getCurrentLocation(context) { location ->
                    liveLocation = location
                }

                val location = liveLocation
                if (location != null) {
                    activeRoute = computeRoute(
                        context = context,
                        origin = LatLng(location.latitude, location.longitude),
                        destination = LatLng(destinationLat!!, destinationLng!!),
                        transport = TransportMode.valueOf(selectedTransport)
                    ) ?: activeRoute
                }
            }
            delay(30_000L)
        }
    }

    Scaffold(
        containerColor = SaayaWhite,
        bottomBar = {
            if (!showJourneySetup) {
                SaayaBottomNavigationBar(
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it }
                )
            }
        },

        /*
         * Original SOS button restored.
         * No other HomeScreen feature is changed.
         */
        floatingActionButton = {
            if (!showJourneySetup) {
                SmallSosButton(
                    onClick = {
                        if (
                            userProfile
                                .sosContactNumber
                                .isBlank()
                        ) {
                            sosError =
                                "Add an SOS contact from your Profile first."
                        } else {
                            showCallConfirmation = true
                        }
                    }
                )
            }
        },

        floatingActionButtonPosition =
            FabPosition.End
    ) { innerPadding ->
        if (showJourneySetup) {
            JourneySetupScreen(
                contentPadding = innerPadding,
                initialStartLocation = journeyStartLocation,
                initialStartLat = startLat,
                initialStartLng = startLng,
                initialDestination = journeyDestination,
                initialDestinationLat = destinationLat,
                initialDestinationLng = destinationLng,
                selectedTransport = TransportMode.valueOf(selectedTransport),
                vehicleNumber = vehicleNumber,
                onStartLocationSelected = { name, lat, lng ->
                    journeyStartLocation = name
                    startLat = lat
                    startLng = lng
                },
                onDestinationSelected = { name, lat, lng ->
                    journeyDestination = name
                    destinationLat = lat
                    destinationLng = lng
                },
                onTransportSelected = { selectedTransport = it.name },
                onVehicleNumberChange = { vehicleNumber = it },
                onBack = { showJourneySetup = false },
                onStartJourney = { route ->
                    activeRoute = route
                    journeyActive = true
                    showJourneySetup = false
                    selectedTab = HomeTab.Home

                    // Schedule the journey check-in.
                    JourneyCheckInScheduler
                        .scheduleMidJourneyCheckIn(
                            context = context,
                            etaSeconds = route?.durationSeconds ?: 0L
                        )

                    // Android 13+ requires notification permission.
                    if (
                        android.os.Build.VERSION.SDK_INT >=
                        android.os.Build.VERSION_CODES.TIRAMISU
                    ) {
                        notificationPermissionLauncher.launch(
                            Manifest.permission.POST_NOTIFICATIONS
                        )
                    }
                }
            )
            return@Scaffold
        }

        when (selectedTab) {
            HomeTab.Home -> {
                HomeDashboard(
                    userName = userProfile.fullName.ifBlank { "Saaya User" },
                    journeyActive = journeyActive,
                    destination = journeyDestination,
                    transportMode = TransportMode.valueOf(selectedTransport),
                    vehicleNumber = vehicleNumber,
                    route = activeRoute,
                    contentPadding = innerPadding,
                    onStartJourney = { showJourneySetup = true },
                    onStopJourney = {
                        // Cancel any pending check-in when the journey ends.
                        JourneyCheckInScheduler
                            .cancelMidJourneyCheckIn(
                                context
                            )

                        journeyActive = false
                        journeyDestination = ""
                        journeyStartLocation = ""
                        startLat = null
                        startLng = null
                        destinationLat = null
                        destinationLng = null
                        vehicleNumber = ""
                        activeRoute = null
                        selectedTransport = TransportMode.WALKING.name
                    },
                    onIsolationClick = { selectedTab = HomeTab.Isolation },
                    onGroupClick = { selectedTab = HomeTab.InstantGroup },
                    onTrustedCircleClick = { selectedTab = HomeTab.TrustedCircle },
                    onShareJourney = {
                        if (journeyActive && activeRoute != null) {
                            val minutes = ((activeRoute?.durationSeconds ?: 0) + 59) / 60
                            JourneyShareHelper.shareJourney(
                                context = context,
                                startLocation = journeyStartLocation,
                                destination = journeyDestination,
                                transportMode = TransportMode.valueOf(selectedTransport).title,
                                etaMinutes = minutes.toInt(),
                                distanceKm = (activeRoute?.distanceMeters ?: 0) / 1000.0,
                                latitude = startLat,
                                longitude = startLng
                            )
                        }
                    }
                )
            }
            HomeTab.Isolation -> IsolateScreen(contentPadding = innerPadding)
            HomeTab.InstantGroup -> InstantGroupScreen(contentPadding = innerPadding)
            HomeTab.TrustedCircle -> TrustedCircleScreen(contentPadding = innerPadding)
            HomeTab.Profile -> {
                ProfileScreen(
                    profile = userProfile,
                    contentPadding = innerPadding,
                    onSaveSosContact = onSaveSosContact,
                    onResetOnboarding = onResetOnboarding
                )
            }
        }
    }

    /* ============================================================
       SOS CONFIRMATION
       ============================================================ */

    if (showCallConfirmation) {

        AlertDialog(

            onDismissRequest = {
                showCallConfirmation = false
            },

            title = {
                Text("Call your SOS contact?")
            },

            text = {
                Text(
                    "Saaya will call ${
                        maskSosNumber(
                            userProfile.sosContactNumber
                        )
                    } immediately."
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {

                        showCallConfirmation = false
                        callSosContact()

                    }
                ) {

                    Text(
                        "Call now",
                        color = SaayaEmergencyRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        showCallConfirmation = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    sosError?.let { error ->

        AlertDialog(

            onDismissRequest = {
                sosError = null
            },

            title = {
                Text("SOS calling unavailable")
            },

            text = {
                Text(error)
            },

            confirmButton = {

                TextButton(
                    onClick = {

                        sosError = null
                        selectedTab = HomeTab.Profile

                    }
                ) {
                    Text("Open Profile")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        sosError = null
                    }
                ) {
                    Text("Close")
                }
            }
        )
    }

}


private fun maskSosNumber(
    phoneNumber: String
): String {
    if (phoneNumber.length <= 4) {
        return phoneNumber
    }

    return "••••••${phoneNumber.takeLast(4)}"
}


/* ================================================================
   PLACES INITIALIZATION
   ================================================================ */

private fun initializePlaces(
    context: Context
) {

    if (Places.isInitialized()) {
        return
    }


    val appInfo =
        context.packageManager.getApplicationInfo(
            context.packageName,
            PackageManager.GET_META_DATA
        )


    val apiKey =
        appInfo.metaData
            ?.getString(
                "com.google.android.geo.API_KEY"
            )
            ?: return


    if (
        apiKey.isBlank() ||
        apiKey == "YOUR_API_KEY_HERE"
    ) {
        Log.e(
            "SAAYA_PLACES",
            "Google Maps API key is missing."
        )

        return
    }


    try {
        Places.initializeWithNewPlacesApiEnabled(
            context.applicationContext,
            apiKey
        )
        Log.d("SAAYA_PLACES", "Places SDK initialized successfully")
    } catch (e: Exception) {
        Log.e("SAAYA_PLACES", "Places SDK initialization failed", e)
    }
}


/* ================================================================
   HOME DASHBOARD
   ================================================================ */

@Composable
private fun HomeDashboard(

    userName: String,

    journeyActive: Boolean,

    destination: String,

    transportMode: TransportMode,

    vehicleNumber: String,

    route: RouteInfo?,

    contentPadding: PaddingValues,

    onStartJourney: () -> Unit,

    onStopJourney: () -> Unit,

    onIsolationClick: () -> Unit,

    onGroupClick: () -> Unit,

    onTrustedCircleClick: () -> Unit,

    onShareJourney: () -> Unit

) {

    Column(

        modifier =
            Modifier
                .fillMaxSize()
                .background(
                    SaayaWhite
                )
                .padding(
                    contentPadding
                )
                .statusBarsPadding()
                .verticalScroll(
                    rememberScrollState()
                )
                .padding(
                    horizontal = 18.dp
                )
                .padding(
                    top = 10.dp,
                    bottom = 100.dp
                )
    ) {

        HomeHeader(
            userName
        )


        Spacer(
            Modifier.height(22.dp)
        )


        if (journeyActive) {

            ActiveJourneyCard(

                destination =
                    destination,

                transportMode =
                    transportMode,

                vehicleNumber =
                    vehicleNumber,

                route =
                    route,

                onStopJourney =
                    onStopJourney
            )

        } else {

            StartJourneyCard(
                onStartJourney
            )
        }


        Spacer(
            Modifier.height(22.dp)
        )


        Text(
            text = "SHARE JOURNEY",
            color = SaayaTextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )


        Spacer(
            Modifier.height(11.dp)
        )

        /* ========================================================
           SHARE JOURNEY
           Separate from Quick Access.
           ======================================================== */

        Surface(
            modifier =
                Modifier.fillMaxWidth(),
            onClick =
                onShareJourney,
            shape =
                RoundedCornerShape(14.dp),
            color =
                if (journeyActive)
                    SaayaBlack
                else
                    SaayaSurface,
            border =
                if (journeyActive)
                    null
                else
                    BorderStroke(
                        1.dp,
                        SaayaBorder
                    )
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 15.dp,
                            vertical = 13.dp
                        ),
                verticalAlignment =
                    Alignment.CenterVertically
            ) {
                Surface(
                    modifier =
                        Modifier.size(38.dp),
                    shape =
                        CircleShape,
                    color =
                        SaayaWhite
                ) {
                    Box(
                        contentAlignment =
                            Alignment.Center
                    ) {
                        Icon(
                            imageVector =
                                Icons.Outlined.Share,
                            contentDescription =
                                "Share journey",
                            tint =
                                SaayaBlack,
                            modifier =
                                Modifier.size(19.dp)
                        )
                    }
                }

                Spacer(
                    Modifier.width(11.dp)
                )

                Column(
                    modifier =
                        Modifier.weight(1f)
                ) {
                    Text(
                        text =
                            if (journeyActive)
                                "Share active journey"
                            else
                                "Share journey",
                        color =
                            if (journeyActive)
                                SaayaWhite
                            else
                                SaayaBlack,
                        fontSize = 11.sp,
                        fontWeight =
                            FontWeight.Bold
                    )

                    Spacer(
                        Modifier.height(2.dp)
                    )

                    Text(
                        text =
                            if (journeyActive)
                                "Send journey details to a trusted contact"
                            else
                                "Start a journey first to share its details",
                        color =
                            if (journeyActive)
                                SaayaWhite.copy(alpha = 0.70f)
                            else
                                SaayaTextSecondary,
                        fontSize = 9.sp
                    )
                }

                Icon(
                    imageVector =
                        Icons.Outlined.ArrowForward,
                    contentDescription =
                        null,
                    tint =
                        if (journeyActive)
                            SaayaWhite
                        else
                            SaayaTextSecondary,
                    modifier =
                        Modifier.size(18.dp)
                )
            }
        }

        Spacer(
            Modifier.height(22.dp)
        )

        Text(
            text = "QUICK ACCESS",
            color = SaayaTextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )


        Spacer(
            Modifier.height(10.dp)
        )


        Row(

            modifier =
                Modifier.fillMaxWidth(),

            horizontalArrangement =
                Arrangement.spacedBy(
                    10.dp
                )
        ) {

            QuickAccessCard(

                modifier =
                    Modifier.weight(1f),

                icon =
                    Icons.Outlined.HealthAndSafety,

                title =
                    "Isolation",

                onClick =
                    onIsolationClick
            )


            QuickAccessCard(

                modifier =
                    Modifier.weight(1f),

                icon =
                    Icons.Outlined.Groups,

                title =
                    "Instant Group",

                onClick =
                    onGroupClick
            )


            QuickAccessCard(

                modifier =
                    Modifier.weight(1f),

                icon =
                    Icons.Outlined.Person,

                title =
                    "Trusted Circle",

                onClick =
                    onTrustedCircleClick
            )
        }


        Spacer(
            Modifier.height(20.dp)
        )


        SafetyStatusCard(
            journeyActive
        )
    }
}


/* ================================================================
   HEADER
   ================================================================ */

@Composable
private fun HomeHeader(
    userName: String
) {

    Column {

        Row(

            modifier =
                Modifier.fillMaxWidth(),

            verticalAlignment =
                Alignment.CenterVertically
        ) {

            Icon(

                imageVector =
                    Icons.Filled.Shield,

                contentDescription =
                    "Saaya",

                tint =
                    SaayaBlack,

                modifier =
                    Modifier.size(24.dp)
            )


            Spacer(
                Modifier.width(8.dp)
            )


            Text(

                text =
                    "saaya",

                color =
                    SaayaBlack,

                fontSize = 23.sp,

                fontWeight =
                    FontWeight.Bold
            )


            Spacer(
                Modifier.weight(1f)
            )


            Surface(

                modifier =
                    Modifier.size(40.dp),

                shape =
                    CircleShape,

                color =
                    SaayaSurface,

                border =
                    BorderStroke(
                        1.dp,
                        SaayaBorder
                    )
            ) {

                Box(
                    contentAlignment =
                        Alignment.Center
                ) {

                    Icon(

                        imageVector =
                            Icons.Outlined.Person,

                        contentDescription =
                            "Profile",

                        tint =
                            SaayaBlack,

                        modifier =
                            Modifier.size(21.dp)
                    )
                }
            }
        }


        Spacer(
            Modifier.height(17.dp)
        )


        Text(
            "Good evening,",
            color =
                SaayaTextSecondary,
            fontSize = 13.sp
        )


        Text(

            text =
                userName,

            color =
                SaayaBlack,

            fontSize = 22.sp,

            fontWeight =
                FontWeight.SemiBold
        )


        Spacer(
            Modifier.height(8.dp)
        )


        Row(
            verticalAlignment =
                Alignment.CenterVertically
        ) {

            Surface(

                modifier =
                    Modifier.size(7.dp),

                shape =
                    CircleShape,

                color =
                    SaayaSuccessGreen
            ) {}


            Spacer(
                Modifier.width(6.dp)
            )


            Text(

                text =
                    "SAFETY SERVICES ACTIVE",

                color =
                    SaayaSuccessGreen,

                fontSize = 9.sp,

                fontWeight =
                    FontWeight.Bold
            )
        }
    }
}


/* ================================================================
   START JOURNEY
   ================================================================ */

@Composable
private fun StartJourneyCard(
    onStartJourney: () -> Unit
) {

    Surface(

        modifier =
            Modifier.fillMaxWidth(),

        shape =
            RoundedCornerShape(18.dp),

        color =
            SaayaBlack
    ) {

        Column(

            modifier =
                Modifier.padding(18.dp)
        ) {

            Text(

                "GOING SOMEWHERE?",

                color =
                    Color.LightGray,

                fontSize = 9.sp,

                fontWeight =
                    FontWeight.Bold
            )


            Spacer(
                Modifier.height(6.dp)
            )


            Text(

                "Start a protected journey.",

                color =
                    SaayaWhite,

                fontSize = 20.sp,

                fontWeight =
                    FontWeight.SemiBold
            )


            Spacer(
                Modifier.height(5.dp)
            )


            Text(

                "GPS tracking • ETA monitoring • Check-ins",

                color =
                    Color.LightGray,

                fontSize = 11.sp
            )


            Spacer(
                Modifier.height(15.dp)
            )


            Button(

                onClick =
                    onStartJourney,

                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp),

                shape =
                    RoundedCornerShape(11.dp),

                colors =
                    ButtonDefaults.buttonColors(

                        containerColor =
                            SaayaWhite,

                        contentColor =
                            SaayaBlack
                    )
            ) {

                Text(

                    "Start a Journey",

                    fontSize = 14.sp,

                    fontWeight =
                        FontWeight.Bold
                )


                Spacer(
                    Modifier.width(7.dp)
                )


                Icon(
                    Icons.Outlined.ArrowForward,
                    contentDescription =
                        null
                )
            }
        }
    }
}


/* ================================================================
   ACTIVE JOURNEY
   ================================================================ */

@Composable
private fun ActiveJourneyCard(

    destination: String,

    transportMode: TransportMode,

    vehicleNumber: String,

    route: RouteInfo?,

    onStopJourney: () -> Unit

) {

    Column {

        Row(

            modifier =
                Modifier.fillMaxWidth(),

            verticalAlignment =
                Alignment.CenterVertically
        ) {

            Column(
                modifier =
                    Modifier.weight(1f)
            ) {

                Text(

                    "JOURNEY ACTIVE",

                    color =
                        SaayaSuccessGreen,

                    fontSize = 9.sp,

                    fontWeight =
                        FontWeight.Bold
                )


                Text(

                    destination.ifBlank {
                        "Your destination"
                    },

                    color =
                        SaayaBlack,

                    fontSize = 20.sp,

                    fontWeight =
                        FontWeight.SemiBold
                )
            }


            Surface(

                shape =
                    RoundedCornerShape(20.dp),

                color =
                    SaayaSuccessGreen.copy(
                        alpha = 0.1f
                    )
            ) {

                Text(

                    "● LIVE",

                    color =
                        SaayaSuccessGreen,

                    fontSize = 9.sp,

                    fontWeight =
                        FontWeight.Bold,

                    modifier =
                        Modifier.padding(
                            horizontal = 10.dp,
                            vertical = 6.dp
                        )
                )
            }
        }


        Spacer(
            Modifier.height(12.dp)
        )


        JourneyMap(
            route =
                route,

            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(215.dp)
        )


        Spacer(
            Modifier.height(10.dp)
        )


        Row(

            modifier =
                Modifier.fillMaxWidth(),

            horizontalArrangement =
                Arrangement.spacedBy(8.dp)
        ) {

            JourneyMetric(

                Modifier.weight(1f),

                "ETA",

                route?.etaText ?: "—"
            )


            JourneyMetric(

                Modifier.weight(1f),

                "DISTANCE",

                route?.distanceText ?: "—"
            )


            JourneyMetric(

                Modifier.weight(1f),

                "MODE",

                transportMode.title
            )
        }


        if (
            vehicleNumber.isNotBlank() &&
            transportMode !=
            TransportMode.WALKING
        ) {

            Spacer(
                Modifier.height(8.dp)
            )


            Surface(

                modifier =
                    Modifier.fillMaxWidth(),

                shape =
                    RoundedCornerShape(10.dp),

                color =
                    SaayaSurface
            ) {

                Row(

                    modifier =
                        Modifier.padding(11.dp),

                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    Icon(

                        Icons.Outlined.DirectionsCar,

                        contentDescription =
                            null,

                        tint =
                            SaayaBlack,

                        modifier =
                            Modifier.size(17.dp)
                    )


                    Spacer(
                        Modifier.width(7.dp)
                    )


                    Text(

                        vehicleNumber,

                        color =
                            SaayaBlack,

                        fontSize = 11.sp,

                        fontWeight =
                            FontWeight.SemiBold
                    )
                }
            }
        }


        Spacer(
            Modifier.height(12.dp)
        )


        Button(

            onClick =
                onStopJourney,

            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(44.dp),

            shape =
                RoundedCornerShape(11.dp),

            colors =
                ButtonDefaults.outlinedButtonColors(
                    contentColor =
                        SaayaBlack
                ),

            border =
                BorderStroke(
                    1.dp,
                    SaayaBlack
                )
        ) {

            Text(
                "Stop Journey",
                fontSize = 12.sp,
                fontWeight =
                    FontWeight.SemiBold
            )
        }
    }
}


/* ================================================================
   JOURNEY METRIC
   ================================================================ */

@Composable
private fun JourneyMetric(

    modifier: Modifier,

    title: String,

    value: String

) {

    Surface(

        modifier =
            modifier,

        shape =
            RoundedCornerShape(11.dp),

        color =
            SaayaSurface
    ) {

        Column(

            modifier =
                Modifier.padding(10.dp)
        ) {

            Text(

                title,

                color =
                    SaayaTextSecondary,

                fontSize = 8.sp,

                fontWeight =
                    FontWeight.Bold
            )


            Spacer(
                Modifier.height(3.dp)
            )


            Text(

                value,

                color =
                    SaayaBlack,

                fontSize = 10.sp,

                fontWeight =
                    FontWeight.SemiBold
            )
        }
    }
}


/* ================================================================
   QUICK ACCESS
   ================================================================ */

@Composable
private fun QuickAccessCard(

    modifier: Modifier,

    icon: ImageVector,

    title: String,

    onClick: () -> Unit

) {

    Surface(

        modifier =
            modifier.height(72.dp),

        shape =
            RoundedCornerShape(14.dp),

        color =
            SaayaWhite,

        border =
            BorderStroke(
                1.dp,
                SaayaBorder
            ),

        onClick =
            onClick
    ) {

        Column(

            modifier =
                Modifier.padding(11.dp),

            verticalArrangement =
                Arrangement.Center,

            horizontalAlignment =
                Alignment.CenterHorizontally
        ) {

            Icon(

                imageVector =
                    icon,

                contentDescription =
                    title,

                tint =
                    SaayaBlack,

                modifier =
                    Modifier.size(21.dp)
            )


            Spacer(
                Modifier.height(6.dp)
            )


            Text(

                title,

                color =
                    SaayaBlack,

                fontSize = 10.sp,

                fontWeight =
                    FontWeight.SemiBold,

                textAlign =
                    TextAlign.Center
            )
        }
    }
}


/* ================================================================
   SAFETY STATUS
   ================================================================ */

@Composable
private fun SafetyStatusCard(
    journeyActive: Boolean
) {

    Surface(

        modifier =
            Modifier.fillMaxWidth(),

        shape =
            RoundedCornerShape(15.dp),

        color =
            SaayaSurface
    ) {

        Row(

            modifier =
                Modifier.padding(14.dp),

            verticalAlignment =
                Alignment.CenterVertically
        ) {

            Surface(

                modifier =
                    Modifier.size(40.dp),

                shape =
                    CircleShape,

                color =
                    SaayaWhite
            ) {

                Box(
                    contentAlignment =
                        Alignment.Center
                ) {

                    Icon(

                        Icons.Filled.Shield,

                        contentDescription =
                            null,

                        tint =
                            SaayaSuccessGreen,

                        modifier =
                            Modifier.size(20.dp)
                    )
                }
            }


            Spacer(
                Modifier.width(10.dp)
            )


            Column {

                Text(

                    if (journeyActive)
                        "JOURNEY PROTECTED"
                    else
                        "SAAYA IS READY",

                    color =
                        SaayaBlack,

                    fontSize = 10.sp,

                    fontWeight =
                        FontWeight.Bold
                )


                Spacer(
                    Modifier.height(2.dp)
                )


                Text(

                    if (journeyActive)
                        "Your Trusted Circle can follow your journey."
                    else
                        "Your safety tools are available whenever you need them.",

                    color =
                        SaayaTextSecondary,

                    fontSize = 9.sp
                )
            }
        }
    }
}




/* ================================================================
   SOS BUTTON
   ================================================================ */

@Composable
private fun SmallSosButton(
    onClick: () -> Unit
) {
    Surface(
        onClick =
            onClick,
        shape =
            RoundedCornerShape(22.dp),
        color =
            SaayaWhite,
        border =
            BorderStroke(
                1.dp,
                SaayaEmergencyRed
            ),
        shadowElevation =
            4.dp
    ) {
        Text(
            "SOS",
            color =
                SaayaEmergencyRed,
            fontSize =
                11.sp,
            fontWeight =
                FontWeight.Bold,
            modifier =
                Modifier.padding(
                    horizontal = 16.dp,
                    vertical = 9.dp
                )
        )
    }
}


/* ================================================================
   JOURNEY SETUP
   ================================================================ */

@Composable
private fun JourneySetupScreen(

    contentPadding: PaddingValues,

    initialStartLocation: String,

    initialStartLat: Double?,

    initialStartLng: Double?,

    initialDestination: String,

    initialDestinationLat: Double?,

    initialDestinationLng: Double?,

    selectedTransport: TransportMode,

    vehicleNumber: String,

    onStartLocationSelected:
        (String, Double, Double) -> Unit,

    onDestinationSelected:
        (String, Double, Double) -> Unit,

    onTransportSelected:
        (TransportMode) -> Unit,

    onVehicleNumberChange:
        (String) -> Unit,

    onBack: () -> Unit,

    onStartJourney:
        (RouteInfo?) -> Unit

) {

    val context =
        LocalContext.current


    var startLocationText by rememberSaveable {
        mutableStateOf(
            initialStartLocation
        )
    }


    var destinationText by rememberSaveable {
        mutableStateOf(
            initialDestination
        )
    }


    var startLat by rememberSaveable {
        mutableStateOf(
            initialStartLat
        )
    }


    var startLng by rememberSaveable {
        mutableStateOf(
            initialStartLng
        )
    }


    var destinationLat by rememberSaveable {
        mutableStateOf(
            initialDestinationLat
        )
    }


    var destinationLng by rememberSaveable {
        mutableStateOf(
            initialDestinationLng
        )
    }


    var route by remember {
        mutableStateOf<RouteInfo?>(null)
    }


    var routeLoading by remember {
        mutableStateOf(false)
    }


    var routeError by remember {
        mutableStateOf<String?>(null)
    }


    var currentDeviceLocation by remember {
        mutableStateOf<Location?>(null)
    }


    val locationPermissionLauncher =

        rememberLauncherForActivityResult(

            ActivityResultContracts
                .RequestMultiplePermissions()

        ) {

            if (
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) ==
                PackageManager.PERMISSION_GRANTED
            ) {

                getCurrentLocation(
                    context
                ) {

                    currentDeviceLocation =
                        it

                    if (
                        startLat == null &&
                        startLng == null
                    ) {

                        startLat =
                            it.latitude

                        startLng =
                            it.longitude

                        startLocationText = ""
                    }
                }
            }
        }


    LaunchedEffect(Unit) {

        if (
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) ==
            PackageManager.PERMISSION_GRANTED
        ) {

            getCurrentLocation(
                context
            ) {

                currentDeviceLocation =
                    it

                if (
                    startLat == null &&
                    startLng == null
                ) {

                    startLat =
                        it.latitude

                    startLng =
                        it.longitude

                    startLocationText = ""
                }
            }

        } else {

            locationPermissionLauncher.launch(

                arrayOf(

                    Manifest.permission.ACCESS_FINE_LOCATION,

                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }


    /*
     * Automatically calculate ETA whenever
     * both locations and transport are available.
     */

    LaunchedEffect(
        startLat,
        startLng,
        destinationLat,
        destinationLng,
        selectedTransport
    ) {

        if (
            startLat != null &&
            startLng != null &&
            destinationLat != null &&
            destinationLng != null
        ) {

            routeLoading =
                true

            routeError =
                null

            route =
                computeRoute(

                    context = context,

                    origin =
                        LatLng(
                            startLat!!,
                            startLng!!
                        ),

                    destination =
                        LatLng(
                            destinationLat!!,
                            destinationLng!!
                        ),

                    transport =
                        selectedTransport
                )

            if (route == null) {

                routeError =
                    "Couldn't calculate a route. Check your connection and Maps API setup."
            }

            routeLoading =
                false
        }
    }


    val needsVehicleDetails =
        selectedTransport ==
                TransportMode.CAB ||
                selectedTransport ==
                TransportMode.TWO_WHEELER ||
                selectedTransport ==
                TransportMode.CAR


    Column(

        modifier =
            Modifier
                .fillMaxSize()
                .background(
                    SaayaWhite
                )
                .padding(
                    contentPadding
                )
                .statusBarsPadding()
                .verticalScroll(
                    rememberScrollState()
                )
                .padding(
                    horizontal = 18.dp
                )
                .padding(
                    top = 8.dp,
                    bottom = 30.dp
                )
    ) {

        /* ========================================================
           HEADER
           ======================================================== */

        Row(

            modifier =
                Modifier.fillMaxWidth(),

            verticalAlignment =
                Alignment.CenterVertically
        ) {

            Surface(

                modifier =
                    Modifier.size(42.dp),

                shape =
                    CircleShape,

                color =
                    SaayaSurface,

                border =
                    BorderStroke(
                        1.dp,
                        SaayaBorder
                    ),

                onClick =
                    onBack
            ) {

                Box(
                    contentAlignment =
                        Alignment.Center
                ) {

                    Icon(

                        Icons.AutoMirrored.Outlined.ArrowBack,

                        contentDescription =
                            "Back",

                        tint =
                            SaayaBlack
                    )
                }
            }


            Spacer(
                Modifier.width(13.dp)
            )


            Column {

                Text(

                    "Plan your journey",

                    color =
                        SaayaBlack,

                    fontSize = 21.sp,

                    fontWeight =
                        FontWeight.SemiBold
                )


                Text(

                    "Saaya will keep you connected.",

                    color =
                        SaayaTextSecondary,

                    fontSize = 11.sp
                )
            }
        }


        Spacer(
            Modifier.height(24.dp)
        )


        /* ========================================================
           LOCATIONS
           ======================================================== */

        SetupSectionTitle(
            "01",
            "Where are you going?"
        )


        Spacer(
            Modifier.height(11.dp)
        )


        PlaceSearchField(

            label =
                "Starting point",

            value =
                startLocationText,

            placeholder =
                "Current location",

            useCurrentLocation =
                true,

            currentLocation =
                currentDeviceLocation,

            onTextChanged = {

                startLocationText =
                    it

                startLat =
                    null

                startLng =
                    null
            },

            onPlaceSelected = { prediction ->

                fetchPlaceLocation(
                    context,
                    prediction.placeId
                ) { name, lat, lng ->

                    startLocationText =
                        name

                    startLat =
                        lat

                    startLng =
                        lng

                    onStartLocationSelected(
                        name,
                        lat,
                        lng
                    )
                }
            },

            onCurrentLocationSelected = {

                currentDeviceLocation?.let {

                    startLocationText = ""

                    startLat =
                        it.latitude

                    startLng =
                        it.longitude

                    onStartLocationSelected(

                        "Current location",

                        it.latitude,

                        it.longitude
                    )
                }
            }
        )


        Spacer(
            Modifier.height(9.dp)
        )


        PlaceSearchField(

            label =
                "Destination",

            value =
                destinationText,

            placeholder =
                "Search a place",

            useCurrentLocation =
                false,

            currentLocation =
                currentDeviceLocation,

            onTextChanged = {

                destinationText =
                    it

                destinationLat =
                    null

                destinationLng =
                    null

                route =
                    null
            },

            onPlaceSelected = { prediction ->

                fetchPlaceLocation(
                    context,
                    prediction.placeId
                ) { name, lat, lng ->

                    destinationText =
                        name

                    destinationLat =
                        lat

                    destinationLng =
                        lng

                    onDestinationSelected(
                        name,
                        lat,
                        lng
                    )
                }
            },

            onCurrentLocationSelected = null
        )


        /*
         * ETA preview appears immediately after
         * both places have been selected.
         */

        if (
            startLat != null &&
            startLng != null &&
            destinationLat != null &&
            destinationLng != null
        ) {

            Spacer(
                Modifier.height(14.dp)
            )


            RoutePreviewCard(

                route =
                    route,

                loading =
                    routeLoading,

                error =
                    routeError
            )
        }


        Spacer(
            Modifier.height(23.dp)
        )


        /* ========================================================
           TRANSPORT
           ======================================================== */

        SetupSectionTitle(
            "02",
            "How are you travelling?"
        )


        Spacer(
            Modifier.height(11.dp)
        )


        Column(
            verticalArrangement =
                Arrangement.spacedBy(9.dp)
        ) {

            Row(

                modifier =
                    Modifier.fillMaxWidth(),

                horizontalArrangement =
                    Arrangement.spacedBy(9.dp)
            ) {

                TransportOption(
                    Modifier.weight(1f),
                    TransportMode.WALKING,
                    selectedTransport ==
                            TransportMode.WALKING,
                    onTransportSelected
                )


                TransportOption(
                    Modifier.weight(1f),
                    TransportMode.CAB,
                    selectedTransport ==
                            TransportMode.CAB,
                    onTransportSelected
                )
            }


            Row(

                modifier =
                    Modifier.fillMaxWidth(),

                horizontalArrangement =
                    Arrangement.spacedBy(9.dp)
            ) {

                TransportOption(
                    Modifier.weight(1f),
                    TransportMode.TWO_WHEELER,
                    selectedTransport ==
                            TransportMode.TWO_WHEELER,
                    onTransportSelected
                )


                TransportOption(
                    Modifier.weight(1f),
                    TransportMode.CAR,
                    selectedTransport ==
                            TransportMode.CAR,
                    onTransportSelected
                )
            }


            Row(

                modifier =
                    Modifier.fillMaxWidth(),

                horizontalArrangement =
                    Arrangement.spacedBy(9.dp)
            ) {

                TransportOption(
                    Modifier.weight(1f),
                    TransportMode.BUS,
                    selectedTransport ==
                            TransportMode.BUS,
                    onTransportSelected
                )


                TransportOption(
                    Modifier.weight(1f),
                    TransportMode.METRO,
                    selectedTransport ==
                            TransportMode.METRO,
                    onTransportSelected
                )
            }
        }


        /* ========================================================
           VEHICLE
           ======================================================== */

        if (needsVehicleDetails) {

            Spacer(
                Modifier.height(23.dp)
            )


            SetupSectionTitle(
                "03",
                "Vehicle details"
            )


            Spacer(
                Modifier.height(10.dp)
            )


            OutlinedTextField(

                value =
                    vehicleNumber,

                onValueChange =
                    onVehicleNumberChange,

                modifier =
                    Modifier.fillMaxWidth(),

                label = {
                    Text("Vehicle number")
                },

                placeholder = {
                    Text("e.g. DL 01 AB 1234")
                },

                singleLine =
                    true,

                shape =
                    RoundedCornerShape(12.dp),

                colors =
                    journeyTextFieldColors()
            )
        }


        Spacer(
            Modifier.height(22.dp)
        )


        /* ========================================================
           START BUTTON
           ======================================================== */

        Button(

            onClick = {
                onStartJourney(route)
            },

            enabled =
                destinationLat != null &&
                        destinationLng != null &&
                        startLat != null &&
                        startLng != null &&
                        !routeLoading,

            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(52.dp),

            shape =
                RoundedCornerShape(12.dp),

            colors =
                ButtonDefaults.buttonColors(

                    containerColor =
                        SaayaBlack,

                    contentColor =
                        SaayaWhite,

                    disabledContainerColor =
                        SaayaBorder,

                    disabledContentColor =
                        SaayaTextSecondary
                )
        ) {

            Text(

                when {
                    routeLoading -> "Calculating route..."
                    route != null -> "Start Protected Journey"
                    else -> "Start Journey"
                },

                fontWeight =
                    FontWeight.Bold,

                fontSize = 14.sp
            )


            Spacer(
                Modifier.width(7.dp)
            )


            Icon(
                Icons.Outlined.ArrowForward,
                contentDescription =
                    null
            )
        }
    }
}


/* ================================================================
   PLACE SEARCH FIELD
   ================================================================ */

@Composable
private fun PlaceSearchField(

    label: String,

    value: String,

    placeholder: String,

    useCurrentLocation: Boolean,

    currentLocation: Location?,

    onTextChanged:
        (String) -> Unit,

    onPlaceSelected:
        (AutocompletePrediction) -> Unit,

    onCurrentLocationSelected:
    (() -> Unit)?

) {

    val context =
        LocalContext.current


    var predictions by remember {
        mutableStateOf(
            emptyList<AutocompletePrediction>()
        )
    }


    var showPredictions by remember {
        mutableStateOf(false)
    }

    var placesError by remember {
        mutableStateOf<String?>(null)
    }


    val sessionToken =
        remember {
            AutocompleteSessionToken
                .newInstance()
        }


    LaunchedEffect(Unit) {
        if (!Places.isInitialized()) {
            initializePlaces(context)
        }
    }

    LaunchedEffect(value) {

        if (value.length < 2) {

            predictions =
                emptyList()

            showPredictions =
                false

            return@LaunchedEffect
        }


        if (value.isBlank()) {
            return@LaunchedEffect
        }


        if (!Places.isInitialized()) {
            return@LaunchedEffect
        }


        val placesClient =
            Places.createClient(
                context
            )


        val requestBuilder =

            FindAutocompletePredictionsRequest
                .builder()
                .setQuery(value)
                .setCountries(
                    listOf("IN")
                )
                .setSessionToken(
                    sessionToken
                )


        currentLocation?.let {

            requestBuilder.setOrigin(

                LatLng(
                    it.latitude,
                    it.longitude
                )
            )
        }


        placesClient
            .findAutocompletePredictions(
                requestBuilder.build()
            )
            .addOnSuccessListener { response ->

                predictions =
                    response
                        .autocompletePredictions
                        .take(5)

                showPredictions =
                    predictions.isNotEmpty()
            }
            .addOnFailureListener { exception ->
                Log.e(
                    "SAAYA_PLACES",
                    "Autocomplete failed",
                    exception
                )
                predictions = emptyList()
                showPredictions = false
                placesError = placesErrorMessage(exception)
            }
    }


    Column {

        OutlinedTextField(

            value =
                value,

            onValueChange = {
                onTextChanged(it)
                placesError = null
                showPredictions = it.length >= 2
            },

            modifier =
                Modifier.fillMaxWidth(),

            label = {
                Text(label)
            },

            placeholder = {
                Text(placeholder)
            },

            leadingIcon = {

                Icon(

                    if (useCurrentLocation)
                        Icons.Outlined.LocationOn
                    else
                        Icons.Outlined.Search,

                    contentDescription =
                        null
                )
            },

            trailingIcon = {

                if (value.isNotBlank()) {

                    TextButton(

                        onClick = {

                            onTextChanged("")
                        }
                    ) {

                        Text(
                            "Clear",
                            fontSize = 9.sp
                        )
                    }
                }
            },

            singleLine =
                true,

            shape =
                RoundedCornerShape(12.dp),

            colors =
                journeyTextFieldColors()
        )


        placesError?.let { message ->
            Text(
                text = message,
                color = SaayaEmergencyRed,
                fontSize = 9.sp,
                modifier = Modifier.padding(top = 5.dp)
            )
        }

        if (
            useCurrentLocation &&
            value.isBlank() &&
            onCurrentLocationSelected != null
        ) {

            Surface(

                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .clickable {
                            onCurrentLocationSelected()
                        },

                color =
                    SaayaSurface,

                shape =
                    RoundedCornerShape(10.dp)
            ) {

                Row(

                    modifier =
                        Modifier.padding(13.dp),

                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    Icon(

                        Icons.Outlined.LocationOn,

                        contentDescription =
                            null,

                        tint =
                            SaayaBlack,

                        modifier =
                            Modifier.size(18.dp)
                    )


                    Spacer(
                        Modifier.width(10.dp)
                    )


                    Column {

                        Text(

                            "Current location",

                            color =
                                SaayaBlack,

                            fontSize = 11.sp,

                            fontWeight =
                                FontWeight.SemiBold
                        )


                        Text(

                            "Use your live GPS location",

                            color =
                                SaayaTextSecondary,

                            fontSize = 9.sp
                        )
                    }
                }
            }
        }


        if (
            showPredictions &&
            predictions.isNotEmpty()
        ) {

            Surface(

                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),

                color =
                    SaayaWhite,

                shape =
                    RoundedCornerShape(12.dp),

                shadowElevation =
                    5.dp,

                border =
                    BorderStroke(
                        1.dp,
                        SaayaBorder
                    )
            ) {

                Column {

                    predictions.forEachIndexed {
                            index,
                            prediction ->

                        PredictionRow(

                            prediction =
                                prediction,

                            onClick = {

                                showPredictions =
                                    false

                                onPlaceSelected(
                                    prediction
                                )
                            }
                        )

                        if (
                            index <
                            predictions.lastIndex
                        ) {

                            Spacer(
                                Modifier
                                    .height(1.dp)
                                    .background(
                                        SaayaBorder
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}


/* ================================================================
   PREDICTION ROW
   ================================================================ */

@Composable
private fun PredictionRow(

    prediction:
    AutocompletePrediction,

    onClick: () -> Unit

) {

    Row(

        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(
                    onClick = onClick
                )
                .padding(13.dp),

        verticalAlignment =
            Alignment.CenterVertically
    ) {

        Surface(

            modifier =
                Modifier.size(34.dp),

            shape =
                CircleShape,

            color =
                SaayaSurface
        ) {

            Box(
                contentAlignment =
                    Alignment.Center
            ) {

                Icon(

                    Icons.Outlined.LocationOn,

                    contentDescription =
                        null,

                    tint =
                        SaayaBlack,

                    modifier =
                        Modifier.size(17.dp)
                )
            }
        }


        Spacer(
            Modifier.width(10.dp)
        )


        Column(
            modifier =
                Modifier.weight(1f)
        ) {

            Text(

                prediction
                    .getPrimaryText(null)
                    .toString(),

                color =
                    SaayaBlack,

                fontSize = 11.sp,

                fontWeight =
                    FontWeight.SemiBold
            )


            Spacer(
                Modifier.height(2.dp)
            )


            Text(

                prediction
                    .getSecondaryText(null)
                    .toString(),

                color =
                    SaayaTextSecondary,

                fontSize = 9.sp,

                maxLines = 1
            )
        }
    }
}


private fun placesErrorMessage(exception: Exception): String {
    val message = exception.message.orEmpty()
    return when {
        message.contains("PERMISSION_DENIED", true) ||
                message.contains("REQUEST_DENIED", true) ->
            "Google Places access was denied. Check your API key and Places API (New)."
        message.contains("NETWORK", true) ||
                message.contains("Unable to resolve host", true) ->
            "No internet connection. Check your network and try again."
        else ->
            "Couldn't load place suggestions. Check your Google Maps setup."
    }
}


/* ================================================================
   FETCH PLACE LOCATION
   ================================================================ */

private fun fetchPlaceLocation(

    context: Context,

    placeId: String,

    onResult:
        (String, Double, Double) -> Unit

) {

    if (!Places.isInitialized()) {
        return
    }


    val placesClient =
        Places.createClient(
            context
        )


    val placeFields =
        listOf(

            Place.Field.DISPLAY_NAME,

            Place.Field.LOCATION
        )


    val request =
        FetchPlaceRequest
            .builder(
                placeId,
                placeFields
            )
            .build()


    placesClient
        .fetchPlace(request)
        .addOnSuccessListener { response ->
            val place = response.place
            val location = place.location

            if (location != null) {
                onResult(
                    place.displayName?.toString() ?: "Selected location",
                    location.latitude,
                    location.longitude
                )
            } else {
                Log.e("SAAYA_PLACES", "Selected place has no location: $placeId")
            }
        }
        .addOnFailureListener { exception ->
            Log.e(
                "SAAYA_PLACES",
                "Fetch place failed for $placeId",
                exception
            )
        }
}


/* ================================================================
   ROUTES API
   ================================================================ */

private suspend fun computeRoute(

    context: Context,

    origin: LatLng,

    destination: LatLng,

    transport: TransportMode

): RouteInfo? = withContext(
    Dispatchers.IO
) {

    try {

        val appInfo =
            context.packageManager
                .getApplicationInfo(
                    context.packageName,
                    PackageManager.GET_META_DATA
                )


        val apiKey =
            appInfo.metaData
                ?.getString("com.project.saaya.ROUTES_API_KEY")
                ?.takeIf { it.isNotBlank() }
                ?: appInfo.metaData
                    ?.getString("com.google.android.geo.API_KEY")
                ?: return@withContext null


        if (
            apiKey.isBlank() ||
            apiKey == "YOUR_API_KEY_HERE"
        ) {
            return@withContext null
        }


        val url =
            URL(
                "https://routes.googleapis.com/directions/v2:computeRoutes"
            )


        val connection =
            url.openConnection()
                    as HttpURLConnection


        connection.requestMethod =
            "POST"

        connection.doOutput =
            true

        connection.connectTimeout =
            10000

        connection.readTimeout =
            10000


        connection.setRequestProperty(
            "Content-Type",
            "application/json"
        )


        connection.setRequestProperty(
            "X-Goog-Api-Key",
            apiKey
        )


        connection.setRequestProperty(

            "X-Goog-FieldMask",

            "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline"
        )





        val routingPreference =
            if (
                transport.routesMode == "DRIVE" ||
                transport.routesMode == "TWO_WHEELER"
            ) {
                "TRAFFIC_AWARE"
            } else {
                "ROUTING_PREFERENCE_UNSPECIFIED"
            }


        val requestBody =

            JSONObject().apply {

                put(

                    "origin",

                    JSONObject().apply {

                        put(

                            "location",

                            JSONObject().apply {

                                put(

                                    "latLng",

                                    JSONObject().apply {

                                        put(
                                            "latitude",
                                            origin.latitude
                                        )

                                        put(
                                            "longitude",
                                            origin.longitude
                                        )
                                    }
                                )
                            }
                        )
                    }
                )


                put(

                    "destination",

                    JSONObject().apply {

                        put(

                            "location",

                            JSONObject().apply {

                                put(

                                    "latLng",

                                    JSONObject().apply {

                                        put(
                                            "latitude",
                                            destination.latitude
                                        )

                                        put(
                                            "longitude",
                                            destination.longitude
                                        )
                                    }
                                )
                            }
                        )
                    }
                )


                put(
                    "travelMode",
                    transport.routesMode
                )


                put(
                    "routingPreference",
                    routingPreference
                )


                put(
                    "computeAlternativeRoutes",
                    false
                )


                put(
                    "languageCode",
                    "en-IN"
                )


                put(
                    "units",
                    "METRIC"
                )
            }


        connection
            .outputStream
            .use { output ->

                output.write(
                    requestBody
                        .toString()
                        .toByteArray()
                )
            }


        val responseCode =
            connection.responseCode


        if (responseCode !in 200..299) {
            val errorBody = try {
                connection.errorStream
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    ?: "No error body"
            } catch (e: Exception) {
                "Unable to read error body: ${e.message}"
            }

            Log.e(
                "SAAYA_ROUTES",
                "Routes API error: $responseCode\n$errorBody"
            )

            return@withContext null
        }


        val responseText =
            connection
                .inputStream
                .bufferedReader()
                .use {
                    it.readText()
                }


        val json =
            JSONObject(
                responseText
            )


        val routes =
            json.optJSONArray(
                "routes"
            )


        if (
            routes == null ||
            routes.length() == 0
        ) {

            return@withContext null
        }


        val route =
            routes.getJSONObject(0)


        val durationString =
            route.getString(
                "duration"
            )


        val durationSeconds =
            durationString
                .removeSuffix("s")
                .toDouble()
                .toLong()


        val distanceMeters =
            route.getInt(
                "distanceMeters"
            )


        val encodedPolyline =
            route
                .optJSONObject(
                    "polyline"
                )
                ?.optString(
                    "encodedPolyline",
                    ""
                )
                ?: ""


        val points =
            decodePolyline(
                encodedPolyline
            )


        RouteInfo(

            durationSeconds =
                durationSeconds,

            distanceMeters =
                distanceMeters,

            polyline =
                points
        )

    } catch (e: Exception) {

        Log.e(
            "SAAYA_ROUTES",
            "Route calculation failed",
            e
        )

        null
    }
}


/* ================================================================
   POLYLINE DECODER
   ================================================================ */

private fun decodePolyline(
    encoded: String
): List<LatLng> {

    val poly =
        ArrayList<LatLng>()

    var index =
        0

    var lat =
        0

    var lng =
        0


    while (
        index <
        encoded.length
    ) {

        var shift =
            0

        var result =
            0


        while (true) {

            val b =
                encoded[index++]
                    .code - 63

            result =
                result or
                        ((b and 0x1f) shl shift)

            shift += 5

            if (b < 0x20) {
                break
            }
        }


        val deltaLat =
            if (
                result and 1 != 0
            ) {
                (result shr 1)
                    .inv()
            } else {
                result shr 1
            }


        lat +=
            deltaLat


        shift =
            0

        result =
            0


        while (true) {

            val b =
                encoded[index++]
                    .code - 63

            result =
                result or
                        ((b and 0x1f) shl shift)

            shift += 5

            if (b < 0x20) {
                break
            }
        }


        val deltaLng =
            if (
                result and 1 != 0
            ) {
                (result shr 1)
                    .inv()
            } else {
                result shr 1
            }


        lng +=
            deltaLng


        poly.add(

            LatLng(

                lat / 1E5,

                lng / 1E5
            )
        )
    }


    return poly
}


/* ================================================================
   ROUTE PREVIEW
   ================================================================ */

@Composable
private fun RoutePreviewCard(

    route: RouteInfo?,

    loading: Boolean,

    error: String?

) {

    Surface(

        modifier =
            Modifier.fillMaxWidth(),

        shape =
            RoundedCornerShape(14.dp),

        color =
            SaayaSurface
    ) {

        Row(

            modifier =
                Modifier.padding(14.dp),

            verticalAlignment =
                Alignment.CenterVertically
        ) {

            Surface(

                modifier =
                    Modifier.size(42.dp),

                shape =
                    CircleShape,

                color =
                    SaayaWhite
            ) {

                Box(
                    contentAlignment =
                        Alignment.Center
                ) {

                    Icon(

                        Icons.Outlined.LocationOn,

                        contentDescription =
                            null,

                        tint =
                            SaayaBlack,

                        modifier =
                            Modifier.size(20.dp)
                    )
                }
            }


            Spacer(
                Modifier.width(10.dp)
            )


            Column(
                modifier =
                    Modifier.weight(1f)
            ) {

                Text(

                    "ROUTE PREVIEW",

                    color =
                        SaayaTextSecondary,

                    fontSize = 8.sp,

                    fontWeight =
                        FontWeight.Bold
                )


                Spacer(
                    Modifier.height(4.dp)
                )


                when {

                    loading -> {

                        Text(

                            "Calculating ETA...",

                            color =
                                SaayaBlack,

                            fontSize = 12.sp,

                            fontWeight =
                                FontWeight.SemiBold
                        )
                    }


                    route != null -> {

                        Text(

                            "${route.etaText}  •  ${route.distanceText}",

                            color =
                                SaayaBlack,

                            fontSize = 13.sp,

                            fontWeight =
                                FontWeight.SemiBold
                        )
                    }


                    error != null -> {

                        Text(

                            error,

                            color =
                                SaayaEmergencyRed,

                            fontSize = 9.sp
                        )
                    }


                    else -> {

                        Text(

                            "Select your destination",

                            color =
                                SaayaTextSecondary,

                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}


/* ================================================================
   LIVE JOURNEY MAP
   ================================================================ */

@Composable
private fun JourneyMap(

    route: RouteInfo?,

    modifier: Modifier

) {

    val cameraPositionState =
        rememberCameraPositionState()


    val routePoints =
        route?.polyline
            ?: emptyList()


    LaunchedEffect(
        routePoints
    ) {

        if (
            routePoints.isNotEmpty()
        ) {

            cameraPositionState.animate(

                CameraUpdateFactory
                    .newLatLngZoom(
                        routePoints[
                            routePoints.size / 2
                        ],
                        13f
                    )
            )
        }
    }


    Surface(

        modifier =
            modifier,

        shape =
            RoundedCornerShape(16.dp),

        color =
            SaayaSurface
    ) {

        GoogleMap(

            modifier =
                Modifier.fillMaxSize(),

            cameraPositionState =
                cameraPositionState,

            properties =
                MapProperties(),

            uiSettings =
                MapUiSettings(

                    zoomControlsEnabled =
                        false,

                    compassEnabled =
                        false,

                    mapToolbarEnabled =
                        false
                )
        ) {

            if (
                routePoints.isNotEmpty()
            ) {

                Polyline(

                    points =
                        routePoints,

                    width =
                        9f
                )


                Marker(

                    state =
                        rememberMarkerState(
                            position = routePoints.first()
                        ),

                    title =
                        "Start"
                )


                Marker(

                    state =
                        rememberMarkerState(
                            position = routePoints.last()
                        ),

                    title =
                        "Destination"
                )
            }
        }
    }
}


/* ================================================================
   TRANSPORT OPTION
   ================================================================ */

@Composable
private fun TransportOption(

    modifier: Modifier,

    mode: TransportMode,

    selected: Boolean,

    onClick:
        (TransportMode) -> Unit

) {

    Surface(

        modifier =
            modifier.height(73.dp),

        shape =
            RoundedCornerShape(12.dp),

        color =
            if (selected)
                SaayaBlack
            else
                SaayaWhite,

        border =
            if (selected)
                null
            else
                BorderStroke(
                    1.dp,
                    SaayaBorder
                ),

        onClick = {
            onClick(mode)
        }
    ) {

        Column(

            modifier =
                Modifier.padding(9.dp),

            horizontalAlignment =
                Alignment.CenterHorizontally,

            verticalArrangement =
                Arrangement.Center
        ) {

            Icon(

                mode.icon,

                contentDescription =
                    mode.title,

                tint =
                    if (selected)
                        SaayaWhite
                    else
                        SaayaBlack,

                modifier =
                    Modifier.size(21.dp)
            )


            Spacer(
                Modifier.height(5.dp)
            )


            Text(

                mode.title,

                color =
                    if (selected)
                        SaayaWhite
                    else
                        SaayaBlack,

                fontSize = 9.sp,

                fontWeight =
                    if (selected)
                        FontWeight.SemiBold
                    else
                        FontWeight.Normal,

                textAlign =
                    TextAlign.Center
            )
        }
    }
}


/* ================================================================
   SETUP TITLE
   ================================================================ */

@Composable
private fun SetupSectionTitle(

    number: String,

    title: String

) {

    Row(

        verticalAlignment =
            Alignment.CenterVertically
    ) {

        Surface(

            modifier =
                Modifier.size(27.dp),

            shape =
                CircleShape,

            color =
                SaayaBlack
        ) {

            Box(
                contentAlignment =
                    Alignment.Center
            ) {

                Text(

                    number,

                    color =
                        SaayaWhite,

                    fontSize = 8.sp,

                    fontWeight =
                        FontWeight.Bold
                )
            }
        }


        Spacer(
            Modifier.width(8.dp)
        )


        Text(

            title,

            color =
                SaayaBlack,

            fontSize = 14.sp,

            fontWeight =
                FontWeight.SemiBold
        )
    }
}


/* ================================================================
   TEXT FIELD COLORS
   ================================================================ */

@Composable
private fun journeyTextFieldColors() =

    OutlinedTextFieldDefaults.colors(

        focusedContainerColor =
            SaayaSurface,

        unfocusedContainerColor =
            SaayaSurface,

        focusedBorderColor =
            SaayaBlack,

        unfocusedBorderColor =
            SaayaBorder,

        focusedLabelColor =
            SaayaBlack,

        unfocusedLabelColor =
            SaayaTextSecondary
    )


/* ================================================================
   CURRENT LOCATION
   ================================================================ */

@SuppressLint("MissingPermission")
private fun getCurrentLocation(

    context: Context,

    onLocation:
        (Location) -> Unit

) {

    val client =
        LocationServices
            .getFusedLocationProviderClient(
                context
            )


    client.lastLocation
        .addOnSuccessListener {

            if (it != null) {

                onLocation(it)

            } else {

                val request =
                    LocationRequest
                        .Builder(

                            Priority
                                .PRIORITY_HIGH_ACCURACY,

                            1000L

                        )
                        .setMaxUpdates(1)
                        .build()


                val callback =
                    object :
                        LocationCallback() {

                        override fun
                                onLocationResult(
                            result:
                            LocationResult
                        ) {

                            result
                                .lastLocation
                                ?.let(
                                    onLocation
                                )

                            client
                                .removeLocationUpdates(
                                    this
                                )
                        }
                    }


                client
                    .requestLocationUpdates(
                        request,
                        callback,
                        context.mainLooper
                    )
            }
        }
}