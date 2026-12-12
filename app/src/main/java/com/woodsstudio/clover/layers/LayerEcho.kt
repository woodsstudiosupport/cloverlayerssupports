package com.woodsstudio.clover.layers
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
class LayerEcho:NotificationListenerService(){
 override fun onNotificationPosted(sbn:StatusBarNotification){
 val store=LayerStorage(this)
 if(store.number("echoEnabled",0)!=1)return
 val title=sbn.notification.extras.getCharSequence("android.title")?.toString()?.take(120) ?: return
 store.save("echo",(listOf(sbn.packageName+" • "+title)+store.list("echo")).take(50))
 }
}
