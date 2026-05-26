package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserProgress

@Composable
fun DashboardScreen(
    progress: UserProgress?,
    onNavigateToMemory: () -> Unit,
    onNavigateToColoring: () -> Unit,
    onNavigateToPuzzle: () -> Unit,
    onNavigateToBubble: () -> Unit
) {
    if (progress == null) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFFFBE6)), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color(0xFFFFB300))
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFFBE6))
            .padding(top = 24.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFFF7043))
                    .border(2.dp, Color.White, RoundedCornerShape(16.dp))
                    .shadow(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("🦁", fontSize = 24.sp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hi, Leo!",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF42221F),
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Level 4 • Explorer",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF8D6E63),
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            // Settings Icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .shadow(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("⚙️", fontSize = 20.sp)
            }
        }

        // Progress Tracker (Coins)
        Box(
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(Color(0xFFFFE082))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "BRAIN POWER",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF5D4037),
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "${progress.coins} / 1000 XP",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF795548)
                    )
                }
                
                // Progress Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(Color.White.copy(alpha = 0.5f))
                ) {
                    val progressFraction = (progress.coins / 1000f).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = progressFraction.takeIf { it > 0 } ?: 0.05f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(percent = 50))
                            .background(Color(0xFFFFB300))
                    )
                }
            }
        }

        // Main Activity Grid
        Column(
            modifier = Modifier
                .weight(1f) // Changed from fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ActivityCard(
                    modifier = Modifier.weight(1f).aspectRatio(1f),
                    color = Color(0xFF4FC3F7),
                    borderColor = Color(0xFF0288D1),
                    icon = "🧩",
                    title = "Shape Puzzle",
                    level = "Level ${progress.puzzleLevel}",
                    onClick = onNavigateToPuzzle
                )
                ActivityCard(
                    modifier = Modifier.weight(1f).aspectRatio(1f),
                    color = Color(0xFFAB47BC),
                    borderColor = Color(0xFF7B1FA2),
                    icon = "🎨",
                    title = "Coloring Book",
                    level = "Level ${progress.coloringLevel}",
                    onClick = onNavigateToColoring
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ActivityCard(
                    modifier = Modifier.weight(1f).aspectRatio(1f),
                    color = Color(0xFFFFA726),
                    borderColor = Color(0xFFF57C00),
                    icon = "🃏",
                    title = "Memory Match",
                    level = "Level ${progress.memoryLevel}",
                    onClick = onNavigateToMemory
                )
                ActivityCard(
                    modifier = Modifier.weight(1f).aspectRatio(1f),
                    color = Color(0xFF66BB6A),
                    borderColor = Color(0xFF388E3C),
                    icon = "🫧",
                    title = "Bubble Shooter",
                    level = "Level ${progress.bubbleLevel}",
                    onClick = onNavigateToBubble
                )
            }
        }
        
        // Daily Mission Bar
        Box(modifier = Modifier.padding(24.dp).fillMaxWidth().height(80.dp).clip(RoundedCornerShape(32.dp)).background(Color(0xFFC62828)).clickable {}.padding(bottom = 6.dp)) {
            Row(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(32.dp)).background(Color(0xFFEF5350)), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text("⭐", fontSize = 28.sp)
                Spacer(modifier = Modifier.width(12.dp))
                Text("DAILY MISSION", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            }
        }
    }
}

@Composable
fun ActivityCard(
    modifier: Modifier = Modifier,
    color: Color,
    borderColor: Color,
    icon: String,
    title: String,
    level: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val yOffset = if (isPressed) 4.dp else 0.dp
    val bottomPadding = if (isPressed) 2.dp else 6.dp

    Box(
        modifier = modifier
            .padding(top = yOffset)
            .clip(RoundedCornerShape(32.dp))
            .background(borderColor)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = bottomPadding)
                .clip(RoundedCornerShape(32.dp))
                .background(color)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Text(icon, fontSize = 32.sp)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title.replace(" ", "\n"),
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                level,
                color = Color.White.copy(alpha = 0.9f),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}
