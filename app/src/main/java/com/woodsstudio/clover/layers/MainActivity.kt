package com.woodsstudio.clover.layers

import android.app.role.RoleManager
import android.app.UiModeManager
import android.content.ComponentName
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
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
 private var revision by mutableStateOf(0)
 override fun onResume(){ super.onResume(); revision++ }
 override fun onCreate(savedInstanceState: Bundle?) {
 super.onCreate(savedInstanceState)
 val engine=LayerEngine(this)
 val storage=LayerStorage(this)
 setContent { MaterialTheme(colorScheme=darkColorScheme()) {
 val apps=remember(revision){engine.apps()}
 var screen by remember { mutableStateOf("Home") }
 var query by remember { mutableStateOf("") }
 var message by remember { mutableStateOf("") }
 var pinned by remember { mutableStateOf(storage.list("pinned")) }
 var hidden by remember { mutableStateOf(storage.list("hidden")) }
 var columns by remember { mutableIntStateOf(storage.number("columns",4).coerceIn(3,6)) }
 var selected by remember { mutableStateOf<LayerApp?>(null) }
 var clock by remember { mutableStateOf(Date()) }
 LaunchedEffect(Unit){ while(true){clock=Date();delay(1000)} }
 fun open(app:LayerApp){runCatching{engine.launch(app)}.onFailure{message="Unable to open "+app.label}}
 fun key(app:LayerApp)=app.component.flattenToString()
 val visible=apps.filter{key(it) !in hidden}
 val home=pinned.mapNotNull{k->visible.find{key(it)==k}}
 Column(Modifier.fillMaxSize().background(LayerRender.background).systemBarsPadding().padding(16.dp)) {
 Text(if(engine.television)"Layers TV" else "Layers Home",color=Color.White,fontSize=20.sp)
 if(screen=="Home"){
 Text(SimpleDateFormat("HH:mm",Locale.getDefault()).format(clock),fontSize=54.sp,color=Color.White)
 Text(SimpleDateFormat("EEEE, d MMMM",Locale.getDefault()).format(clock),color=Color.White)
 GlassPanel(Modifier.fillMaxWidth()){Text("Personal Space");Text("Long-press an app in the drawer to pin it.")}
 }
 if(screen=="Drawer") OutlinedTextField(query,{query=it},label={Text("Search applications")},modifier=Modifier.fillMaxWidth())
 if(screen=="Settings"){
 GlassPanel(Modifier.fillMaxWidth()){
 Text("Home grid: "+columns+" columns")
 Row { Button(onClick={columns=(columns-1).coerceAtLeast(3);storage.number("columns",columns,true)}){Text("-")}; Button(onClick={columns=(columns+1).coerceAtMost(6);storage.number("columns",columns,true)}){Text("+")} }
 Button(onClick={runCatching{engine.requestHome()}.onFailure{message="Home selection unavailable"}}){Text("Set as default Home")}
 Button(onClick={hidden=emptyList();storage.save("hidden",hidden)}){Text("Restore hidden apps")}
 Button(onClick={runCatching{startActivity(Intent(Intent.ACTION_SET_WALLPAPER))}.onFailure{message="Wallpaper picker unavailable"}}){Text("Choose wallpaper")}
 Text("0.2.0 • Source development")
 }
 Spacer(Modifier.weight(1f))
 } else {
 val shown=if(screen=="Home")home else visible.filter{it.label.contains(query,true)}
 LazyVerticalGrid(columns=if(engine.television)GridCells.Adaptive(160.dp) else GridCells.Fixed(columns),modifier=Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
 items(shown,key={key(it)}){app-> AppTile(app,{open(app)},{selected=app})}
 }
 }
 if(message.isNotEmpty()) Text(message)
 GlassPanel(Modifier.fillMaxWidth()){
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
 listOf("Home","Drawer","Settings").forEach{tab-> TextButton(onClick={screen=tab;query=""}){Text(tab,color=if(screen==tab)Color.White else Color(0xFFB9C8F4))}}
 }
 }
 }
 selected?.let{app-> AlertDialog(onDismissRequest={selected=null},title={Text(app.label)},text={Column{
 TextButton(onClick={val k=key(app);pinned=if(k in pinned)pinned-k else pinned+k;storage.save("pinned",pinned);selected=null}){Text(if(key(app) in pinned)"Remove from Home" else "Pin to Home")}
 TextButton(onClick={val k=key(app);val i=pinned.indexOf(k);if(i>0){pinned=pinned.toMutableList().apply{removeAt(i);add(i-1,k)};storage.save("pinned",pinned)};selected=null}){Text("Move earlier")}
 TextButton(onClick={hidden=hidden+key(app);storage.save("hidden",hidden);selected=null}){Text("Hide icon")}
 }},confirmButton={TextButton(onClick={selected=null}){Text("Done")}})}
 } }
 }
}
@OptIn(ExperimentalFoundationApi::class)
@Composable fun AppTile(app:LayerApp,open:()->Unit,edit:()->Unit){
 val context=LocalContext.current
 val haptic=LocalHapticFeedback.current
 val bitmap=remember(app.component){runCatching{
 val drawable=context.packageManager.getActivityIcon(app.component)
 Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888).also{drawable.setBounds(0,0,96,96);drawable.draw(Canvas(it))}.asImageBitmap()
 }.getOrNull()}
 Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).combinedClickable(onClick=open,onLongClick={haptic.performHapticFeedback(HapticFeedbackType.LongPress);edit()}).padding(6.dp),horizontalAlignment=Alignment.CenterHorizontally){
 if(bitmap!=null)Image(bitmap,contentDescription=null,modifier=Modifier.size(48.dp)) else Text("◇",fontSize=32.sp)
 Text(app.label,maxLines=1,fontSize=12.sp,color=Color.White)
 }
}
