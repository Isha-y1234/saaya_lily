package com.project.saaya.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.project.saaya.data.repository.SupportResources

@Composable
fun SupportResourcesScreen(onBack:()->Unit) {
    val context=LocalContext.current
    var status by remember {mutableStateOf("")}
    fun open(action:String,uri:String) {
        try{context.startActivity(Intent(action,Uri.parse(uri)))}
        catch(_:Exception){status="No compatible app is available. Use the displayed number or official URL manually."}
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        TextButton(onClick=onBack){Text("Back")}
        Text("Legal & Emergency Resources",style=MaterialTheme.typography.headlineSmall)
        Text("Immediate danger: 112. The button opens your dialler; you decide whether to call.")
        Text("Essential details are available offline. Calls require telephone service; websites require internet. AI analysis is not required.")
        Text(SupportResources.disclaimer)
        if(status.isNotEmpty())Text(status)
        SupportResources.items.forEach{resource->
            HorizontalDivider()
            Text(resource.name,style=MaterialTheme.typography.titleMedium)
            Text(resource.category)
            Text(resource.description)
            resource.dialUri()?.let{dial->TextButton(onClick={open(Intent.ACTION_DIAL,dial)}){Text("Open dialler: ${resource.phone}")}}
            TextButton(onClick={open(Intent.ACTION_VIEW,resource.url)}){Text("Open official website")}
            Text(resource.url)
            Text("Official source: ${resource.source}\nLast verified: ${resource.verified}")
        }
    }
}
