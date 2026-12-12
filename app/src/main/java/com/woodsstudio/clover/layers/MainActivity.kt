package com.woodsstudio.clover.layers

import android.app.role.RoleManager
import android.app.UiModeManager
import android.content.ComponentName
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.clickable
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.alpha
import org.json.JSONObject
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.SolidColor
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
 private lateinit var widgetHost:AppWidgetHost
 private lateinit var widgetStorage:LayerStorage
 private var widgetIds by mutableStateOf<List<Int>>(emptyList())
 private var pendingWidget = -1
 override fun onStart(){super.onStart();widgetHost.startListening()}
 override fun onStop(){widgetHost.stopListening();super.onStop()}
 private fun saveWidgets(){widgetStorage.save("widgets",widgetIds.map{it.toString()})}
 private fun finishWidget(id:Int){val info=AppWidgetManager.getInstance(this).getAppWidgetInfo(id);if(info==null){widgetHost.deleteAppWidgetId(id);return}; if(info.configure!=null){pendingWidget=id;try{widgetHost.startAppWidgetConfigureActivityForResult(this,id,0,42,null)}catch(e:Exception){widgetHost.deleteAppWidgetId(id);pendingWidget=-1}}else{widgetIds=widgetIds+id;saveWidgets();pendingWidget=-1}}
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode==41||requestCode==42){val id=pendingWidget;pendingWidget=-1;if(id<0)return;if(resultCode!=RESULT_OK){widgetHost.deleteAppWidgetId(id);return};if(requestCode==41)finishWidget(id) else {widgetIds=widgetIds+id;saveWidgets()}}}
 private var revision by mutableStateOf(0)
 override fun onSaveInstanceState(outState:Bundle){outState.putInt("pendingWidget",pendingWidget);super.onSaveInstanceState(outState)}
 override fun onResume(){ super.onResume(); revision++ }
 override fun onCreate(savedInstanceState: Bundle?) {
 super.onCreate(savedInstanceState)
 val engine=LayerEngine(this)
 val storage=LayerStorage(this)
 widgetStorage=storage;widgetHost=AppWidgetHost(this,7331);widgetIds=storage.list("widgets").mapNotNull{it.toIntOrNull()};pendingWidget=savedInstanceState?.getInt("pendingWidget",-1) ?: -1
 setContent {
 var startup by remember {mutableStateOf(savedInstanceState==null && storage.number("efficient",0)==0 && storage.number("welcomed",0)==0)}
 if(startup){LayerStartup{startup=false};return@setContent}
 var welcome by remember {mutableStateOf(storage.number("welcomed",0)==0)}
 var remoteNotice by remember {mutableStateOf("")}
 LaunchedEffect(Unit){while(true){LayerSync.refresh(this@MainActivity);remoteNotice=storage.list("remote:system").firstOrNull()?.let{raw->runCatching{val j=JSONObject(raw);if(j.optBoolean("maintenance",false))"Service maintenance" else j.optString("announcement","")}.getOrDefault("")} ?: "";delay(if(storage.number("efficient",0)==1)3600000L else 900000L)}}
 var flipMode by remember { mutableStateOf(storage.number("flipMode",0)==1) }
 val configuration=LocalConfiguration.current
 val compactFlip=flipMode && !engine.television && configuration.screenWidthDp<600
 var light by remember { mutableStateOf(storage.number("light",0)==1) }
 var wallpaper by remember { mutableStateOf(storage.number("wallpaper",0)==1) }
 MaterialTheme(colorScheme=if(light) lightColorScheme() else darkColorScheme()) {
 val apps=remember(revision){engine.apps()}
 var screen by remember { mutableStateOf(if(intent.hasCategory(Intent.CATEGORY_LAUNCHER)&&storage.number("companion",0)==1)"Companion" else "Home") }
 var query by remember { mutableStateOf("") }
 var message by remember { mutableStateOf("") }
 var space by remember { mutableStateOf(storage.list("space").firstOrNull() ?: "Personal") }
 fun scoped(key:String)=if(space=="Personal")key else "space:$space:$key"
 var pinned by remember(space) { mutableStateOf(storage.list(scoped("pinned"))) }
 var hidden by remember { mutableStateOf(storage.list("hidden")) }
 var columns by remember(space) { mutableIntStateOf(storage.number(scoped("columns"),4).coerceIn(3,6)) }
 var page by remember(space) { mutableIntStateOf(0) }
 var dock by remember(space) { mutableStateOf(storage.list(scoped("dock"))) }
 var favorites by remember { mutableStateOf(storage.list("favorites")) }
 var category by remember { mutableStateOf("All") }
 var upAction by remember {mutableStateOf(storage.list("upAction").firstOrNull() ?: "Drawer")}
 var downAction by remember {mutableStateOf(storage.list("downAction").firstOrNull() ?: "Settings")}
 var widgetSizeRevision by remember {mutableIntStateOf(0)}
 var swipe by remember { mutableStateOf(storage.number("swipe",1)==1) }
 var folderNames by remember(space){mutableStateOf(storage.list(scoped("folders")))}
 var folderName by remember {mutableStateOf("")}
 var activeFolder by remember(space){mutableStateOf<String?>(null)}
 var folderRevision by remember {mutableIntStateOf(0)}
 var editGrid by remember {mutableStateOf(false)}
 var widgetPicker by remember {mutableStateOf(false)}
 fun categoryOf(app:LayerApp):String=runCatching{when(packageManager.getApplicationInfo(app.component.packageName,0).category){0->"Games";1,2,3->"Media";4->"Social";5->"News";6->"Maps";7->"Productivity";8->"Accessibility";else->"Other"}}.getOrDefault("Other")
 var onlyFavorites by remember { mutableStateOf(false) }
 var layers by remember(space) { mutableStateOf(storage.list(scoped("layers")).ifEmpty { listOf("Clock","Applications","Activities") }) }
 var theme by remember(space) { mutableStateOf(storage.list(scoped("theme")).firstOrNull() ?: "Dawn") }
 var glass by remember(space) { mutableIntStateOf(storage.number(scoped("glass"),27).coerceIn(0,100)) }
 var note by remember(space) { mutableStateOf(storage.list(scoped("note")).firstOrNull() ?: "") }
 var customSpaces by remember { mutableStateOf(storage.list("customSpaces")) }
 var newSpace by remember { mutableStateOf("") }
 var motion by remember(space) { mutableStateOf(storage.number(scoped("motion"),1)==1) }
 var order by remember(space) { mutableStateOf(storage.list(scoped("order")).filter{it in listOf("Clock","Applications","Activities")}.distinct().let{it+listOf("Clock","Applications","Activities").filterNot(it::contains)}) }
 var backupText by remember { mutableStateOf("") }
 var undo by remember(space) { mutableStateOf<String?>(null) }
 fun snapshot():String=JSONObject().put("theme",theme).put("glass",glass).put("note",note).put("columns",columns).put("motion",motion).put("layers",org.json.JSONArray(layers)).put("order",org.json.JSONArray(order)).put("pinned",org.json.JSONArray(pinned)).put("dock",org.json.JSONArray(dock)).toString()
 fun restore(raw:String){ val j=JSONObject(raw); fun readList(k:String):List<String>{val a=j.getJSONArray(k);return (0 until a.length()).map{a.getString(it)}}; val t=j.getString("theme");require(t in LayerThemes.names);val g=j.getInt("glass").coerceIn(0,100);val n=j.getString("note").take(200);val c=j.getInt("columns").coerceIn(3,6);val m=j.getBoolean("motion");val l=readList("layers").filter{it in listOf("Clock","Applications","Activities")}.distinct().ifEmpty{listOf("Applications")};val o=readList("order").filter{it in listOf("Clock","Applications","Activities")}.distinct().let{it+listOf("Clock","Applications","Activities").filterNot(it::contains)};val pins=readList("pinned").distinct().take(500);val d=readList("dock").distinct().take(5);theme=t;glass=g;note=n;columns=c;motion=m;layers=l;order=o;pinned=pins;dock=d;storage.save(scoped("theme"),listOf(t));storage.number(scoped("glass"),g,true);storage.save(scoped("note"),listOf(n));storage.number(scoped("columns"),c,true);storage.number(scoped("motion"),if(m)1 else 0,true);storage.save(scoped("layers"),l);storage.save(scoped("order"),o);storage.save(scoped("pinned"),pins);storage.save(scoped("dock"),d) }
 val animatedGlass by animateFloatAsState(glass/100f,animationSpec=tween(if(motion&&storage.number("efficient",0)==0)220 else 0),label="Glass")
 var selected by remember { mutableStateOf<LayerApp?>(null) }
 var clock by remember { mutableStateOf(Date()) }
 LaunchedEffect(Unit){ while(true){clock=Date();delay(1000)} }
 fun open(app:LayerApp){runCatching{engine.launch(app);val k=app.component.flattenToString();storage.save("recent",(listOf(k)+storage.list("recent").filter{it!=k}).take(20))}.onFailure{message="Unable to open "+app.label}}
 fun key(app:LayerApp)=app.component.flattenToString()
 val visible=apps.filter{key(it) !in hidden}
 val home=pinned.mapNotNull{k->visible.find{key(it)==k}}
 val pages=home.chunked((if(compactFlip)minOf(columns,3) else columns)*3).ifEmpty{listOf(emptyList())}
 val currentPage=page.coerceIn(0,pages.lastIndex)
 SideEffect { window.setBackgroundDrawableResource(android.R.color.transparent); if(wallpaper) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER) else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER) }
 Column(Modifier.fillMaxSize().pointerInput(screen,upAction,downAction,editGrid){if(screen=="Home"&&!editGrid){var dy=0f;detectVerticalDragGestures(onDragStart={dy=0f},onDragEnd={val target=if(dy < -100)upAction else if(dy>100)downAction else "None";if(target!="None")screen=target}){change,amount->change.consume();dy+=amount}}}.background(if(wallpaper) SolidColor(Color.Black.copy(alpha=.35f)) else LayerThemes.brush(theme)).systemBarsPadding().padding(16.dp)) {
 Text(if(engine.television)"Layers TV" else if(compactFlip)"Layers Flip" else "Layers Home",color=Color.White,fontSize=20.sp)
 if(flipMode && !engine.television) TextButton(onClick={flipMode=false;storage.number("flipMode",0,true)}){Text("Return to Standard mode",color=Color.White)}
 if(screen=="Drawer"){ OutlinedTextField(query,{query=it},label={Text("Search applications")},modifier=Modifier.fillMaxWidth()); FilterChip(selected=onlyFavorites,onClick={onlyFavorites=!onlyFavorites},label={Text("Favourites")}); var menu by remember{mutableStateOf(false)}; Box{TextButton(onClick={menu=true}){Text("Category: $category")};DropdownMenu(expanded=menu,onDismissRequest={menu=false}){(listOf("All")+visible.map{categoryOf(it)}.distinct().sorted()).forEach{c->DropdownMenuItem(text={Text(c)},onClick={category=c;menu=false})}}} }
 if(screen=="Settings"){
 GlassPanel(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())){
 Text("Display experience"); if(!engine.television){Row{FilterChip(selected=!flipMode,onClick={flipMode=false;storage.number("flipMode",0,true)},label={Text("Standard")});FilterChip(selected=flipMode,onClick={flipMode=true;storage.number("flipMode",1,true)},label={Text("Flip")})};Text("Standard is the default. Flip is optional and never automatically enabled.")}; Text("Home grid: "+columns+" columns")
 Row { Button(onClick={columns=(columns-1).coerceAtLeast(3);storage.number(scoped("columns"),columns,true)}){Text("-")}; Button(onClick={columns=(columns+1).coerceAtMost(6);storage.number(scoped("columns"),columns,true)}){Text("+")} }
 Button(onClick={runCatching{engine.requestHome()}.onFailure{message="Home selection unavailable"}}){Text("Set as default Home")}
 Button(onClick={hidden=emptyList();storage.save("hidden",hidden)}){Text("Restore hidden apps")}
 Button(onClick={runCatching{startActivity(Intent(Intent.ACTION_SET_WALLPAPER))}.onFailure{message="Wallpaper picker unavailable"}}){Text("Choose wallpaper")}
 TextButton(onClick={light=!light;storage.number("light",if(light)1 else 0,true)}){Text("Toggle light / dark")}
 TextButton(onClick={wallpaper=!wallpaper;storage.number("wallpaper",if(wallpaper)1 else 0,true)}){Text("Toggle system wallpaper")}
 Row(verticalAlignment=Alignment.CenterVertically){Switch(checked=swipe,onCheckedChange={swipe=it;storage.number("swipe",if(it)1 else 0,true)});Text("Swipe between pages")}; listOf("Up","Down").forEach{direction->Text("Swipe $direction action");Row{listOf("Drawer","Settings","Studio","None").forEach{action->FilterChip(selected=(if(direction=="Up")upAction else downAction)==action,onClick={if(direction=="Up")upAction=action else downAction=action;storage.save(if(direction=="Up")"upAction" else "downAction",listOf(action))},label={Text(action,fontSize=10.sp)})}}};TextButton(onClick={storage.number("companion",1,true);screen="Companion"}){Text("Use Companion mode")};TextButton(onClick={storage.number("companion",0,true);screen="Home"}){Text("Use Home mode")};Button(onClick={screen="Tools"}){Text("Layer Tools")};Text("0.5.0 • Source development")
 }
 } else if(screen=="Tools"){PreviewTools(this@MainActivity,storage,apps,{open(it)},{screen=it},Modifier.weight(1f).fillMaxWidth())} else if(screen=="Companion"){CompanionPanel(this@MainActivity,storage,apps,{open(it)},Modifier.weight(1f).fillMaxWidth())} else if(screen=="Folders"){ Column(Modifier.weight(1f).verticalScroll(rememberScrollState())){Text("Folders");OutlinedTextField(folderName,{folderName=it.take(24)},label={Text("Folder name")});Button(onClick={val n=folderName.trim();if(n.isNotEmpty()&&n !in folderNames&&":" !in n){folderNames=folderNames+n;storage.save(scoped("folders"),folderNames);folderName=""}}){Text("Create folder")};folderNames.forEach{n->Row{TextButton(onClick={activeFolder=n}){Text(n)};TextButton(onClick={folderNames=folderNames-n;storage.save(scoped("folders"),folderNames);storage.save(scoped("folder:$n"),emptyList())}){Text("Delete")}}};activeFolder?.let{n->Text(n);val members=remember(n,folderRevision,space){storage.list(scoped("folder:$n"))};visible.filter{key(it) in members}.forEach{app->Row{TextButton(onClick={open(app)}){Text(app.label)};TextButton(onClick={storage.save(scoped("folder:$n"),members-key(app));folderRevision++}){Text("Remove")}}};TextButton(onClick={activeFolder=null}){Text("Close folder")}}} } else if(screen=="Widgets"){Column(Modifier.weight(1f).verticalScroll(rememberScrollState())){widgetIds.forEach{id->val info=AppWidgetManager.getInstance(this@MainActivity).getAppWidgetInfo(id);if(info!=null){key(id){AndroidView(factory={widgetHost.createView(it,id,info)},modifier=Modifier.fillMaxWidth().height(160.dp))};TextButton(onClick={widgetHost.deleteAppWidgetId(id);widgetIds=widgetIds-id;saveWidgets()}){Text("Remove widget")}}};Button(onClick={widgetPicker=true}){Text("Add widget")}} } else if(screen=="Studio") {
 Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { Text("Layer Studio",fontSize=26.sp); Text("Spaces"); (listOf("Personal","Study","Gaming","Sleep")+customSpaces).forEach { name -> FilterChip(selected=space==name,onClick={space=name;storage.save("space",listOf(name))},label={Text(name)}) }; OutlinedTextField(newSpace,{newSpace=it.take(24)},label={Text("New Space name")}); Button(onClick={val n=newSpace.trim();if(n.isNotEmpty() && n !in listOf("Personal","Study","Gaming","Sleep") && n !in customSpaces && ":" !in n){customSpaces=customSpaces+n;storage.save("customSpaces",customSpaces);space=n;storage.save("space",listOf(n));newSpace=""}}){Text("Create Space")}; Text("Themes"); LayerThemes.names.forEach { name -> FilterChip(selected=theme==name,onClick={undo=snapshot();theme=name;storage.save(scoped("theme"),listOf(name))},label={Text(name)}) }; Text("Glass intensity: $glass%"); Slider(value=glass.toFloat(),onValueChange={glass=it.toInt()},onValueChangeFinished={storage.number(scoped("glass"),glass,true)},valueRange=0f..100f); GlassPanel(Modifier.fillMaxWidth(),animatedGlass){Text("Live glass preview")}; Text("Canvas • Note card"); OutlinedTextField(value=note,onValueChange={note=it.take(200);storage.save(scoped("note"),listOf(note))},label={Text("Home note")}); Text("Motion"); Row(verticalAlignment=Alignment.CenterVertically){Switch(checked=motion,onCheckedChange={undo=snapshot();motion=it;storage.number(scoped("motion"),if(it)1 else 0,true)});Text("Animate glass changes")}; Text("Replay and Backup"); Button(onClick={undo?.let{runCatching{restore(it)};undo=null}},enabled=undo!=null){Text("Undo last Studio change")}; OutlinedTextField(backupText,{backupText=it.take(100000)},label={Text("Space backup JSON")}); Row{TextButton(onClick={backupText=snapshot()}){Text("Export")};TextButton(onClick={runCatching{val before=snapshot();restore(backupText);undo=before;message="Space restored"}.onFailure{message="Invalid backup"}}){Text("Restore")}}; Text("Visible layers"); order.forEach { name -> Row(verticalAlignment=Alignment.CenterVertically){ Checkbox(checked=name in layers,onCheckedChange={ enabled -> undo=snapshot();layers=if(enabled)layers+name else layers-name;storage.save(scoped("layers"),layers.ifEmpty{listOf("Applications")}); if(layers.isEmpty())layers=listOf("Applications") });Text(name,modifier=Modifier.weight(1f));TextButton(onClick={val i=order.indexOf(name);if(i>0){undo=snapshot();order=order.toMutableList().apply{removeAt(i);add(i-1,name)};storage.save(scoped("order"),order)}}){Text("↑")} } } }
 } else {
 val shown=if(screen=="Home")if("Applications" in layers)pages[currentPage] else emptyList() else visible.filter{it.label.contains(query,true)&&(!(onlyFavorites||storage.number("focus",0)==1)||key(it) in favorites)&&(category=="All"||categoryOf(it)==category)}
 if(screen=="Home"){
 order.filter{it in layers}.forEach{layer->when(layer){
 "Clock"->{Text(SimpleDateFormat("HH:mm",Locale.getDefault()).format(clock),fontSize=if(compactFlip)40.sp else 54.sp,color=Color.White);Text(SimpleDateFormat("EEEE, d MMMM",Locale.getDefault()).format(clock),color=Color.White)}
 "Activities"->GlassPanel(Modifier.fillMaxWidth(),animatedGlass){Text("$space Space");Text(note.ifBlank{"Long-press an app in the drawer to pin it."})}
 "Applications"->{ LazyVerticalGrid(columns=if(engine.television)GridCells.Adaptive(180.dp) else GridCells.Fixed(if(compactFlip) minOf(columns,3) else columns),modifier=Modifier.weight(1f).pointerInput(screen,currentPage,pages.size,swipe,editGrid){if(screen=="Home"&&swipe&&!editGrid){var distance=0f;detectHorizontalDragGestures(onDragStart={distance=0f},onDragEnd={if(distance < -60)page=(currentPage+1).coerceAtMost(pages.lastIndex) else if(distance>60)page=(currentPage-1).coerceAtLeast(0)}){change,amount->change.consume();distance+=amount}}},verticalArrangement=Arrangement.spacedBy(12.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
 if(currentPage==0){
 items(folderNames,key={"folder:"+it}){n->Column(Modifier.fillMaxWidth().clickable{activeFolder=n;screen="Folders"}.padding(8.dp),horizontalAlignment=Alignment.CenterHorizontally){Text("▦",fontSize=36.sp,color=Color.White);Text(n,color=Color.White,maxLines=1)}}
 items(widgetIds,key={"widget:"+it},span={GridItemSpan(maxLineSpan)}){id->val info=AppWidgetManager.getInstance(this@MainActivity).getAppWidgetInfo(id);if(info!=null){val height=remember(id,widgetSizeRevision){storage.number("widgetHeight:$id",160).coerceIn(80,400)};Column{AndroidView(factory={widgetHost.createView(it,id,info)},modifier=Modifier.fillMaxWidth().height(height.dp),update={view->val width=(view.width/resources.displayMetrics.density).toInt().coerceAtLeast(1);view.updateAppWidgetSize(null,width,height,width,height)});if(editGrid)Row{TextButton(onClick={storage.number("widgetHeight:$id",(height-40).coerceAtLeast(80),true);widgetSizeRevision++}){Text("Smaller")};TextButton(onClick={storage.number("widgetHeight:$id",(height+40).coerceAtMost(400),true);widgetSizeRevision++}){Text("Larger")}}}}}
 }
 items(shown,key={key(it)}){app-> 
 if(editGrid){val density=LocalDensity.current;val cell=with(density){(resources.displayMetrics.widthPixels/density.density/columns).dp.toPx()};var delta by remember{mutableStateOf(Offset.Zero)};Box(Modifier.pointerInput(app.component,pinned,columns){detectDragGesturesAfterLongPress(onDragStart={delta=Offset.Zero},onDragEnd={val from=pinned.indexOf(key(app));if(from>=0){val shift=kotlin.math.round(delta.x/cell).toInt()+kotlin.math.round(delta.y/cell).toInt()*columns;val to=(from+shift).coerceIn(0,pinned.lastIndex);pinned=pinned.toMutableList().apply{removeAt(from);add(to,key(app))};storage.save(scoped("pinned"),pinned)};delta=Offset.Zero}){change,amount->change.consume();delta+=amount}}){AppTile(app,{open(app)},{})}}else AppTile(app,{open(app)},{selected=app})
 }
 }}
 }}
 if("Applications" !in layers) Spacer(Modifier.weight(1f))
 }else{ LazyVerticalGrid(columns=if(engine.television)GridCells.Adaptive(160.dp) else GridCells.Fixed(if(compactFlip) minOf(columns,3) else columns),modifier=Modifier.weight(1f).pointerInput(screen,currentPage,pages.size,swipe,editGrid){if(screen=="Home"&&swipe&&!editGrid){var distance=0f;detectHorizontalDragGestures(onDragStart={distance=0f},onDragEnd={if(distance < -60)page=(currentPage+1).coerceAtMost(pages.lastIndex) else if(distance>60)page=(currentPage-1).coerceAtLeast(0)}){change,amount->change.consume();distance+=amount}}},verticalArrangement=Arrangement.spacedBy(12.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
 items(shown,key={key(it)}){app-> AppTile(app,{open(app)},{selected=app})}
 }}

 }
 if(screen=="Home"){ Row{TextButton(onClick={editGrid=!editGrid}){Text(if(editGrid)"Done editing" else "Reorder")};TextButton(onClick={screen="Widgets"}){Text("Widgets")};TextButton(onClick={screen="Folders"}){Text("Folders")}}; Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center){TextButton(onClick={page=(currentPage-1).coerceAtLeast(0)}){Text("‹")};Text("Page ${currentPage+1} / ${pages.size}");TextButton(onClick={page=(currentPage+1).coerceAtMost(pages.lastIndex)}){Text("›")}}; Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){dock.mapNotNull{k->visible.find{key(it)==k}}.take(5).forEach{app->Box(Modifier.weight(1f)){AppTile(app,{open(app)},{selected=app})}}} }
 if(remoteNotice.isNotBlank())Text(remoteNotice,color=Color.White)
 if(message.isNotEmpty()) Text(message)
 GlassPanel(Modifier.fillMaxWidth(),animatedGlass){
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
 listOf("Home","Drawer","Studio","Companion","Settings").forEach{tab-> TextButton(modifier=Modifier.weight(1f),contentPadding=PaddingValues(horizontal=2.dp),onClick={screen=tab;query=""}){Text(tab,fontSize=if(compactFlip)10.sp else 12.sp,color=if(screen==tab)Color.White else Color(0xFFB9C8F4))}}
 }
 }
 }
 if(welcome){AlertDialog(onDismissRequest={},title={Text("Welcome to Layers Home")},text={Text("Woods Studio • Materials 2. Choose Home or Companion. Standard display mode is the default.")},confirmButton={TextButton(onClick={storage.number("welcomed",1,true);welcome=false;screen="Home"}){Text("Home")}},dismissButton={TextButton(onClick={storage.number("welcomed",1,true);storage.number("companion",1,true);welcome=false;screen="Companion"}){Text("Companion")}})}
 if(widgetPicker){AlertDialog(onDismissRequest={widgetPicker=false},title={Text("Add Android widget")},text={Column(Modifier.heightIn(max=360.dp).verticalScroll(rememberScrollState())){val manager=AppWidgetManager.getInstance(this@MainActivity);manager.installedProviders.forEach{info->TextButton(onClick={widgetPicker=false;val id=widgetHost.allocateAppWidgetId();pendingWidget=id;if(manager.bindAppWidgetIdIfAllowed(id,info.provider))finishWidget(id) else {try{startActivityForResult(Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,info.provider),41)}catch(e:Exception){widgetHost.deleteAppWidgetId(id);pendingWidget=-1;message="Widget binding unavailable"}}}){Text(info.loadLabel(packageManager))}}}},confirmButton={TextButton(onClick={widgetPicker=false}){Text("Cancel")}})}
 selected?.let{app-> AlertDialog(onDismissRequest={selected=null},title={Text(app.label)},text={Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState())){
 folderNames.forEach{n->TextButton(onClick={val k=scoped("folder:$n");storage.save(k,(storage.list(k)+key(app)).distinct());folderRevision++;selected=null}){Text("Add to $n")}}
 TextButton(onClick={val k=key(app);pinned=if(k in pinned)pinned-k else pinned+k;storage.save(scoped("pinned"),pinned);selected=null}){Text(if(key(app) in pinned)"Remove from Home" else "Pin to Home")}
 TextButton(onClick={val k=key(app);val i=pinned.indexOf(k);if(i>0){pinned=pinned.toMutableList().apply{removeAt(i);add(i-1,k)};storage.save(scoped("pinned"),pinned)};selected=null}){Text("Move earlier")}
 TextButton(onClick={val k=key(app);dock=if(k in dock)dock-k else (dock+k).takeLast(5);storage.save(scoped("dock"),dock);selected=null}){Text(if(key(app) in dock)"Remove from dock" else "Add to dock")}
 TextButton(onClick={val k=key(app);favorites=if(k in favorites)favorites-k else favorites+k;storage.save("favorites",favorites);selected=null}){Text("Toggle favourite")}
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
