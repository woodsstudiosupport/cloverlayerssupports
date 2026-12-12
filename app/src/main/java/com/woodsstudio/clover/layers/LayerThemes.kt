package com.woodsstudio.clover.layers
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
object LayerThemes {
 val names=listOf("Dawn","Ocean","Obsidian","Forest","Lavender")
 fun brush(name:String):Brush=Brush.verticalGradient(when(name){
 "Ocean"->listOf(Color(0xFF226D86),Color(0xFF243D76),Color(0xFF101D35))
 "Obsidian"->listOf(Color(0xFF42434C),Color(0xFF24252C),Color(0xFF101116))
 "Forest"->listOf(Color(0xFF577C62),Color(0xFF284B43),Color(0xFF152A28))
 "Lavender"->listOf(Color(0xFF9A79B8),Color(0xFF554F88),Color(0xFF28263E))
 else->listOf(Color(0xFFB77E85),Color(0xFF646FA8),Color(0xFF263957))
 })
}
