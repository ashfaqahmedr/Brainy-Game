package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.isActive
import androidx.compose.runtime.withFrameNanos
import kotlin.math.*

val BUBBLE_COLORS = listOf(
    Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFF43A047),
    Color(0xFFFDD835), Color(0xFF8E24AA), Color(0xFFFB8C00)
)

enum class PowerupType { NONE, BOMB, RAINBOW, FIREBALL }

data class GridPos(val row: Int, val col: Int)
data class Bubble(val pos: GridPos, val color: Color)
data class Projectile(val pos: Offset, val velocity: Offset, val color: Color, val type: PowerupType = PowerupType.NONE)

const val COLS_EVEN = 8
const val COLS_ODD = 7
const val PI_F = 3.1415927f

fun getBubbleCenter(row: Int, col: Int, radius: Float): Offset {
    val w = radius * 2
    val h = radius * sqrt(3f)
    val xOffset = if (row % 2 == 0) radius else radius * 2
    return Offset(xOffset + col * w, radius + row * h)
}

fun getGridPos(current: Offset, radius: Float): GridPos {
    var bestPos = GridPos(0, 0)
    var minDist = Float.MAX_VALUE
    val h = radius * sqrt(3f)
    val maxRow = maxOf(0, (current.y / h).toInt() + 1)
    for (r in maxOf(0, maxRow - 2)..maxRow + 1) {
        val cols = if (r % 2 == 0) COLS_EVEN else COLS_ODD
        for (c in 0 until cols) {
            val center = getBubbleCenter(r, c, radius)
            val dist = hypot(current.x - center.x, current.y - center.y)
            if (dist < minDist) {
                minDist = dist
                bestPos = GridPos(r, c)
            }
        }
    }
    return bestPos
}

fun getNeighbors(p: GridPos): List<GridPos> {
    val evenRow = p.row % 2 == 0
    val offsets = if (evenRow) {
        listOf(-1 to -1, -1 to 0, 0 to -1, 0 to 1, 1 to -1, 1 to 0)
    } else {
        listOf(-1 to 0, -1 to 1, 0 to -1, 0 to 1, 1 to 0, 1 to 1)
    }
    return offsets.map { GridPos(p.row + it.first, p.col + it.second) }
}

fun findMatches(start: GridPos, color: Color, grid: Map<GridPos, Bubble>): Set<GridPos> {
    val visited = mutableSetOf<GridPos>()
    val queue = mutableListOf(start)
    visited.add(start)

    while (queue.isNotEmpty()) {
        val current = queue.removeAt(0)
        getNeighbors(current).forEach { n ->
            if (n !in visited && grid[n]?.color == color) {
                visited.add(n)
                queue.add(n)
            }
        }
    }
    return visited
}

fun findFloating(grid: Map<GridPos, Bubble>): Set<GridPos> {
    val visited = mutableSetOf<GridPos>()
    val queue = mutableListOf<GridPos>()

    grid.keys.filter { it.row == 0 }.forEach {
        visited.add(it)
        queue.add(it)
    }

    while (queue.isNotEmpty()) {
        val current = queue.removeAt(0)
        getNeighbors(current).forEach { n ->
            if (n !in visited && grid.containsKey(n)) {
                visited.add(n)
                queue.add(n)
            }
        }
    }

    return grid.keys - visited
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.draw3DBubble(
    color: Color, 
    radius: Float, 
    center: Offset, 
    powerup: PowerupType = PowerupType.NONE,
    isGlow: Boolean = false
) {
    if (radius <= 0f) return

    // Soft drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.22f),
        radius = radius * 0.95f,
        center = center + Offset(1.5.dp.toPx(), 3.5.dp.toPx())
    )

    // Outer Selection Halo
    if (isGlow) {
        drawCircle(
            color = Color.White.copy(alpha = 0.5f),
            radius = radius * 1.05f,
            center = center,
            style = Stroke(width = 3.dp.toPx())
        )
    }

    // Bomb Powerup rendering
    if (powerup == PowerupType.BOMB) {
        val bGradient = Brush.radialGradient(
            colors = listOf(Color(0xFF555555), Color(0xFF1E1E1E), Color.Black),
            center = center - Offset(radius * 0.2f, radius * 0.2f),
            radius = radius
        )
        drawCircle(brush = bGradient, radius = radius * 0.9f, center = center)
        drawCircle(Color.White.copy(alpha = 0.6f), radius = radius * 0.2f, center = center - Offset(radius * 0.35f, radius * 0.35f))
        
        // Bomb fuse lines
        val fPath = Path().apply {
            moveTo(center.x, center.y - radius * 0.5f)
            quadraticTo(center.x + radius * 0.35f, center.y - radius * 0.85f, center.x + radius * 0.5f, center.y - radius * 0.75f)
        }
        drawPath(fPath, color = Color(0xFFFFB300), style = Stroke(width = 2.dp.toPx()))
        drawCircle(Color.Red, radius = radius * 0.18f, center = center + Offset(radius * 0.5f, -radius * 0.75f))
        return
    }

    // Fireball Powerup rendering
    if (powerup == PowerupType.FIREBALL) {
        val fGradient = Brush.radialGradient(
            colors = listOf(Color(0xFFFFEE58), Color(0xFFFF9100), Color(0xFFD50000)),
            center = center,
            radius = radius
        )
        drawCircle(brush = fGradient, radius = radius * 0.9f, center = center)
        drawCircle(Color.White.copy(alpha = 0.65f), radius = radius * 0.45f, center = center)
        drawCircle(Color(0xFFFFEA00), radius = radius * 0.25f, center = center)
        return
    }

    // Dynamic light / shadow calculations based on bubble color
    val getLightColor = { c: Color ->
        Color(
            red = minOf(1f, c.red + 0.45f),
            green = minOf(1f, c.green + 0.45f),
            blue = minOf(1f, c.blue + 0.45f),
            alpha = 1f
        )
    }
    val getDarkColor = { c: Color ->
        Color(
            red = c.red * 0.4f,
            green = c.green * 0.4f,
            blue = c.blue * 0.4f,
            alpha = 1f
        )
    }

    val paintBrush = if (powerup == PowerupType.RAINBOW) {
        Brush.sweepGradient(
            colors = listOf(Color.Red, Color.Yellow, Color.Green, Color.Blue, Color.Magenta, Color.Red),
            center = center
        )
    } else {
        val gradientRadius = radius * 1.35f
        val gradientCenter = center - Offset(radius * 0.25f, radius * 0.25f)
        Brush.radialGradient(
            colors = listOf(getLightColor(color), color, getDarkColor(color)),
            center = gradientCenter,
            radius = if (gradientRadius > 0f) gradientRadius else 1.0f
        )
    }

    drawCircle(brush = paintBrush, radius = radius * 0.9f, center = center)

    // Inner custom vector symbols representing 3D elements inside
    if (powerup == PowerupType.NONE) {
        val symColor = Color.White.copy(alpha = 0.82f)
        when {
            // RED Clover (♣️ symbol - 3 leaves + stem)
            color.red > 0.8f && color.green < 0.4f && color.blue < 0.4f -> {
                val leafRad = radius * 0.15f
                drawCircle(symColor, radius = leafRad, center = center + Offset(0f, -radius * 0.15f))
                drawCircle(symColor, radius = leafRad, center = center + Offset(-radius * 0.15f, radius * 0.08f))
                drawCircle(symColor, radius = leafRad, center = center + Offset(radius * 0.15f, radius * 0.08f))
                drawCircle(symColor, radius = radius * 0.11f, center = center)
                val stem = Path().apply {
                    moveTo(center.x, center.y + radius * 0.05f)
                    lineTo(center.x - radius * 0.09f, center.y + radius * 0.35f)
                    lineTo(center.x + radius * 0.09f, center.y + radius * 0.35f)
                    close()
                }
                drawPath(stem, color = symColor)
            }
            // BLUE Star (⭐ star shape)
            color.red < 0.4f && color.green < 0.7f && color.blue > 0.8f -> {
                val star = Path()
                val outer = radius * 0.4f
                val inner = radius * 0.16f
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) outer else inner
                    val angle = i * PI_F / 5f - PI_F / 2f
                    val x = center.x + (r * cos(angle))
                    val y = center.y + (r * sin(angle))
                    if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
                }
                star.close()
                drawPath(star, color = symColor)
            }
            // GREEN Leaf (🍃 elegant leaf)
            color.red < 0.4f && color.green > 0.5f && color.blue < 0.4f -> {
                val leaf = Path().apply {
                    moveTo(center.x - radius * 0.32f, center.y + radius * 0.18f)
                    quadraticTo(center.x - radius * 0.08f, center.y - radius * 0.32f, center.x + radius * 0.32f, center.y - radius * 0.32f)
                    quadraticTo(center.x + radius * 0.28f, center.y + radius * 0.08f, center.x - radius * 0.32f, center.y + radius * 0.18f)
                    close()
                }
                drawPath(leaf, color = symColor)
                drawLine(
                    color = color.copy(alpha = 0.5f),
                    start = center - Offset(radius * 0.2f, -radius * 0.1f),
                    end = center + Offset(radius * 0.2f, -radius * 0.2f),
                    strokeWidth = 2.dp.toPx()
                )
            }
            // YELLOW Sun (☀️ radiant core + rays)
            color.red > 0.9f && color.green > 0.8f && color.blue < 0.4f -> {
                drawCircle(symColor, radius = radius * 0.18f, center = center)
                for (i in 0 until 8) {
                    val angle = i * PI_F / 4f
                    val rayCenter = center + Offset((radius * 0.33f * cos(angle)), (radius * 0.33f * sin(angle)))
                    drawCircle(symColor, radius = radius * 0.06f, center = rayCenter)
                }
            }
            // PURPLE Flower (🌸 5-petal design)
            color.red > 0.5f && color.green < 0.3f && color.blue > 0.6f -> {
                for (i in 0 until 5) {
                    val angle = i * 2f * PI_F / 5f - PI_F / 2f
                    val petal = center + Offset((radius * 0.16f * cos(angle)), (radius * 0.16f * sin(angle)))
                    drawCircle(symColor, radius = radius * 0.12f, center = petal)
                }
                drawCircle(Color(0xFFFFF176), radius = radius * 0.08f, center = center)
            }
            // ORANGE Crescent Moon (🌙 curved moon)
            else -> {
                withTransform({
                    translate(center.x, center.y)
                    rotate(-25f)
                }) {
                    val moon = Path().apply {
                        moveTo(0f, -radius * 0.32f)
                        cubicTo(radius * 0.32f, -radius * 0.32f, radius * 0.32f, radius * 0.32f, 0f, radius * 0.32f)
                        cubicTo(radius * 0.11f, radius * 0.2f, radius * 0.11f, -radius * 0.2f, 0f, -radius * 0.32f)
                        close()
                    }
                    drawPath(moon, color = symColor)
                }
            }
        }
    }

    // Top-left shiny glass highlight 3D curved reflection
    drawArc(
        color = Color.White.copy(alpha = 0.55f),
        startAngle = 180f,
        sweepAngle = 90f,
        useCenter = false,
        topLeft = center - Offset(radius * 0.75f, radius * 0.75f),
        size = Size(radius * 1.5f, radius * 1.5f),
        style = Stroke(width = radius * 0.15f, cap = StrokeCap.Round)
    )

    // Bottom-right inner reverse reflection
    drawArc(
        color = Color.White.copy(alpha = 0.16f),
        startAngle = 0f,
        sweepAngle = 90f,
        useCenter = false,
        topLeft = center - Offset(radius * 0.75f, radius * 0.75f),
        size = Size(radius * 1.5f, radius * 1.5f),
        style = Stroke(width = radius * 0.09f, cap = StrokeCap.Round)
    )

    // Extremely glossy white glint point
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = radius * 0.12f,
        center = center - Offset(radius * 0.45f, radius * 0.45f)
    )
}

fun generateInitialGrid(level: Int): Map<GridPos, Bubble> {
    val grid = mutableMapOf<GridPos, Bubble>()
    val rows = minOf(4 + level - 1, 9)
    val colors = BUBBLE_COLORS.shuffled().take(minOf(2 + level, 6))

    for (r in 0 until rows) {
        val cols = if (r % 2 == 0) COLS_EVEN else COLS_ODD
        for (c in 0 until cols) {
            val pos = GridPos(r, c)
            grid[pos] = Bubble(pos, colors.random())
        }
    }
    return grid
}

@Composable
fun StarIndicator(isFilled: Boolean) {
    Text(
        text = if (isFilled) "⭐" else "☆",
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.offset(y = (-1).dp)
    )
}

@Composable
fun PowerupButton(icon: String, label: String, count: Int, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White, Color(0xFFF1F8E9))
                    ),
                    shape = CircleShape
                )
                .border(2.5.dp, Color(0xFF81D4FA), CircleShape)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            // Inner glossy light glow inside button
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.8f), Color.Transparent),
                            center = Offset(24f, 24f),
                            radius = 48f
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(icon, fontSize = 32.sp)
            }
            
            // Floating red count badge
            if (count > 0) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .align(Alignment.BottomEnd)
                        .offset(2.dp, 2.dp)
                        .background(Color(0xFFE53935), shape = CircleShape)
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+$count",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BubbleShooterScreen(level: Int, onNavigateBack: () -> Unit, onLevelUp: () -> Unit) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    var radius by remember { mutableFloatStateOf(0f) }
    var grid by remember { mutableStateOf(generateInitialGrid(level)) }
    var score by remember { mutableIntStateOf(0) }
    var projectile by remember { mutableStateOf<Projectile?>(null) }
    
    // Core state queue of 3 loaded balls in the shooter magazine
    val ballQueue = remember {
        mutableStateListOf<Color>().apply {
            val shuffled = BUBBLE_COLORS.shuffled()
            add(shuffled[0])
            add(shuffled[1])
            add(shuffled.getOrElse(2) { BUBBLE_COLORS.random() })
        }
    }
    
    var currentPowerup by remember { mutableStateOf(PowerupType.NONE) }
    var bombCount by remember { mutableIntStateOf(5) }
    var rainbowCount by remember { mutableIntStateOf(5) }
    var fireballCount by remember { mutableIntStateOf(5) }
    
    // Dynamic real-time aiming coordinate
    var dragOffset by remember { mutableStateOf<Offset?>(null) }

    val isWin = grid.isEmpty()

    // Interactive Frame Loop for driving Projectile animations
    LaunchedEffect(Unit) {
        while (isActive) {
            withFrameNanos { }
            val p = projectile
            if (p == null || radius == 0f) continue
            
            var currentPos = p.pos
            var currentVel = p.velocity

            var nx = currentPos.x + currentVel.x
            var ny = currentPos.y + currentVel.y

            // Reflected boundary bounces
            if (nx <= radius) {
                nx = radius
                currentVel = currentVel.copy(x = -currentVel.x)
            } else if (nx >= size.width - radius) {
                nx = size.width - radius
                currentVel = currentVel.copy(x = -currentVel.x)
            }

            var collided = false
            if (ny <= radius && p.type != PowerupType.FIREBALL) collided = true
            
            if (ny <= -radius * 2 && p.type == PowerupType.FIREBALL) {
                projectile = null
                currentPowerup = PowerupType.NONE
                continue
            }

            if (p.type == PowerupType.FIREBALL) {
                val toRemove = mutableListOf<GridPos>()
                for (b in grid.values) {
                    val c = getBubbleCenter(b.pos.row, b.pos.col, radius)
                    if (hypot(nx - c.x, ny - c.y) < radius * 1.8f) {
                        toRemove.add(b.pos)
                    }
                }
                if (toRemove.isNotEmpty()) {
                    val newGrid = grid.toMutableMap()
                    score += toRemove.size * 15
                    toRemove.forEach { newGrid.remove(it) }
                    val floating = findFloating(newGrid)
                    score += floating.size * 25
                    floating.forEach { newGrid.remove(it) }
                    grid = newGrid
                }
                projectile = p.copy(pos = Offset(nx, ny), velocity = currentVel)
                continue
            }

            if (!collided) {
                for (b in grid.values) {
                    val c = getBubbleCenter(b.pos.row, b.pos.col, radius)
                    if (hypot(nx - c.x, ny - c.y) < radius * 1.8f) {
                        collided = true
                        break
                    }
                }
            }

            if (collided) {
                var gridPos = getGridPos(Offset(nx, ny), radius)
                if (grid.containsKey(gridPos) || gridPos.col < 0 || gridPos.row < 0 || 
                    (gridPos.row % 2 == 0 && gridPos.col >= COLS_EVEN) || 
                    (gridPos.row % 2 != 0 && gridPos.col >= COLS_ODD) ) {
                    val neighbors = getNeighbors(gridPos).filter { it.row >= 0 && it.col >= 0 }.filter { !grid.containsKey(it) }
                    if (neighbors.isNotEmpty()) {
                        gridPos = neighbors.first()
                    } else {
                        gridPos = GridPos(maxOf(0, gridPos.row), maxOf(0, gridPos.col))
                    }
                }

                val newGrid = grid.toMutableMap()
                
                if (p.type == PowerupType.BOMB) {
                    val hitCenter = Offset(nx, ny)
                    val exploded = grid.values.filter { 
                        val c = getBubbleCenter(it.pos.row, it.pos.col, radius)
                        hypot(hitCenter.x - c.x, hitCenter.y - c.y) < radius * 4.2f
                    }
                    score += exploded.size * 15
                    exploded.forEach { newGrid.remove(it.pos) }
                } else if (p.type == PowerupType.RAINBOW) {
                    val hitNeighbors = getNeighbors(gridPos).filter { grid.containsKey(it) }
                    val targetColor = hitNeighbors.firstOrNull()?.let { grid[it]?.color } ?: p.color
                    newGrid[gridPos] = Bubble(gridPos, targetColor)
                    val matches = findMatches(gridPos, targetColor, newGrid)
                    if (matches.size >= 3 || hitNeighbors.isNotEmpty()) {
                        score += matches.size * 10
                        matches.forEach { newGrid.remove(it) }
                    }
                } else {
                    newGrid[gridPos] = Bubble(gridPos, p.color)
                    val matches = findMatches(gridPos, p.color, newGrid)
                    if (matches.size >= 3) {
                        score += matches.size * 10
                        matches.forEach { newGrid.remove(it) }
                    }
                }

                val floating = findFloating(newGrid)
                score += floating.size * 20
                floating.forEach { newGrid.remove(it) }

                grid = newGrid
                projectile = null
                currentPowerup = PowerupType.NONE
                
                // Color tuning: make sure active/queued shooter balls align with Remaining colors in the grid
                val remainingColors = grid.values.map { it.color }.distinct()
                if (remainingColors.isNotEmpty()) {
                    for (i in ballQueue.indices) {
                        if (i < ballQueue.size && !remainingColors.contains(ballQueue[i])) {
                            ballQueue[i] = remainingColors.random()
                        }
                    }
                }
            } else {
                projectile = p.copy(pos = Offset(nx, ny), velocity = currentVel)
            }
        }
    }

    Scaffold { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF4FC3F7), Color(0xFF0288D1))
                    )
                )
        ) {
            // Elegant Semi-Transparent HUD / Dashboard Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .background(Color.White.copy(alpha = 0.12f), shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Settings/Back Icon inside a curved blue button
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(
                            brush = Brush.verticalGradient(listOf(Color(0xFF1E88E5), Color(0xFF1565C0))),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                        )
                        .clickable(onClick = onNavigateBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Smooth Level Progression bar with Stars
                val totalInitial = remember(level) { maxOf(1, grid.size) }
                val currentRemaining = grid.size
                val clearedBubbles = maxOf(0, totalInitial - currentRemaining)
                val starProgressFraction = clearedBubbles.toFloat() / totalInitial.toFloat()

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .height(34.dp)
                        .background(Color.Black.copy(alpha = 0.25f), shape = androidx.compose.foundation.shape.RoundedCornerShape(17.dp))
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(starProgressFraction)
                            .fillMaxHeight(0.75f)
                            .background(
                                brush = Brush.linearGradient(listOf(Color(0xFFFFF176), Color(0xFFF57C00))),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StarIndicator(isFilled = starProgressFraction >= 0.33f)
                        StarIndicator(isFilled = starProgressFraction >= 0.66f)
                        StarIndicator(isFilled = starProgressFraction >= 0.95f)
                    }
                }

                // Dynamic scoreboard panel card
                Column(
                    modifier = Modifier
                        .width(78.dp)
                        .background(
                            brush = Brush.verticalGradient(listOf(Color(0xFF1E88E5), Color(0xFF1565C0))),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
                        )
                        .padding(vertical = 4.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Score", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(score.toString(), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
                }
            }

            // Main Canvas Zone
            Box(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { 
                            size = it 
                            radius = it.width / (COLS_EVEN * 2f)
                        }
                        .pointerInput(isWin) {
                            if (isWin) return@pointerInput
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                val startX = size.width / 2f
                                val startY = size.height - radius * 2f
                                
                                // Tapping near launcher switches/cycles 3 magasin colors
                                val isNearLauncher = down.position.y > size.height - radius * 4.5f && 
                                        down.position.x > startX - radius * 2.5f &&
                                        down.position.x < startX + radius * 6.5f

                                if (isNearLauncher) {
                                    if (ballQueue.size >= 3) {
                                        val temp = ballQueue[0]
                                        ballQueue[0] = ballQueue[1]
                                        ballQueue[1] = ballQueue[2]
                                        ballQueue[2] = temp
                                    }
                                    down.consume()
                                    return@awaitEachGesture
                                }

                                var currentPos = down.position
                                dragOffset = currentPos

                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change != null) {
                                        currentPos = change.position
                                        dragOffset = currentPos
                                        change.consume()
                                    }
                                } while (event.changes.any { it.id == down.id && it.pressed })

                                // Release/Shoot Action
                                if (projectile == null && radius > 0f) {
                                    val dx = currentPos.x - startX
                                    val dy = currentPos.y - startY
                                    val mag = hypot(dx, dy)
                                    
                                    // Bullet is fired if finger released pointing upwards
                                    if (dy < 0 && mag > 20f) {
                                        val speed = size.height / 20f
                                        projectile = Projectile(
                                            pos = Offset(startX, startY),
                                            velocity = Offset((dx / mag) * speed, (dy / mag) * speed),
                                            color = ballQueue[0],
                                            type = currentPowerup
                                        )
                                        
                                        if (currentPowerup == PowerupType.NONE) {
                                            if (ballQueue.isNotEmpty()) {
                                                ballQueue.removeAt(0)
                                                val remainingColors = grid.values.map { it.color }.distinct()
                                                val nextColor = if (remainingColors.isNotEmpty()) remainingColors.random() else BUBBLE_COLORS.random()
                                                ballQueue.add(nextColor)
                                            }
                                        } else {
                                            currentPowerup = PowerupType.NONE
                                        }
                                    }
                                }
                                dragOffset = null
                            }
                        }
                ) {
                    if (radius <= 0f) return@Canvas

                    // 1. Draw grid bubbles
                    grid.values.forEach { b ->
                        val center = getBubbleCenter(b.pos.row, b.pos.col, radius)
                        draw3DBubble(color = b.color, radius = radius, center = center)
                    }

                    // 2. Draw bouncing aiming trajectory arrow and guide dots
                    if (projectile == null) {
                        val startX = size.width / 2f
                        val startY = size.height - radius * 2f
                        
                        val activeDrag = dragOffset
                        // Always point upwards by default, rotate on drag
                        val targetOffset = activeDrag ?: Offset(startX, startY - 200f)
                        val dx = targetOffset.x - startX
                        val dy = targetOffset.y - startY
                        
                        if (dy < 0) {
                            val mag = hypot(dx, dy)
                            if (mag > 10f) {
                                val ux = dx / mag
                                val uy = dy / mag
                                
                                // Base angle rotation
                                val angle = atan2(uy, ux)
                                withTransform({
                                    translate(startX, startY)
                                    rotate(Math.toDegrees(angle.toDouble()).toFloat())
                                }) {
                                    // Gorgeous styled orange aiming chevron arrow
                                    val arrowPath = Path().apply {
                                        moveTo(radius * 1.5f, 0f)
                                        lineTo(radius * 0.9f, -radius * 0.42f)
                                        lineTo(radius * 1.1f, -radius * 0.16f)
                                        lineTo(0f, -radius * 0.16f)
                                        lineTo(0f, radius * 0.16f)
                                        lineTo(radius * 1.1f, radius * 0.16f)
                                        lineTo(radius * 0.9f, radius * 0.42f)
                                        close()
                                    }
                                    drawPath(
                                        path = arrowPath,
                                        brush = Brush.linearGradient(
                                            colors = listOf(Color(0xFFFFB300), Color(0xFFFF3D00)),
                                            start = Offset(0f, 0f),
                                            end = Offset(radius * 1.5f, 0f)
                                        )
                                    )
                                }

                                // Aiming Guidance reflection dots (drawn exclusively when user is actively dragging!)
                                if (activeDrag != null) {
                                    var px = startX
                                    var py = startY
                                    var vx = ux
                                    var vy = uy
                                    var distanceTraveled = 0f
                                    val maxDistance = size.height * 0.75f
                                    val step = radius * 0.85f

                                    while (distanceTraveled < maxDistance && py > radius) {
                                        px += vx * step
                                        py += vy * step
                                        distanceTraveled += step

                                        // Reflection off bounds
                                        if (px <= radius) {
                                            px = radius + (radius - px)
                                            vx = -vx
                                        } else if (px >= size.width - radius) {
                                            px = (size.width - radius) - (px - (size.width - radius))
                                            vx = -vx
                                        }

                                        // Stop guide line if it hits grid elements
                                        var hitGrid = false
                                        for (b in grid.values) {
                                            val c = getBubbleCenter(b.pos.row, b.pos.col, radius)
                                            if (hypot(px - c.x, py - c.y) < radius * 1.6f) {
                                                hitGrid = true
                                                break
                                            }
                                        }
                                        if (hitGrid) break

                                        // Draw small bright circular dashed markers
                                        drawCircle(
                                            color = Color(0xFFFF9100).copy(alpha = (1f - distanceTraveled / maxDistance) * 0.75f),
                                            radius = radius * 0.15f,
                                            center = Offset(px, py)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Draw active projectile flying through the path
                    projectile?.let { p ->
                        draw3DBubble(color = p.color, radius = radius, center = p.pos, powerup = p.type)
                    }

                    // 4. Draw launcher mechanics & 3-ball magazine queue
                    val shooterCenter = Offset(size.width / 2f, size.height - radius * 2f)
                    if (projectile == null && ballQueue.isNotEmpty()) {
                        // Underlay Base Arc shelf
                        drawArc(
                            color = Color(0x33000000),
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = Offset(shooterCenter.x - radius * 1.5f, shooterCenter.y - radius * 1.5f),
                            size = Size(radius * 3f, radius * 3f)
                        )

                        // Draw current active color shooter ball
                        draw3DBubble(
                            color = ballQueue[0],
                            radius = radius * 0.95f,
                            center = shooterCenter,
                            powerup = currentPowerup,
                            isGlow = true
                        )

                        // Draw upcoming 2 magazine colors (2nd and 3rd ball lined up)
                        if (ballQueue.size >= 3) {
                            val secondCenter = shooterCenter + Offset(radius * 2.8f, 0f)
                            draw3DBubble(
                                color = ballQueue[1],
                                radius = radius * 0.7f,
                                center = secondCenter
                            )

                            val thirdCenter = shooterCenter + Offset(radius * 4.6f, -radius * 0.2f)
                            draw3DBubble(
                                color = ballQueue[2],
                                radius = radius * 0.5f,
                                center = thirdCenter
                            )

                            // Connective orbital cyclic rotation lines around the helper magazine
                            val orbitalColor = Color(0xFFD1C4E9).copy(alpha = 0.82f)
                            
                            // Top semi circle arrow
                            drawArc(
                                color = orbitalColor,
                                startAngle = -120f,
                                sweepAngle = 140f,
                                useCenter = false,
                                topLeft = secondCenter - Offset(radius * 1.15f, radius * 1.15f),
                                size = Size(radius * 2.3f, radius * 2.3f),
                                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                            val pointer1 = Path().apply {
                                moveTo(secondCenter.x - radius * 1.15f, secondCenter.y)
                                lineTo(secondCenter.x - radius * 1.4f, secondCenter.y - radius * 0.2f)
                                lineTo(secondCenter.x - radius * 0.9f, secondCenter.y - radius * 0.2f)
                                close()
                            }
                            drawPath(pointer1, color = orbitalColor)

                            // Bottom semi circle arrow
                            drawArc(
                                color = orbitalColor,
                                startAngle = 60f,
                                sweepAngle = 140f,
                                useCenter = false,
                                topLeft = secondCenter - Offset(radius * 1.15f, radius * 1.15f),
                                size = Size(radius * 2.3f, radius * 2.3f),
                                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                            val pointer2 = Path().apply {
                                moveTo(secondCenter.x + radius * 1.15f, secondCenter.y)
                                lineTo(secondCenter.x + radius * 0.9f, secondCenter.y + radius * 0.2f)
                                lineTo(secondCenter.x + radius * 1.4f, secondCenter.y + radius * 0.2f)
                                close()
                            }
                            drawPath(pointer2, color = orbitalColor)
                        }
                    }
                }

                // Win Splash Overlay
                if (isWin) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "You Win! \uD83C\uDF89", 
                            fontSize = 42.sp, 
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF43A047)
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = {
                                onLevelUp()
                                onNavigateBack()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF43A047)),
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(0.8f)
                                .height(64.dp)
                        ) {
                            Text("Next Level", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Beautiful Frosted Gelatin Powerup Drawer Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .background(Color.White.copy(alpha = 0.22f), shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
                    .border(1.5.dp, Color.White.copy(alpha = 0.5f), shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
                    .padding(vertical = 14.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PowerupButton(icon = "💣", label = "Bomb", count = bombCount) {
                    if (bombCount > 0 && projectile == null) {
                        currentPowerup = PowerupType.BOMB
                        bombCount--
                    }
                }
                PowerupButton(icon = "🔄", label = "Switch", count = 3) {
                    // Manually cycle the 3 queue colors when Switch is selected
                    if (ballQueue.size >= 3) {
                        val temp = ballQueue[0]
                        ballQueue[0] = ballQueue[1]
                        ballQueue[1] = ballQueue[2]
                        ballQueue[2] = temp
                    }
                }
                PowerupButton(icon = "🔥", label = "Fire", count = fireballCount) {
                    if (fireballCount > 0 && projectile == null) {
                        currentPowerup = PowerupType.FIREBALL
                        fireballCount--
                    }
                }
            }
        }
    }
}
