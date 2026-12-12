package com.woodsstudio.clover.layers
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable fun PreviewTools(context:Context,store:LayerStorage,apps:List<LayerApp>,launch:(LayerApp)->Unit,navigate:(String)->Unit,modifier:Modifier=Modifier){
 var tab by remember{mutableStateOf("Index")}
 var query by remember{mutableStateOf("")}
 var focus by remember{mutableStateOf(store.number("focus",0)==1)}
 var routine by remember{mutableStateOf(store.list("routine").firstOrNull() ?: "Studio")}
 var efficient by remember{mutableStateOf(store.number("efficient",0)==1)}
 var labs by remember{mutableStateOf(store.number("labs",0)==1)}
 var recovery by remember{mutableStateOf(false)}
 Column(modifier.verticalScroll(rememberScrollState()).padding(12.dp)){
 Text("Layer Tools")
 listOf(listOf("Index","Flow","Focus"),listOf("Intelligence","Efficiency"),listOf("Recovery","Labs","Diagnostics")).forEach{group->Row{group.forEach{n->FilterChip(selected=tab==n,onClick={tab=n},label={Text(n)})}}}
 when(tab){
 "Index"->{OutlinedTextField(query,{query=it},label={Text("Search apps and features")});listOf("Home","Drawer","Studio","Companion","Settings","Folders","Widgets").filter{it.contains(query,true)}.forEach{n->TextButton(onClick={navigate(n)}){Text(n)}};apps.filter{it.label.contains(query,true)}.take(30).forEach{a->TextButton(onClick={launch(a)}){Text(a.label)}}}
 "Flow"->{Text("Choose a manually triggered routine");listOf("Studio","Companion","Drawer").forEach{n->FilterChip(selected=routine==n,onClick={routine=n;store.save("routine",listOf(n))},label={Text(n)})};Button(onClick={navigate(routine)}){Text("Run routine")}}
 "Focus"->{Switch(checked=focus,onCheckedChange={focus=it;store.number("focus",if(it)1 else 0,true)});Text("Show only favourite apps in the drawer while Focus is enabled.")}
 "Intelligence"->{Text("Recently opened apps");store.list("recent").mapNotNull{k->apps.find{it.component.flattenToString()==k}}.take(8).forEach{a->TextButton(onClick={launch(a)}){Text(a.label)}}}
 "Efficiency"->{Switch(checked=efficient,onCheckedChange={efficient=it;store.number("efficient",if(it)1 else 0,true)});Text("Reduce animation and background configuration refresh frequency.")}
 "Recovery"->{Button(onClick={recovery=true}){Text("Reset display preferences")};if(recovery)AlertDialog(onDismissRequest={recovery=false},title={Text("Reset display preferences?")},text={Text("Return to Standard mode and restore default appearance on restart.")},confirmButton={TextButton(onClick={store.number("flipMode",0,true);store.number("light",0,true);store.number("wallpaper",0,true);recovery=false;(context as? android.app.Activity)?.recreate()}){Text("Reset")}},dismissButton={TextButton(onClick={recovery=false}){Text("Cancel")}})}
 "Labs"->{Switch(checked=labs,onCheckedChange={labs=it;store.number("labs",if(it)1 else 0,true)});Text("Experimental feature opt-in preference")}
 "Diagnostics"->{Text("Android "+android.os.Build.VERSION.RELEASE);Text(android.os.Build.MANUFACTURER+" "+android.os.Build.MODEL);Text("Launchable apps: "+apps.size);Text("Layers 0.5 source preview")}
 }
 }
}
