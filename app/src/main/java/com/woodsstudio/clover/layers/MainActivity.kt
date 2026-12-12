package com.woodsstudio.clover.layers

import android.app.role.RoleManager
import android.app.UiModeManager
import android.content.ComponentName
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class LayerApp(val label: String, val component: ComponentName)
class LayerEngine(private val activity: ComponentActivity) {
 val television = activity.getSystemService(UiModeManager::class.java).currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
 fun apps(): List<LayerApp> = listOf(Intent.CATEGORY_LAUNCHER, Intent.CATEGORY_LEANBACK_LAUNCHER).flatMap { category ->
 activity.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(category), 0).map {
 LayerApp(it.loadLabel(activity.packageManager).toString(), ComponentName(it.activityInfo.packageName,it.activityInfo.name))
 }
 }.distinctBy { it.component }.filter { it.component.packageName != activity.packageName }.sortedBy { it.label.lowercase() }
 fun launch(app: LayerApp) { activity.startActivity(Intent(Intent.ACTION_MAIN).setComponent(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
 fun requestHome() { val role = activity.getSystemService(RoleManager::class.java); if(role.isRoleAvailable(RoleManager.ROLE_HOME) && !role.isRoleHeld(RoleManager.ROLE_HOME)) activity.startActivityForResult(role.createRequestRoleIntent(RoleManager.ROLE_HOME), 10) }
}
class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) {
 super.onCreate(savedInstanceState)
 val engine = LayerEngine(this)
 setContent {
 MaterialTheme(colorScheme = darkColorScheme()) {
 var query by remember { mutableStateOf("") }
 var message by remember { mutableStateOf("") }
 val apps = remember { engine.apps() }
 Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF684D68),Color(0xFF283D78),Color(0xFF151B30)))).padding(24.dp)) {
 Text("WOODS STUDIO  /  MATERIALS 2", fontSize=12.sp,color=Color.White)
 Text(if(engine.television) "Layers TV" else "Layers Home",fontSize=34.sp,color=Color.White)
 Text("0.1.0 • Developer preview",color=Color.White)
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
 Button(onClick={runCatching { engine.requestHome() }.onFailure { message="Default home selection unavailable." }}) { Text("Set as Home") }
 OutlinedButton(onClick={message="Companion foundation: keep your current launcher."}) { Text("Companion") }
 }
 if(message.isNotEmpty()) Text(message,color=Color.White)
 OutlinedTextField(value=query,onValueChange={query=it},label={Text("Search apps")},modifier=Modifier.fillMaxWidth())
 Spacer(Modifier.height(16.dp))
 LazyVerticalGrid(columns=GridCells.Adaptive(if(engine.television) 180.dp else 110.dp),modifier=Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
 items(apps.filter { it.label.contains(query,true) }) { app ->
 Button(onClick={runCatching { engine.launch(app) }.onFailure { message="Unable to open "+app.label }},modifier=Modifier.height(76.dp)) { Text(app.label) }
 }
 }
 }
 }
 }
 }
}
