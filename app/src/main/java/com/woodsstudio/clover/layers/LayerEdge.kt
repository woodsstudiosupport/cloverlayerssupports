package com.woodsstudio.clover.layers
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.Button
object LayerEdge{
 private var panel:LinearLayout?=null
 fun show(context:Context,apps:List<LayerApp>){
 val ctx=context.applicationContext
 val wm=ctx.getSystemService(WindowManager::class.java)
 panel?.let{runCatching{wm.removeView(it)}};panel=null
 if(!android.provider.Settings.canDrawOverlays(ctx))return
 val view=LinearLayout(ctx).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(0xEE26344E.toInt())}
 fun close(){runCatching{wm.removeView(view)};panel=null}
 view.addView(Button(ctx).apply{text="Close Edge";setOnClickListener{close()}})
 apps.take(6).forEach{app->view.addView(Button(ctx).apply{text=app.label;setOnClickListener{close();runCatching{ctx.startActivity(Intent(Intent.ACTION_MAIN).setComponent(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}}})}
 val params=WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.END or Gravity.CENTER_VERTICAL}
 runCatching{wm.addView(view,params);panel=view}
 }
}
