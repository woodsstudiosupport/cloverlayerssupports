package com.woodsstudio.clover.layers
import android.content.Context
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection
object LayerSync{
 suspend fun refresh(context:Context):Boolean=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){
 runCatching{
 val storage=LayerStorage(context)
 for(name in listOf("system","features")){
 val connection=URL("https://raw.githubusercontent.com/woodsstudiosupport/cloverlayerssupports/main/remote/$name.json").openConnection() as HttpsURLConnection
 connection.connectTimeout=5000;connection.readTimeout=5000;connection.instanceFollowRedirects=false
 try{require(connection.responseCode==200);val raw=connection.inputStream.bufferedReader().use{reader->val buffer=CharArray(65537);var total=0;while(total<buffer.size){val n=reader.read(buffer,total,buffer.size-total);if(n<0)break;total+=n};require(total<=65536);String(buffer,0,total)};require(JSONObject(raw).getInt("schemaVersion")==1);storage.save("remote:$name",listOf(raw))}finally{connection.disconnect()}
 };true
 }.getOrDefault(false)
 }
}
