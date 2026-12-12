package com.woodsstudio.clover.layers
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
@Composable fun LayerStartup(done:()->Unit){
 var phase by remember{mutableIntStateOf(0)}
 val progress=remember{Animatable(0f)}
 LaunchedEffect(Unit){progress.animateTo(1f,tween(650));delay(350);phase=1;progress.snapTo(0f);progress.animateTo(1f,tween(850));delay(350);done()}
 Box(Modifier.fillMaxSize().background(Color(0xFF10131D)),contentAlignment=Alignment.Center){
 Column(horizontalAlignment=Alignment.CenterHorizontally){
 if(phase==0)Text("WOODS STUDIO",color=Color.White.copy(alpha=progress.value),fontSize=26.sp)
 else {Canvas(Modifier.size(160.dp)){for(i in 2 downTo 0){val y=size.height*.42f+i*size.height*.15f+(1-progress.value)*(i-1)*size.height*.35f;val x=size.width/2;val w=size.width*.40f;val h=size.height*.19f;val path=Path().apply{moveTo(x,y-h);lineTo(x+w,y);lineTo(x,y+h);lineTo(x-w,y);close()};drawPath(path,Brush.horizontalGradient(listOf(Color(0xFFF8BBAA),Color(0xFF88A9EE))),alpha=.65f+.1f*i)}};Text("Layers Home",color=Color.White,fontSize=30.sp);Text("Materials 2",color=Color.LightGray)}
 }
 }
}
