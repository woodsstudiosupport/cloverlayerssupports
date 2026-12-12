package com.woodsstudio.clover.layers
import android.content.Context
import org.json.JSONArray
class LayerStorage(context: Context) {
 private val prefs=context.getSharedPreferences("layers_home",Context.MODE_PRIVATE)
 fun list(key:String):List<String> = runCatching { val a=JSONArray(prefs.getString(key,"[]")); (0 until a.length()).map { a.getString(it) } }.getOrDefault(emptyList())
 fun save(key:String,values:List<String>) { prefs.edit().putString(key,JSONArray(values).toString()).apply() }
 fun number(key:String,default:Int)=prefs.getInt(key,default)
 fun number(key:String,value:Int,save:Boolean){ if(save) prefs.edit().putInt(key,value).apply() }
}
