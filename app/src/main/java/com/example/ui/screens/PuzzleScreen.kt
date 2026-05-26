package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleScreen(level: Int, onNavigateBack: () -> Unit, onLevelUp: () -> Unit) {
    val totalNumbers = minOf(level + 2, 9)
    var numbers by remember { mutableStateOf((1..totalNumbers).toList().shuffled()) }
    var currentTarget by remember { mutableIntStateOf(1) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    
    val isComplete = currentTarget > totalNumbers

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Shape Puzzle - Level $level") },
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
            Text(
                "Tap the numbers in order! \nNext: $currentTarget", 
                style = MaterialTheme.typography.headlineSmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(numbers) { num ->
                    val isHidden = num < currentTarget
                    if (!isHidden) {
                        Surface(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .clickable {
                                    if (num == currentTarget) {
                                        currentTarget++
                                        errorMsg = null
                                    } else {
                                        errorMsg = "Oops! Try to find $currentTarget"
                                    }
                                },
                            color = MaterialTheme.colorScheme.primaryContainer,
                            tonalElevation = 8.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = num.toString(),
                                    fontSize = 48.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    } else {
                        // Empty space to maintain grid
                        Box(modifier = Modifier.aspectRatio(1f))
                    }
                }
            }
            
            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (isComplete) {
                Button(
                    onClick = {
                        onLevelUp()
                        onNavigateBack()
                    },
                    modifier = Modifier.fillMaxWidth().height(64.dp)
                ) {
                    Text("Puzzle Solved! \uD83E\uDDE9")
                }
            }
        }
    }
}
