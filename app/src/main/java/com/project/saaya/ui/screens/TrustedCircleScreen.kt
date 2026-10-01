package com.project.saaya.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShareLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.saaya.data.model.TrustedContact
import com.project.saaya.data.remote.TrustedCircleDependencies
import com.project.saaya.ui.state.TrustedCircleViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.project.saaya.ui.theme.SaayaBlack
import com.project.saaya.ui.theme.SaayaBorder
import com.project.saaya.ui.theme.SaayaTextSecondary
import com.project.saaya.ui.theme.SaayaWhite

@Composable
fun TrustedCircleScreen(
    onBack: () -> Unit,
    trustedCircleViewModel: TrustedCircleViewModel = viewModel(
        factory = TrustedCircleDependencies.viewModelFactory
    )
) {

    val uiState by trustedCircleViewModel.uiState.collectAsState()
    val contacts = uiState.contacts
    LaunchedEffect(trustedCircleViewModel) {
        trustedCircleViewModel.loadContacts()
    }

    var showAddDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showRemoveDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var selectedContactName by rememberSaveable {
        mutableStateOf("")
    }

    var selectedContactId by rememberSaveable {
        mutableStateOf("")
    }

    var newName by rememberSaveable {
        mutableStateOf("")
    }

    var newRelation by rememberSaveable {
        mutableStateOf("")
    }

    var newPhone by rememberSaveable {
        mutableStateOf("")
    }

    Scaffold(
        containerColor = SaayaWhite
    ) { contentPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
        ) {

            /*
             * Entire header is moved down.
             * This is intentionally outside the header itself.
             */
            Spacer(
                Modifier.height(28.dp)
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),

                color = SaayaWhite,

                shadowElevation = 2.dp
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 4.dp),

                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    IconButton(
                        onClick = onBack
                    ) {

                        Icon(
                            imageVector =
                                Icons.AutoMirrored.Outlined.ArrowBack,

                            contentDescription =
                                "Back",

                            tint =
                                SaayaBlack
                        )
                    }

                    Column(
                        modifier =
                            Modifier.weight(1f)
                    ) {

                        Text(
                            text =
                                "Trusted Circle",

                            fontSize =
                                19.sp,

                            fontWeight =
                                FontWeight.SemiBold,

                            color =
                                SaayaBlack
                        )

                        Text(
                            text =
                                "${contacts.size} trusted contacts",

                            fontSize =
                                9.sp,

                            color =
                                SaayaTextSecondary
                        )
                    }

                    Surface(
                        modifier =
                            Modifier.size(38.dp),

                        shape =
                            CircleShape,

                        color =
                            Color(0xFFF1EDF7)
                    ) {

                        Box(
                            contentAlignment =
                                Alignment.Center
                        ) {

                            Icon(
                                imageVector =
                                    Icons.Outlined.Person,

                                contentDescription =
                                    null,

                                tint =
                                    Color(0xFF75617F),

                                modifier =
                                    Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            /*
             * Main content also starts after the moved header.
             */
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize(),

                contentPadding =
                    PaddingValues(
                        horizontal = 18.dp,
                        vertical = 20.dp
                    ),

                verticalArrangement =
                    Arrangement.spacedBy(14.dp)
            ) {
                if (uiState.isLoading) {
                    item {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                }
                uiState.error?.let { message ->
                    item {
                        Text(message, color = SaayaTextSecondary, fontSize = 12.sp)
                        TextButton(
                            enabled = !uiState.isLoading,
                            onClick = { trustedCircleViewModel.refresh() }
                        ) { Text("Refresh") }
                    }
                }

                item {

                    Surface(
                        modifier =
                            Modifier.fillMaxWidth(),

                        shape =
                            RoundedCornerShape(18.dp),

                        color =
                            Color(0xFF30302F)
                    ) {

                        Column(
                            modifier =
                                Modifier.padding(18.dp)
                        ) {

                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically
                            ) {

                                Surface(
                                    modifier =
                                        Modifier.size(42.dp),

                                    shape =
                                        CircleShape,

                                    color =
                                        Color(0xFF4C4B4A)
                                ) {

                                    Box(
                                        contentAlignment =
                                            Alignment.Center
                                    ) {

                                        Icon(
                                            imageVector =
                                                Icons.Outlined.ShareLocation,

                                            contentDescription =
                                                null,

                                            tint =
                                                Color(0xFFE8DED0),

                                            modifier =
                                                Modifier.size(21.dp)
                                        )
                                    }
                                }

                                Spacer(
                                    Modifier.width(12.dp)
                                )

                                Column {

                                    Text(
                                        text =
                                            "You're connected",

                                        color =
                                            SaayaWhite,

                                        fontSize =
                                            16.sp,

                                        fontWeight =
                                            FontWeight.SemiBold
                                    )

                                    Spacer(
                                        Modifier.height(3.dp)
                                    )

                                    Text(
                                        text =
                                            "Your trusted circle can receive your location during protected journeys.",

                                        color =
                                            SaayaWhite.copy(
                                                alpha = 0.65f
                                            ),

                                        fontSize =
                                            10.sp
                                    )
                                }
                            }

                            Spacer(
                                Modifier.height(15.dp)
                            )

                            Surface(
                                modifier =
                                    Modifier.fillMaxWidth(),

                                shape =
                                    RoundedCornerShape(11.dp),

                                color =
                                    Color(0xFF3B3A39)
                            ) {

                                Row(
                                    modifier =
                                        Modifier.padding(11.dp),

                                    verticalAlignment =
                                        Alignment.CenterVertically
                                ) {

                                    Icon(
                                        imageVector =
                                            Icons.Outlined.LocationOn,

                                        contentDescription =
                                            null,

                                        tint =
                                            Color(0xFFD9CEC0),

                                        modifier =
                                            Modifier.size(16.dp)
                                    )

                                    Spacer(
                                        Modifier.width(7.dp)
                                    )

                                    Text(
                                        text =
                                            "Location sharing is only active during a journey.",

                                        color =
                                            SaayaWhite.copy(
                                                alpha = 0.7f
                                            ),

                                        fontSize =
                                            9.sp
                                    )
                                }
                            }
                        }
                    }
                }

                item {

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
                                text =
                                    "YOUR CIRCLE",

                                fontSize =
                                    11.sp,

                                fontWeight =
                                    FontWeight.Bold,

                                color =
                                    SaayaBlack
                            )

                            Spacer(
                                Modifier.height(3.dp)
                            )

                            Text(
                                text =
                                    "People you trust in an emergency",

                                fontSize =
                                    9.sp,

                                color =
                                    SaayaTextSecondary
                            )
                        }

                        Surface(
                            onClick = {
                                if (!uiState.isLoading) showAddDialog = true
                            },

                            shape =
                                RoundedCornerShape(10.dp),

                            color =
                                Color(0xFFF2EEF6)
                        ) {

                            Row(
                                modifier =
                                    Modifier.padding(
                                        horizontal = 10.dp,
                                        vertical = 7.dp
                                    ),

                                verticalAlignment =
                                    Alignment.CenterVertically
                            ) {

                                Icon(
                                    imageVector =
                                        Icons.Outlined.Add,

                                    contentDescription =
                                        null,

                                    tint =
                                        Color(0xFF75617F),

                                    modifier =
                                        Modifier.size(15.dp)
                                )

                                Spacer(
                                    Modifier.width(4.dp)
                                )

                                Text(
                                    text =
                                        "Add",

                                    fontSize =
                                        9.sp,

                                    fontWeight =
                                        FontWeight.SemiBold,

                                    color =
                                        SaayaBlack
                                )
                            }
                        }
                    }
                }

                items(
                    contacts,
                    key = {
                        it.id
                    }
                ) { contact ->

                    TrustedContactCard(
                        contact = contact,

                        onRemove = {

                            if (!uiState.isLoading) {
                                selectedContactName = contact.name
                                selectedContactId = contact.id
                                showRemoveDialog = true
                            }
                        }
                    )
                }

                item {

                    Spacer(
                        Modifier.height(4.dp)
                    )

                    Surface(
                        modifier =
                            Modifier.fillMaxWidth(),

                        shape =
                            RoundedCornerShape(15.dp),

                        color =
                            Color(0xFFF6F3F0),

                        border =
                            BorderStroke(
                                1.dp,
                                Color(0xFFE7E1DB)
                            )
                    ) {

                        Column(
                            modifier =
                                Modifier.padding(15.dp)
                        ) {

                            Text(
                                text =
                                    "HOW IT WORKS",

                                fontSize =
                                    9.sp,

                                fontWeight =
                                    FontWeight.Bold,

                                color =
                                    SaayaBlack
                            )

                            Spacer(
                                Modifier.height(8.dp)
                            )

                            TrustedInfoRow(
                                number = "01",

                                text =
                                    "Your circle is notified when you start a protected journey."
                            )

                            Spacer(
                                Modifier.height(7.dp)
                            )

                            TrustedInfoRow(
                                number = "02",

                                text =
                                    "They can view your journey status and shared location."
                            )

                            Spacer(
                                Modifier.height(7.dp)
                            )

                            TrustedInfoRow(
                                number = "03",

                                text =
                                    "If an SOS is triggered, your trusted contacts are alerted."
                            )
                        }
                    }
                }

                item {

                    Spacer(
                        Modifier.height(4.dp)
                    )

                    Text(
                        text =
                            "You can change or remove trusted contacts at any time.",

                        modifier =
                            Modifier.fillMaxWidth(),

                        textAlign =
                            TextAlign.Center,

                        fontSize =
                            8.sp,

                        color =
                            SaayaTextSecondary
                    )
                }
            }
        }
    }

    if (showAddDialog) {

        AlertDialog(

            onDismissRequest = {
                if (!uiState.isLoading) showAddDialog = false
            },

            title = {
                Text(
                    "Add trusted contact"
                )
            },

            text = {

                Column {

                    OutlinedTextField(
                        value = newName,

                        onValueChange = {
                            newName = it
                        },

                        modifier =
                            Modifier.fillMaxWidth(),

                        label = {
                            Text("Name")
                        },

                        singleLine = true,

                        shape =
                            RoundedCornerShape(11.dp)
                    )

                    Spacer(
                        Modifier.height(9.dp)
                    )

                    OutlinedTextField(
                        value = newRelation,

                        onValueChange = {
                            newRelation = it
                        },

                        modifier =
                            Modifier.fillMaxWidth(),

                        label = {
                            Text("Relation")
                        },

                        singleLine = true,

                        shape =
                            RoundedCornerShape(11.dp)
                    )

                    Spacer(
                        Modifier.height(9.dp)
                    )

                    OutlinedTextField(
                        value = newPhone,

                        onValueChange = {
                            newPhone = it
                        },

                        modifier =
                            Modifier.fillMaxWidth(),

                        label = {
                            Text("Phone number")
                        },

                        singleLine = true,

                        shape =
                            RoundedCornerShape(11.dp)
                    )
                    uiState.error?.let { Text(it, color = SaayaTextSecondary, fontSize = 12.sp) }
                }
            },

            confirmButton = {

                TextButton(
                    enabled = !uiState.isLoading,
                    onClick = {

                        if (
                            newName.isNotBlank() &&
                            newPhone.isNotBlank()
                        ) {

                            trustedCircleViewModel.addContact(
                                TrustedContact(

                                    name =
                                        newName.trim(),

                                    relation =
                                        if (
                                            newRelation.isBlank()
                                        ) {
                                            "Trusted contact"
                                        } else {
                                            newRelation.trim()
                                        },

                                    phone =
                                        newPhone.trim(),

                                    initials =
                                        newName
                                            .trim()
                                            .split(" ")
                                            .take(2)
                                            .mapNotNull {
                                                it.firstOrNull()
                                            }
                                            .joinToString("")
                                            .uppercase()
                                )
                            ) {
                                newName = ""
                                newRelation = ""
                                newPhone = ""
                                showAddDialog = false
                            }
                        }
                    }
                ) {

                    Text(
                        "Add",

                        color =
                            SaayaBlack,

                        fontWeight =
                            FontWeight.Bold
                    )
                }
            },

            dismissButton = {

                TextButton(
                    enabled = !uiState.isLoading,
                    onClick = {
                        showAddDialog = false
                    }
                ) {

                    Text("Cancel")
                }
            }
        )
    }

    if (showRemoveDialog) {

        AlertDialog(

            onDismissRequest = {
                if (!uiState.isLoading) showRemoveDialog = false
            },

            title = {
                Text(
                    "Remove contact?"
                )
            },

            text = {
                Column {
                    Text("Remove $selectedContactName from your Trusted Circle?")
                    uiState.error?.let { Text(it, color = SaayaTextSecondary, fontSize = 12.sp) }
                }
            },

            confirmButton = {

                TextButton(
                    enabled = !uiState.isLoading,
                    onClick = {

                        trustedCircleViewModel.deleteContact(selectedContactId) {
                            showRemoveDialog = false
                            selectedContactId = ""
                        }
                    }
                ) {

                    Text(
                        "Remove",

                        color =
                            Color(0xFF9B4D4D),

                        fontWeight =
                            FontWeight.Bold
                    )
                }
            },

            dismissButton = {

                TextButton(
                    enabled = !uiState.isLoading,
                    onClick = {
                        showRemoveDialog = false
                    }
                ) {

                    Text("Cancel")
                }
            }
        )
    }
}


@Composable
private fun TrustedContactCard(
    contact: TrustedContact,
    onRemove: () -> Unit
) {

    Surface(
        modifier =
            Modifier.fillMaxWidth(),

        shape =
            RoundedCornerShape(16.dp),

        color =
            SaayaWhite,

        border =
            BorderStroke(
                1.dp,
                SaayaBorder
            ),

        shadowElevation =
            1.dp
    ) {

        Row(
            modifier =
                Modifier.padding(14.dp),

            verticalAlignment =
                Alignment.CenterVertically
        ) {

            Surface(
                modifier =
                    Modifier.size(45.dp),

                shape =
                    CircleShape,

                color =
                    Color(0xFFF1EDF7)
            ) {

                Box(
                    contentAlignment =
                        Alignment.Center
                ) {

                    Text(
                        text =
                            contact.initials,

                        fontSize =
                            12.sp,

                        fontWeight =
                            FontWeight.Bold,

                        color =
                            Color(0xFF75617F)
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
                        contact.name,

                    fontSize =
                        12.sp,

                    fontWeight =
                        FontWeight.SemiBold,

                    color =
                        SaayaBlack
                )

                Spacer(
                    Modifier.height(2.dp)
                )

                Text(
                    text =
                        "${contact.relation} • ${contact.phone}",

                    fontSize =
                        9.sp,

                    color =
                        SaayaTextSecondary
                )
            }

            IconButton(
                onClick = {
                    // Hardcoded call action
                }
            ) {

                Icon(
                    imageVector =
                        Icons.Outlined.Call,

                    contentDescription =
                        "Call ${contact.name}",

                    tint =
                        Color(0xFF667F72),

                    modifier =
                        Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onRemove
            ) {

                Icon(
                    imageVector =
                        Icons.Outlined.DeleteOutline,

                    contentDescription =
                        "Remove ${contact.name}",

                    tint =
                        SaayaTextSecondary,

                    modifier =
                        Modifier.size(18.dp)
                )
            }
        }
    }
}


@Composable
private fun TrustedInfoRow(
    number: String,
    text: String
) {

    Row(
        verticalAlignment =
            Alignment.Top
    ) {

        Surface(
            modifier =
                Modifier.size(24.dp),

            shape =
                CircleShape,

            color =
                Color(0xFF5E7065)
        ) {

            Box(
                contentAlignment =
                    Alignment.Center
            ) {

                Text(
                    text =
                        number,

                    color =
                        SaayaWhite,

                    fontSize =
                        7.sp,

                    fontWeight =
                        FontWeight.Bold
                )
            }
        }

        Spacer(
            Modifier.width(9.dp)
        )

        Text(
            text =
                text,

            modifier =
                Modifier.weight(1f),

            fontSize =
                9.sp,

            color =
                SaayaTextSecondary,

            lineHeight =
                14.sp
        )
    }
}
