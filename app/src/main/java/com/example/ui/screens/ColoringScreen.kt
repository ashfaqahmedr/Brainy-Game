package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke

data class StrokePath(val path: Path, val color: Color, val strokeWidth: Float)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColoringScreen(level: Int, onNavigateBack: () -> Unit, onLevelUp: () -> Unit) {
    val availableColors = listOf(
        Color.Red, Color.Green, Color.Blue, Color.Yellow, 
        Color.Magenta, Color.Cyan, Color.Black, Color.DarkGray
    ).take(minOf(level + 3, 8))

    var currentColor by remember { mutableStateOf(availableColors.first()) }
    var strokePaths = remember { mutableStateListOf<StrokePath>() }
    var strokeCount by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Coloring Book - Level $level") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            ) {
                availableColors.forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (color == currentColor) 4.dp else 1.dp,
                                color = if (color == currentColor) MaterialTheme.colorScheme.onSurface else Color.Gray,
                                shape = CircleShape
                            )
                            .clickable { currentColor = color }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color.White)
                    .border(2.dp, Color.LightGray)
            ) {
                var currentPath by remember { mutableStateOf<Path?>(null) }
                
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(currentColor) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val path = Path().apply {
                                        moveTo(offset.x, offset.y)
                                    }
                                    currentPath = path
                                    strokePaths.add(StrokePath(path, currentColor, 20f))
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    currentPath?.lineTo(change.position.x, change.position.y)
                                    // Trigger recomposition
                                    strokeCount++
                                },
                                onDragEnd = {
                                    currentPath = null
                                }
                            )
                        }
                ) {
                    val count = strokeCount // trigger read
                    strokePaths.forEach { stroke ->
                        drawPath(
                            path = stroke.path,
                            color = stroke.color,
                            style = Stroke(
                                width = stroke.strokeWidth,
                                cap = StrokeCap.Round,
                                join = androidx.compose.ui.graphics.StrokeJoin.Round
                            )
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    onLevelUp()
                    onNavigateBack()
                },
                modifier = Modifier.fillMaxWidth().height(64.dp),
                enabled = strokePaths.isNotEmpty() // Let them draw a bit before completing
            ) {
                Text("Complete Masterpiece! \uD83C\uDFA8")
            }
        }
    }
}
