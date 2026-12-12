package com.woodsstudio.clover.layers
import android.content.Context
import android.os.BatteryManager
import android.os.StatFs
import android.os.Environment
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable fun CompanionPanel(context:Context,storage:LayerStorage,apps:List<LayerApp>,launch:(LayerApp)->Unit,modifier:Modifier=Modifier){
 var tab by remember{mutableStateOf("Pulse")}
 var shelf by remember{mutableStateOf(storage.list("shelf"))}
 var draft by remember{mutableStateOf("")}
 var shortcuts by remember{mutableStateOf(storage.list("orbit"))}
 var query by remember{mutableStateOf("")}
 val battery=context.getSystemService(BatteryManager::class.java)
 var charge by remember{mutableIntStateOf(0)}
 LaunchedEffect(Unit){while(true){charge=battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);kotlinx.coroutines.delay(5000)}}
 Column(modifier.verticalScroll(rememberScrollState()).padding(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
 Text("Layer Companion",fontSize=26.sp)
 listOf(listOf("Pulse","Peek","Orbit"),listOf("Shelf","Control","Edge")).forEach{group->Row{group.forEach{item->FilterChip(selected=tab==item,onClick={tab=item},label={Text(item)})}}}
 when(tab){
 "Pulse","Peek"->{val disk=StatFs(Environment.getDataDirectory().path);GlassPanel{Text("Battery: $charge%");Text("Available storage: "+(disk.availableBytes/1073741824L)+" GB");Text("Installed launchable apps: "+apps.size)}}
 "Orbit","Edge"->{Text(if(tab=="Orbit")"Quick shortcuts" else "Edge shortcut collection");shortcuts.mapNotNull{k->apps.find{it.component.flattenToString()==k}}.forEach{app->Row{TextButton(onClick={launch(app)}){Text(app.label)};TextButton(onClick={shortcuts=shortcuts-app.component.flattenToString();storage.save("orbit",shortcuts)}){Text("Remove")}}};OutlinedTextField(query,{query=it},label={Text("Find shortcuts")});apps.filter{it.label.contains(query,true)}.take(12).forEach{app->TextButton(onClick={shortcuts=(shortcuts+app.component.flattenToString()).distinct().take(12);storage.save("orbit",shortcuts)}){Text("Add "+app.label)}}}
 "Shelf"->{OutlinedTextField(draft,{draft=it.take(4000)},label={Text("Save text")});Button(onClick={if(draft.isNotBlank()){shelf=(listOf(draft)+shelf).take(30);storage.save("shelf",shelf);draft=""}}){Text("Save to Shelf")};shelf.forEachIndexed{i,item->GlassPanel{Text(item);Row{TextButton(onClick={val clipboard=context.getSystemService(android.content.ClipboardManager::class.java);clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Layer Shelf",item))}){Text("Copy")};TextButton(onClick={shelf=shelf.filterIndexed{index,_->index!=i};storage.save("shelf",shelf)}){Text("Delete")}}}}}
 "Control"->{listOf("Wi-Fi" to android.provider.Settings.ACTION_WIFI_SETTINGS,"Bluetooth" to android.provider.Settings.ACTION_BLUETOOTH_SETTINGS,"Display" to android.provider.Settings.ACTION_DISPLAY_SETTINGS,"Sound" to android.provider.Settings.ACTION_SOUND_SETTINGS).forEach{(name,action)->Button(onClick={runCatching{context.startActivity(android.content.Intent(action))}}){Text(name)}}}
 }
 }
}
