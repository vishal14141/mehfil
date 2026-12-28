package com.mehfil.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mehfil.app.domain.model.AddaCard

val RibbonShape = GenericShape { size, _ ->
    val cut = size.height * 0.42f
    moveTo(cut, 0f)
    lineTo(size.width - cut, 0f)
    lineTo(size.width, size.height / 2f)
    lineTo(size.width - cut, size.height)
    lineTo(cut, size.height)
    lineTo(0f, size.height / 2f)
    close()
}

fun xpForLevel(level: Int): Int {
    val table = intArrayOf(0, 0, 100, 250, 500, 900, 1400, 2100, 3000, 4200, 5800)
    if (level <= 10) return table.getOrElse(level) { 0 }
    return 5800 + (level - 10) * 2000
}

fun levelProgress(level: Int, xp: Int): Pair<Int, Int> {
    val start = xpForLevel(level)
    val end = xpForLevel(level + 1).coerceAtLeast(start + 1)
    return (xp - start).coerceAtLeast(0) to (end - start)
}

@Composable
fun MehfilBackground(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(MehfilGradient)) {
        PatternWash()
        content()
    }
}

@Composable
fun PatternWash(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val step = 46.dp.toPx()
        var y = 0f
        while (y < size.height) {
            var x = 0f
            while (x < size.width) {
                drawCircle(Color.White.copy(alpha = 0.035f), radius = 10.dp.toPx(), center = Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

@Composable
fun RoomBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF7EC8FF), Color(0xFF3D8CFF), Color(0xFF1E5AD6))))
        drawCircle(Color(0xFFFFF3C4).copy(alpha = 0.85f), radius = size.minDimension * 0.16f, center = Offset(size.width * 0.78f, size.height * 0.18f))
        val hill = Path().apply {
            moveTo(0f, size.height * 0.62f)
            quadraticTo(size.width * 0.25f, size.height * 0.52f, size.width * 0.5f, size.height * 0.64f)
            quadraticTo(size.width * 0.78f, size.height * 0.74f, size.width, size.height * 0.58f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(hill, Color(0xFF2F9A45))
        drawRect(Color(0xFF247A38), topLeft = Offset(0f, size.height * 0.78f), size = Size(size.width, size.height * 0.22f))
        val road = Path().apply {
            moveTo(size.width * 0.42f, size.height * 0.66f)
            lineTo(size.width * 0.58f, size.height * 0.66f)
            lineTo(size.width * 0.72f, size.height)
            lineTo(size.width * 0.28f, size.height)
            close()
        }
        drawPath(road, Color(0xFFC9A36A))
        drawPath(road, Color(0xFF8C6A3E), style = Stroke(width = 3.dp.toPx()))
    }
}

@Composable
fun ProfileCover(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(210.dp)) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF163A8A), Color(0xFF0B215C), Color(0xFF07163F))))
        drawCircle(Color(0xFFFFE7A3).copy(alpha = 0.9f), radius = 18.dp.toPx(), center = Offset(size.width * 0.82f, size.height * 0.22f))
        val roof = Path().apply {
            moveTo(size.width * 0.08f, size.height * 0.72f)
            lineTo(size.width * 0.22f, size.height * 0.48f)
            lineTo(size.width * 0.36f, size.height * 0.72f)
            close()
        }
        drawPath(roof, Color(0xFF8B3A2A))
        drawRect(Color(0xFF5C2A22), topLeft = Offset(size.width * 0.12f, size.height * 0.72f), size = Size(size.width * 0.2f, size.height * 0.22f))
        drawRect(Color(0xFFFFC14D), topLeft = Offset(size.width * 0.18f, size.height * 0.78f), size = Size(10.dp.toPx(), 12.dp.toPx()))
        fun tree(x: Float) {
            val path = Path().apply {
                moveTo(x, size.height * 0.42f)
                lineTo(x + 22.dp.toPx(), size.height * 0.78f)
                lineTo(x - 22.dp.toPx(), size.height * 0.78f)
                close()
            }
            drawPath(path, Color(0xFF1E6B45))
        }
        tree(size.width * 0.55f)
        tree(size.width * 0.7f)
        tree(size.width * 0.9f)
    }
}

@Composable
fun RibbonTitle(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RibbonShape)
            .background(Brush.horizontalGradient(listOf(Color(0xFFFF8A00), Color(0xFFFFC14D), Color(0xFFFF8A00))))
            .border(2.dp, Color(0xFFFFE08A), RibbonShape)
            .padding(horizontal = 28.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text.uppercase(), color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
    }
}

@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)? = null, onClose: (() -> Unit)? = null) {
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        RibbonTitle(title)
        if (onBack != null) {
            RoundIconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF5A3200))
            }
        }
        if (onClose != null) {
            Box(
                Modifier.align(Alignment.CenterEnd).size(34.dp).clip(CircleShape).background(Color(0xFFE23B3B)).clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White) }
        }
    }
}

@Composable
fun AppTopBar(title: String, onBack: (() -> Unit)? = null) {
    ScreenHeader(title, onBack = onBack)
}

@Composable
fun RoundIconButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.size(40.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(Color(0xFFFFD27A), Color(0xFFFF9A1F)))).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
fun CurrencyBar(diamonds: Int, coins: Int, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CurrencyPill("◆", diamonds.toString(), Color(0xFF7ED0FF), Modifier.weight(1f))
        CurrencyPill("●", coins.toString(), Color(0xFFFFC14D), Modifier.weight(1f))
    }
}

@Composable
private fun CurrencyPill(mark: String, value: String, markColor: Color, modifier: Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFF071E66)).border(1.dp, Color(0xFF3D6FE0), RoundedCornerShape(20.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(mark, color = markColor, fontWeight = FontWeight.Black)
        Text(value, color = SoftWhite, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(horizontal = 8.dp), maxLines = 1)
        Box(Modifier.size(22.dp).clip(CircleShape).background(EquipGreen), contentAlignment = Alignment.Center) {
            Text("+", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
        }
    }
}

@Composable
fun GoldButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.White),
    ) { Text(text, fontWeight = FontWeight.Bold) }
}

@Composable
fun GreenButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = EquipGreen, contentColor = Color.White, disabledContainerColor = Color(0xFF1E7A38)),
    ) { Text(text, fontWeight = FontWeight.Bold) }
}

@Composable
fun PremiumCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(CardNavy)
            .border(2.dp, Color(0xFF6EA8FF), RoundedCornerShape(18.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(14.dp),
    ) { content() }
}

@Composable
fun SectionBanner(text: String) {
    Box(
        Modifier
            .padding(top = 14.dp, bottom = 8.dp)
            .clip(RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFFFF8A00), Color(0xFFFFC14D))))
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) { Text(text, color = Color.White, fontWeight = FontWeight.Black) }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF123A9A))
            .border(1.dp, Color(0xFF4D86FF), RoundedCornerShape(16.dp))
            .padding(10.dp),
    ) { content() }
}

@Composable
fun ShopRow(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF3D86FF), Color(0xFF1B4ED6))))
            .border(2.dp, Color(0xFF8FBEFF), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title.uppercase(), color = Color(0xFFFFE08A), fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        Text(subtitle.uppercase(), color = SoftWhite, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

@Composable
fun BackpackCard(
    title: String,
    preview: String,
    action: String,
    locked: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1B4ED6))
            .border(2.dp, Color(0xFF8FBEFF), RoundedCornerShape(16.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.fillMaxWidth().height(78.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF2F74E8)),
            contentAlignment = Alignment.Center,
        ) {
            Text(preview, color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp, textAlign = TextAlign.Center)
        }
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(8.dp))
        when {
            locked -> Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF102868)).padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) { Text(action, color = Color(0xFFFFE08A), fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            selected -> Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF102868)).padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Selected", color = Color.White, fontWeight = FontWeight.Bold) }
            else -> GreenButton(action, Modifier.fillMaxWidth(), onClick = onClick)
        }
    }
}

@Composable
fun Avatar(url: String?, name: String, size: Int = 44) {
    if (!url.isNullOrBlank()) {
        AsyncImage(model = url, contentDescription = name, modifier = Modifier.size(size.dp).clip(CircleShape))
    } else {
        Box(
            Modifier.size(size.dp).clip(CircleShape).background(BlueGradient),
            contentAlignment = Alignment.Center,
        ) { Text(name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold) }
    }
}

@Composable
fun HexBadge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier.size(54.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF102868)).border(2.dp, Orange, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) { Text(text.take(1).uppercase(), color = Color(0xFFFFE08A), fontWeight = FontWeight.Black, fontSize = 22.sp) }
}

@Composable
fun AddaCardView(card: AddaCard, onClick: () -> Unit) {
    PremiumCard(Modifier.fillMaxWidth().padding(vertical = 6.dp), onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HexBadge(card.name)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(card.name, style = MaterialTheme.typography.titleLarge, color = Color(0xFFFFE08A))
                Text("ID ${card.addaId}  ·  ${card.ownerName}", color = Muted, style = MaterialTheme.typography.bodyMedium)
                Text("${card.memberCount}/${card.capacity}  ·  Lv ${card.level}  ·  ${if (card.isPrivate) "Private" else "Public"}", color = ElectricBlue)
                Text(card.topics.joinToString("  "), color = Gold, style = MaterialTheme.typography.bodyMedium)
            }
            if (card.trending) Text("HOT", color = Danger, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun EmptyState(title: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(body, color = Muted, textAlign = TextAlign.Center)
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, color = Danger)
        Spacer(Modifier.height(12.dp))
        GoldButton("Retry", onClick = onRetry)
    }
}

@Composable
fun LoadingState() {
    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Orange)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, color = Color(0xFFFFE08A), modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) Orange else Color(0xFF2F74E8))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) { Text(text, color = Color.White, fontWeight = FontWeight.Bold) }
}

@Composable
fun StatPill(label: String, value: String) {
    Column(
        Modifier.clip(RoundedCornerShape(16.dp)).background(CardNavy).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = Gold, fontWeight = FontWeight.Bold)
        Text(label, color = Muted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun RowSpace(content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        content()
    }
}

@Composable
fun SquareAction(label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 4.dp)) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF1E5BFF)).border(1.dp, Color(0xFF9CC4FF), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) { Text(label.take(1), color = Color.White, fontWeight = FontWeight.Black) }
        Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}
