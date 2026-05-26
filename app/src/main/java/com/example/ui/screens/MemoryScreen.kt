package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

val ALL_EMOJIS = listOf("🐶", "🐱", "🐰", "🐘", "🐒", "🦁", "🐼", "🐸", "🐷", "🐧", "🐙", "🐢", "🐳", "🐝", "🐞", "🦄")

data class MemoryCard(val id: Int, val emoji: String, var isFaceUp: Boolean = false, var isMatched: Boolean = false)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryScreen(level: Int, onNavigateBack: () -> Unit, onLevelUp: () -> Unit) {
    val pairsCount = minOf(level * 2 + 2, ALL_EMOJIS.size) // max 16 pairs
    
    var cards by remember { mutableStateOf(generateCards(pairsCount)) }
    var firstSelected by remember { mutableStateOf<Int?>(null) }
    var isChecking by remember { mutableStateOf(false) }
    
    val allMatched = cards.isNotEmpty() && cards.all { it.isMatched }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Memory Match - Level $level") },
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
            LazyVerticalGrid(
                columns = GridCells.Adaptive(80.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(cards) { card ->
                    MemoryCardView(card = card, onClick = {
                        if (!isChecking && !card.isFaceUp && !card.isMatched) {
                            val newCards = cards.toMutableList()
                            val index = newCards.indexOfFirst { it.id == card.id }
                            newCards[index] = newCards[index].copy(isFaceUp = true)
                            cards = newCards
                            
                            if (firstSelected == null) {
                                firstSelected = index
                            } else {
                                isChecking = true
                            }
                        }
                    })
                }
            }
            
            if (allMatched) {
                Button(
                    onClick = {
                        onLevelUp()
                        onNavigateBack()
                    },
                    modifier = Modifier.padding(16.dp).fillMaxWidth().height(64.dp)
                ) {
                    Text("Level Complete! \uD83C\uDF89")
                }
            }
        }
    }

    LaunchedEffect(isChecking) {
        if (isChecking && firstSelected != null) {
            delay(1000)
            val selectedCards = cards.filter { it.isFaceUp && !it.isMatched }
            if (selectedCards.size == 2) {
                val newCards = cards.toMutableList()
                if (selectedCards[0].emoji == selectedCards[1].emoji) {
                    val idx1 = newCards.indexOfFirst { it.id == selectedCards[0].id }
                    val idx2 = newCards.indexOfFirst { it.id == selectedCards[1].id }
                    newCards[idx1] = newCards[idx1].copy(isMatched = true)
                    newCards[idx2] = newCards[idx2].copy(isMatched = true)
                } else {
                    val idx1 = newCards.indexOfFirst { it.id == selectedCards[0].id }
                    val idx2 = newCards.indexOfFirst { it.id == selectedCards[1].id }
                    newCards[idx1] = newCards[idx1].copy(isFaceUp = false)
                    newCards[idx2] = newCards[idx2].copy(isFaceUp = false)
                }
                cards = newCards
            }
            firstSelected = null
            isChecking = false
        }
    }
}

fun generateCards(pairs: Int): List<MemoryCard> {
    val emojis = ALL_EMOJIS.shuffled().take(pairs)
    val deck = (emojis + emojis).shuffled()
    return deck.mapIndexed { index, emoji -> MemoryCard(index, emoji) }
}

@Composable
fun MemoryCardView(card: MemoryCard, onClick: () -> Unit) {
    val rotation by animateFloatAsState(
        targetValue = if (card.isFaceUp || card.isMatched) 180f else 0f,
        animationSpec = tween(500), label = ""
    )
    
    val isFront = rotation > 90f

    Card(
        modifier = Modifier
            .aspectRatio(1f)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (card.isMatched) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (isFront) {
                Text(
                    text = card.emoji,
                    fontSize = 40.sp,
                    modifier = Modifier.graphicsLayer { rotationY = 180f }
                )
            } else {
                Text(text = "❓", fontSize = 40.sp)
            }
        }
    }
}
