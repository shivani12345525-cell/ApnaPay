package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.TransactionEntity
import com.example.data.formatRupees
import com.example.ui.theme.CreditGreen
import com.example.ui.theme.CreditGreenContainer
import com.example.ui.theme.DebitRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SaffronGold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val AvatarPalette = listOf(
    Color(0xFF00897B),
    Color(0xFF1E40AF),
    Color(0xFFD97706),
    Color(0xFF7C3AED),
    Color(0xFFDB2777),
    Color(0xFF0284C7)
)

@Composable
fun ContactAvatar(
    name: String,
    colorIndex: Int,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val bgColor = AvatarPalette[colorIndex.mod(AvatarPalette.size)]
    val initials = remember(name) {
        name.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "A" }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = bgColor
        )
    }
}

fun categoryIcon(category: String, type: String): ImageVector {
    return when (category) {
        "QR Pay" -> Icons.Rounded.QrCodeScanner
        "Mobile" -> Icons.Rounded.PhoneAndroid
        "Electricity" -> Icons.Rounded.Bolt
        "DTH" -> Icons.Rounded.Tv
        "Broadband" -> Icons.Rounded.Router
        "Add Money" -> Icons.Rounded.AccountBalance
        "Cashback" -> Icons.Rounded.CardGiftcard
        else -> if (type == "CREDIT" || type == "TOPUP") {
            Icons.AutoMirrored.Rounded.CallReceived
        } else {
            Icons.AutoMirrored.Rounded.CallMade
        }
    }
}

@Composable
fun TransactionRow(
    transaction: TransactionEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPositive = transaction.type == "CREDIT" || transaction.type == "TOPUP"
    val amountColor = if (isPositive) CreditGreen else MaterialTheme.colorScheme.onSurface
    val amountPrefix = if (isPositive) "+" else "-"
    val icon = categoryIcon(transaction.category, transaction.type)
    val iconTint = when {
        transaction.category == "Cashback" -> SaffronGold
        isPositive -> CreditGreen
        else -> MaterialTheme.colorScheme.primary
    }
    val iconBg = when {
        transaction.category == "Cashback" -> SaffronGold.copy(alpha = 0.14f)
        isPositive -> CreditGreenContainer.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    val formattedTime = remember(transaction.timestampMillis) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
            .format(Date(transaction.timestampMillis))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("tx_row_${transaction.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = transaction.category,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = transaction.counterpartyName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${transaction.category} • $formattedTime",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$amountPrefix${formatRupees(transaction.amountPaise)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )
                Text(
                    text = transaction.status,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (transaction.status == "SUCCESS") CreditGreen else DebitRed
                )
            }
        }
    }
}

@Composable
fun QrCodeMatrix(
    payload: String,
    modifier: Modifier = Modifier,
    darkColor: Color = NavyDeep,
    accentColor: Color = EmeraldPrimary
) {
    val grid = remember(payload) {
        val size = 21
        val matrix = Array(size) { BooleanArray(size) }
        fun markFinder(topRow: Int, leftCol: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val isBorder = r == 0 || r == 6 || c == 0 || c == 6
                    val isCenter = r in 2..4 && c in 2..4
                    matrix[topRow + r][leftCol + c] = isBorder || isCenter
                }
            }
        }
        markFinder(0, 0)
        markFinder(0, size - 7)
        markFinder(size - 7, 0)

        var seed = payload.hashCode().toLong() and 0xFFFFFFFFL
        if (seed == 0L) seed = 0x5F3759DFL
        for (r in 0 until size) {
            for (c in 0 until size) {
                val inTopLeft = r < 8 && c < 8
                val inTopRight = r < 8 && c >= size - 8
                val inBottomLeft = r >= size - 8 && c < 8
                if (!inTopLeft && !inTopRight && !inBottomLeft) {
                    seed = (seed * 6364136223846793005L + 1442695040888963407L)
                    matrix[r][c] = ((seed ushr 30) and 1L) == 1L
                }
            }
        }
        matrix
    }

    Canvas(modifier = modifier) {
        val count = grid.size
        val cellSize = size.minDimension / count
        val xOffset = (size.width - cellSize * count) / 2f
        val yOffset = (size.height - cellSize * count) / 2f

        for (r in 0 until count) {
            for (c in 0 until count) {
                if (grid[r][c]) {
                    val isCenterDot = r in 9..11 && c in 9..11
                    drawRoundRect(
                        color = if (isCenterDot) accentColor else darkColor,
                        topLeft = Offset(xOffset + c * cellSize, yOffset + r * cellSize),
                        size = Size(cellSize * 0.88f, cellSize * 0.88f),
                        cornerRadius = CornerRadius(cellSize * 0.2f, cellSize * 0.2f)
                    )
                }
            }
        }
    }
}
