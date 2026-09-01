package com.project.saaya.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.project.saaya.data.model.UserProfile
import com.project.saaya.ui.components.HomeTab
import com.project.saaya.ui.components.SaayaBottomNavigationBar
import com.project.saaya.ui.components.SaayaTopBar
import com.project.saaya.ui.components.SmallSosButton
import com.project.saaya.ui.sos.rememberSosCallAction
import com.project.saaya.ui.theme.*
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

private data class ActivityRecord(
    val date: String,
    val time: String,
    val title: String,
    val description: String,
    val location: String,
    val evidence: String,
    val type: String
)

@Composable
fun ActivityScreen(
    userProfile: UserProfile,
    onHomeClick: () -> Unit,
    onJourneyClick: () -> Unit,
    onNetworkClick: () -> Unit,
    onProfileClick: () -> Unit,
    onTrustedCircleClick: () -> Unit,
    onChatClick: () -> Unit
) {

    val context = LocalContext.current

    var selectedEvidence by rememberSaveable {
        mutableStateOf("")
    }

    var showDetails by rememberSaveable {
        mutableStateOf(false)
    }

    var showNoteDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showAudioRecorder by rememberSaveable {
        mutableStateOf(false)
    }

    var selectedRecord by remember {
        mutableStateOf<ActivityRecord?>(null)
    }

    var noteText by rememberSaveable {
        mutableStateOf("")
    }

    var detailsText by rememberSaveable {
        mutableStateOf("")
    }

    var currentLocation by remember {
        mutableStateOf<Location?>(null)
    }

    var sosError by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    val callSosContact = rememberSosCallAction(
        phoneNumber = userProfile.sosContactNumber,
        onError = {
            sosError = it
        }
    )

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            getCurrentLocation(context) {
                currentLocation = it
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedEvidence = "Photo"
            showDetails = true
        }
    }

    val videoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedEvidence = "Video"
            showDetails = true
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraLauncher.launch(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
        }
    }

    val videoPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            videoLauncher.launch(Intent(MediaStore.ACTION_VIDEO_CAPTURE))
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showAudioRecorder = true
        }
    }

    val records = remember {
        listOf(
            ActivityRecord(
                date = "01 SEP 2026",
                time = "4:32 PM",
                title = "Suspicious vehicle noticed",
                description = "A dark vehicle remained near the campus entrance for several minutes and appeared to pass through the same area more than once.",
                location = "Faculty of Technology, DU",
                evidence = "2 photos • 1 note",
                type = "Photo"
            ),
            ActivityRecord(
                date = "31 AUG 2026",
                time = "7:18 PM",
                title = "Unusual activity",
                description = "Movement was noticed near the quieter campus road after regular activity had reduced.",
                location = "Campus road",
                evidence = "1 audio recording",
                type = "Audio"
            ),
            ActivityRecord(
                date = "28 AUG 2026",
                time = "9:06 PM",
                title = "Unknown vehicle",
                description = "The same vehicle appeared to pass the area repeatedly within a short period.",
                location = "North campus entrance",
                evidence = "1 video",
                type = "Video"
            )
        )
    }

    Scaffold(
        containerColor = SaayaWhite,
        bottomBar = {
            SaayaBottomNavigationBar(
                selectedTab = HomeTab.Activity,
                onTabSelected = { tab ->
                    when (tab) {
                        HomeTab.Home -> onHomeClick()
                        HomeTab.Journey -> onJourneyClick()
                        HomeTab.Network -> onNetworkClick()
                        HomeTab.Activity -> Unit
                        HomeTab.Profile -> onProfileClick()
                    }
                }
            )
        },
        floatingActionButton = {
            SmallSosButton(
                onClick = {
                    if (userProfile.sosContactNumber.isBlank()) {
                        onProfileClick()
                    } else {
                        callSosContact()
                    }
                }
            )
        },
        floatingActionButtonPosition = FabPosition.Start
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            SaayaTopBar(
                onTrustedCircleClick = onTrustedCircleClick,
                onChatClick = onChatClick
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "ACTIVITY",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SaayaBlack
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "Capture what you notice. Keep a record of what happened.",
                        fontSize = 11.sp,
                        color = SaayaTextSecondary
                    )
                }

                item {
                    Text(
                        text = "RECORD",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SaayaBlack
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        EvidenceCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.CameraAlt,
                            title = "Camera",
                            description = "Take a photo",
                            iconColor = Color(0xFF4F7197),
                            iconBackground = Color(0xFFEAF0F6),
                            onClick = {
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                    cameraLauncher.launch(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            }
                        )
                        EvidenceCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Videocam,
                            title = "Video",
                            description = "Record video",
                            iconColor = Color(0xFF77628E),
                            iconBackground = Color(0xFFF0ECF5),
                            onClick = {
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                    videoLauncher.launch(Intent(MediaStore.ACTION_VIDEO_CAPTURE))
                                } else {
                                    videoPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            }
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        EvidenceCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Mic,
                            title = "Audio",
                            description = "Record sound",
                            iconColor = Color(0xFF9A7447),
                            iconBackground = Color(0xFFF6F0E7),
                            onClick = {
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                    showAudioRecorder = true
                                } else {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        )
                        EvidenceCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Description,
                            title = "Note",
                            description = "Write details",
                            iconColor = Color(0xFF4F8078),
                            iconBackground = Color(0xFFEAF2F0),
                            onClick = {
                                showNoteDialog = true
                            }
                        )
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFAFAFA),
                        border = BorderStroke(1.dp, SaayaBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccessTime,
                                contentDescription = null,
                                tint = SaayaTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Details are added after capture",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SaayaBlack
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Time and location can be attached automatically.",
                                    fontSize = 9.sp,
                                    color = SaayaTextSecondary
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "RECENT ACTIVITY",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SaayaBlack
                    )
                }

                items(records) { record ->
                    ActivityRecordCard(
                        record = record,
                        onClick = { selectedRecord = record }
                    )
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(15.dp),
                        color = SaayaWhite,
                        border = BorderStroke(1.dp, SaayaBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.GraphicEq,
                                    contentDescription = null,
                                    tint = SaayaTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "PATTERN INSIGHTS",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SaayaTextSecondary
                                )
                            }
                            Spacer(Modifier.height(7.dp))
                            Text(
                                text = "Saaya can identify recurring patterns across your activity history.",
                                fontSize = 10.sp,
                                color = SaayaBlack
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Potentially concerning patterns will be surfaced for you to review.",
                                fontSize = 9.sp,
                                color = SaayaTextSecondary
                            )
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(15.dp))
                }
            }
        }

        if (showNoteDialog) {
            AlertDialog(
                onDismissRequest = { showNoteDialog = false },
                title = { Text("Write a note") },
                text = {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Describe what you noticed...") },
                        minLines = 5,
                        maxLines = 8,
                        shape = RoundedCornerShape(12.dp)
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            selectedEvidence = "Note"
                            showNoteDialog = false
                            showDetails = true
                        }
                    ) {
                        Text(text = "CONTINUE", color = SaayaBlack, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showNoteDialog = false }) { Text("CANCEL") }
                }
            )
        }

        if (showDetails) {
            AlertDialog(
                onDismissRequest = { showDetails = false },
                title = { Text(text = "Add details") },
                text = {
                    Column {
                        Text(
                            text = "$selectedEvidence • ${if (currentLocation != null) "Current Location" else "Faculty of Technology"}",
                            fontSize = 10.sp,
                            color = SaayaTextSecondary
                        )
                        Spacer(Modifier.height(12.dp))
                        DetailRow(
                            icon = Icons.Outlined.AccessTime,
                            title = "Time",
                            value = "01 September 2026 • 4:32 PM"
                        )
                        Spacer(Modifier.height(10.dp))
                        DetailRow(
                            icon = Icons.Outlined.Place,
                            title = "Location",
                            value = "Faculty of Technology, DU"
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = detailsText.ifBlank { noteText },
                            onValueChange = { detailsText = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Add anything else you remember...") },
                            minLines = 4,
                            maxLines = 6,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showDetails = false
                            detailsText = ""
                            noteText = ""
                        }
                    ) {
                        Text(text = "SAVE RECORD")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDetails = false }) { Text("CANCEL") }
                }
            )
        }

        if (showAudioRecorder) {
            AudioRecorderDialog(
                onFinished = {
                    selectedEvidence = "Audio"
                    showAudioRecorder = false
                    showDetails = true
                },
                onCancel = { showAudioRecorder = false }
            )
        }

        selectedRecord?.let { record ->
            IncidentDetailDialog(record = record, onDismiss = { selectedRecord = null })
        }

        sosError?.let { error ->
            AlertDialog(
                onDismissRequest = { sosError = null },
                title = { Text("SOS Error") },
                text = { Text(error) },
                confirmButton = {
                    TextButton(onClick = { sosError = null }) { Text("OK") }
                }
            )
        }
    }
}

@Composable
private fun EvidenceCard(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    description: String,
    iconColor: Color,
    iconBackground: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(145.dp),
        shape = RoundedCornerShape(20.dp),
        color = SaayaWhite,
        border = BorderStroke(1.dp, SaayaBorder),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(15.dp),
                color = iconBackground
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconColor,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaayaBlack
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = description,
                    fontSize = 9.sp,
                    color = SaayaTextSecondary
                )
            }
        }
    }
}

@Composable
private fun ActivityRecordCard(
    record: ActivityRecord,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(17.dp),
        color = SaayaWhite,
        border = BorderStroke(1.dp, SaayaBorder),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth().height(105.dp),
                shape = RoundedCornerShape(13.dp),
                color = Color(0xFFF1F1F1)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when (record.type) {
                            "Video" -> Icons.Outlined.Videocam
                            "Audio" -> Icons.Outlined.Mic
                            else -> Icons.Outlined.CameraAlt
                        },
                        contentDescription = null,
                        tint = Color(0xFF777777),
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = when (record.type) {
                            "Video" -> "VIDEO EVIDENCE"
                            "Audio" -> "AUDIO RECORDING"
                            else -> "PHOTO EVIDENCE"
                        },
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF777777),
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = record.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SaayaBlack)
                    Spacer(Modifier.height(5.dp))
                    Text(text = record.description, fontSize = 9.sp, color = SaayaTextSecondary, lineHeight = 14.sp)
                }
            }
            Spacer(Modifier.height(11.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Place, null, tint = SaayaTextSecondary, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(text = record.location, fontSize = 8.sp, color = SaayaTextSecondary, modifier = Modifier.weight(1f))
                Text(text = record.evidence, fontSize = 8.sp, color = SaayaTextSecondary)
            }
            Spacer(Modifier.height(6.dp))
            Text(text = "${record.date}  •  ${record.time}", fontSize = 8.sp, fontWeight = FontWeight.SemiBold, color = SaayaBlack)
        }
    }
}

@Composable
private fun IncidentDetailDialog(
    record: ActivityRecord,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "INCIDENT", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            LazyColumn {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(155.dp),
                        shape = RoundedCornerShape(15.dp),
                        color = Color(0xFFF0F0F0)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (record.type) {
                                    "Video" -> Icons.Outlined.Videocam
                                    "Audio" -> Icons.Outlined.Mic
                                    else -> Icons.Outlined.CameraAlt
                                },
                                contentDescription = null,
                                tint = Color(0xFF777777),
                                modifier = Modifier.size(42.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(text = record.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SaayaBlack)
                    Spacer(Modifier.height(10.dp))
                }
                item {
                    DetailRow(Icons.Outlined.AccessTime, "DATE & TIME", "${record.date} • ${record.time}")
                    Spacer(Modifier.height(10.dp))
                    DetailRow(Icons.Outlined.Place, "LOCATION", record.location)
                    Spacer(Modifier.height(14.dp))
                }
                item {
                    Text(text = "WHAT WAS OBSERVED", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = SaayaTextSecondary)
                    Spacer(Modifier.height(5.dp))
                    Text(text = record.description, fontSize = 10.sp, color = SaayaBlack, lineHeight = 15.sp)
                    Spacer(Modifier.height(14.dp))
                }
                item {
                    Text(text = "EVIDENCE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = SaayaTextSecondary)
                    Spacer(Modifier.height(8.dp))
                    EvidenceDetailRow(
                        icon = when (record.type) {
                            "Video" -> Icons.Outlined.Videocam
                            "Audio" -> Icons.Outlined.Mic
                            else -> Icons.Outlined.CameraAlt
                        },
                        text = record.evidence
                    )
                    Spacer(Modifier.height(14.dp))
                }
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF8F8F8)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.GraphicEq, null, tint = SaayaTextSecondary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(text = "PATTERN ANALYSIS", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = SaayaTextSecondary)
                                Spacer(Modifier.height(3.dp))
                                Text(text = "Available for future analysis", fontSize = 9.sp, color = SaayaBlack)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("CLOSE") }
        }
    )
}

@Composable
private fun AudioRecorderDialog(
    onFinished: () -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var isRecording by remember { mutableStateOf(false) }
    var elapsedTime by remember { mutableLongStateOf(0L) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var outputFile by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            val start = SystemClock.elapsedRealtime()
            while (isRecording) {
                elapsedTime = SystemClock.elapsedRealtime() - start
                delay(1000)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try { recorder?.stop() } catch (_: Exception) { }
            recorder?.release()
            recorder = null
        }
    }

    AlertDialog(
        onDismissRequest = {
            try { recorder?.stop() } catch (_: Exception) { }
            recorder?.release()
            recorder = null
            onCancel()
        },
        title = { Text(text = if (isRecording) "Recording audio" else "Record audio") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    modifier = Modifier.size(90.dp),
                    shape = CircleShape,
                    color = if (isRecording) Color(0xFFF8EDED) else Color(0xFFF5F5F5)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = null,
                            tint = if (isRecording) SaayaEmergencyRed else Color(0xFF777777),
                            modifier = Modifier.size(35.dp)
                        )
                    }
                }
                Spacer(Modifier.height(15.dp))
                Text(text = formatRecordingTime(elapsedTime), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = SaayaBlack)
                Spacer(Modifier.height(8.dp))
                Text(text = if (isRecording) "Recording... tap stop when finished." else "Record a voice note or relevant sound.", fontSize = 10.sp, color = SaayaTextSecondary)
            }
        },
        confirmButton = {
            if (!isRecording) {
                Button(
                    onClick = {
                        val file = File(context.cacheDir, "saaya_audio_${System.currentTimeMillis()}.m4a")
                        val newRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            MediaRecorder(context)
                        } else {
                            @Suppress("DEPRECATION")
                            MediaRecorder()
                        }
                        try {
                            newRecorder.apply {
                                setAudioSource(MediaRecorder.AudioSource.MIC)
                                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                                setOutputFile(file.absolutePath)
                                prepare()
                                start()
                            }
                            outputFile = file
                            recorder = newRecorder
                            isRecording = true
                        } catch (_: Exception) {
                            newRecorder.release()
                        }
                    }
                ) {
                    Icon(Icons.Outlined.Mic, null)
                    Spacer(Modifier.width(6.dp))
                    Text("START RECORDING")
                }
            } else {
                Button(
                    onClick = {
                        try { recorder?.stop() } catch (_: Exception) { }
                        recorder?.release()
                        recorder = null
                        isRecording = false
                        onFinished()
                    }
                ) {
                    Text(text = "STOP & CONTINUE")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    try { recorder?.stop() } catch (_: Exception) { }
                    recorder?.release()
                    recorder = null
                    onCancel()
                }
            ) {
                Text("CANCEL")
            }
        }
    )
}

@Composable
private fun DetailRow(icon: ImageVector, title: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = SaayaTextSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(9.dp))
        Column {
            Text(text = title, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = SaayaTextSecondary)
            Spacer(Modifier.height(2.dp))
            Text(text = value, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = SaayaBlack)
        }
    }
}

@Composable
private fun EvidenceDetailRow(icon: ImageVector, text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(11.dp),
        color = Color(0xFFF7F7F7)
    ) {
        Row(modifier = Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = SaayaBlack, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
            Text(text = text, fontSize = 9.sp, color = SaayaBlack)
            Spacer(Modifier.weight(1f))
            Icon(imageVector = Icons.Outlined.PlayArrow, contentDescription = null, tint = SaayaTextSecondary, modifier = Modifier.size(17.dp))
        }
    }
}

private fun formatRecordingTime(milliseconds: Long): String {
    val seconds = milliseconds / 1000
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d", minutes, remainingSeconds)
}

@SuppressLint("MissingPermission")
private fun getCurrentLocation(context: Context, onLocation: (Location) -> Unit) {
    val client = LocationServices.getFusedLocationProviderClient(context)
    client.lastLocation.addOnSuccessListener {
        if (it != null) {
            onLocation(it)
        }
    }
}
