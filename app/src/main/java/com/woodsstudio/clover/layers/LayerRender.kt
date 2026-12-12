package com.woodsstudio.clover.layers
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
object LayerRender {
 val background=Brush.verticalGradient(listOf(Color(0xFF765A76),Color(0xFF405B99),Color(0xFF18233D)))
}
@Composable fun GlassPanel(modifier:Modifier=Modifier,opacity:Float=.12f,content:@Composable ColumnScope.()->Unit){
 Column(modifier.background(Color.White.copy(alpha=opacity.coerceIn(0f,1f)),RoundedCornerShape(24.dp)).padding(16.dp),content=content)
}
