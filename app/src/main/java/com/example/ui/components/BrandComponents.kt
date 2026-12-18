package com.example.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CelebrationGold
import com.example.ui.theme.CelebrationScriptStyle
import com.example.ui.theme.DeepNavyBanner
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.RoyalCobalt
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SoftGoldGlow
import com.example.ui.theme.TileBlueBottom
import com.example.ui.theme.TileBlueTop
import com.example.ui.theme.TileGoldBottom
import com.example.ui.theme.TileGoldTop
import com.example.ui.theme.TileGreenBottom
import com.example.ui.theme.TileGreenTop
import com.example.ui.theme.TileVioletBottom
import com.example.ui.theme.TileVioletTop
import com.example.ui.theme.WarmAmberGold

/**
 * Custom vector logo mark inspired by the reference poster:
 * rounded cobalt-navy calendar + golden gift box + clock badge + golden ribbon swoosh.
 */
@Composable
fun BrandBirthdayLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 68.dp,
) {
    val isDark = LocalAppDarkTheme.current
    val calColor = if (isDark) Color(0xFF4F8DFD) else RoyalCobalt
    val navyStroke = if (isDark) Color(0xFF0A1B47) else RoyalNavy

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Golden sweeping ribbon underneath
        val swooshPath = Path().apply {
            moveTo(w * 0.04f, h * 0.62f)
            cubicTo(
                w * 0.08f, h * 0.94f,
                w * 0.56f, h * 0.98f,
                w * 0.88f, h * 0.84f
            )
            cubicTo(
                w * 0.56f, h * 0.90f,
                w * 0.16f, h * 0.84f,
                w * 0.09f, h * 0.58f
            )
            close()
        }
        drawPath(
            path = swooshPath,
            brush = Brush.horizontalGradient(listOf(CelebrationGold, WarmAmberGold))
        )

        // Tilted Calendar Body
        rotate(degrees = -7f, pivot = Offset(w * 0.46f, h * 0.45f)) {
            val calLeft = w * 0.16f
            val calTop = h * 0.16f
            val calW = w * 0.60f
            val calH = h * 0.56f

            // Calendar outer blue rounded rect
            drawRoundRect(
                color = calColor,
                topLeft = Offset(calLeft, calTop),
                size = Size(calW, calH),
                cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
            )
            // White inner calendar page
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(calLeft + w * 0.06f, calTop + h * 0.14f),
                size = Size(calW - w * 0.12f, calH - h * 0.20f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            // Top spiral rings
            listOf(0.28f, 0.46f, 0.64f).forEach { rx ->
                drawLine(
                    color = calColor,
                    start = Offset(w * rx, calTop - h * 0.06f),
                    end = Offset(w * rx, calTop + h * 0.06f),
                    strokeWidth = w * 0.055f,
                    cap = StrokeCap.Round
                )
            }

            // Golden Gift Box inside calendar
            val giftLeft = calLeft + w * 0.14f
            val giftTop = calTop + h * 0.22f
            val giftW = w * 0.32f
            val giftH = h * 0.24f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(WarmAmberGold, Color(0xFFD97706))),
                topLeft = Offset(giftLeft, giftTop),
                size = Size(giftW, giftH),
                cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
            )
            // Gift ribbon vertical + horizontal
            drawLine(
                color = Color.White.copy(alpha = 0.92f),
                start = Offset(giftLeft + giftW / 2f, giftTop),
                end = Offset(giftLeft + giftW / 2f, giftTop + giftH),
                strokeWidth = w * 0.035f
            )
            drawLine(
                color = Color.White.copy(alpha = 0.92f),
                start = Offset(giftLeft, giftTop + giftH * 0.36f),
                end = Offset(giftLeft + giftW, giftTop + giftH * 0.36f),
                strokeWidth = w * 0.03f
            )
            // Gift bow loops
            drawCircle(
                color = calColor,
                radius = w * 0.035f,
                center = Offset(giftLeft + giftW * 0.38f, giftTop - h * 0.025f),
                style = Stroke(width = w * 0.022f)
            )
            drawCircle(
                color = calColor,
                radius = w * 0.035f,
                center = Offset(giftLeft + giftW * 0.62f, giftTop - h * 0.025f),
                style = Stroke(width = w * 0.022f)
            )
        }

        // Clock Badge in bottom-right corner
        val clockCenter = Offset(w * 0.72f, h * 0.64f)
        val clockRadius = w * 0.17f
        drawCircle(
            color = Color.White,
            radius = clockRadius,
            center = clockCenter
        )
        drawCircle(
            color = navyStroke,
            radius = clockRadius,
            center = clockCenter,
            style = Stroke(width = w * 0.042f)
        )
        // Clock hands
        drawLine(
            color = navyStroke,
            start = clockCenter,
            end = Offset(clockCenter.x, clockCenter.y - clockRadius * 0.56f),
            strokeWidth = w * 0.035f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = navyStroke,
            start = clockCenter,
            end = Offset(clockCenter.x + clockRadius * 0.48f, clockCenter.y + clockRadius * 0.16f),
            strokeWidth = w * 0.035f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Two-tone brand header matching "Gestion d'Anniversaire" + golden swoosh & italic tagline.
 */
@Composable
fun BrandPosterHeader(
    modifier: Modifier = Modifier,
    titlePrimary: String = "Anniv",
    titleGold: String = "Équipe",
    tagline: String = "Ne ratez plus aucun anniversaire !",
) {
    val isDark = LocalAppDarkTheme.current
    val primaryInk = if (isDark) Color.White else RoyalNavy
    val goldInk = if (isDark) WarmAmberGold else CelebrationGold

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BrandBirthdayLogoMark(size = 66.dp)
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = titlePrimary,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = primaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = titleGold,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = goldInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Golden tapered rule
            Canvas(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .height(4.dp)
            ) {
                val p = Path().apply {
                    moveTo(0f, size.height / 2f)
                    quadraticTo(size.width * 0.5f, 0f, size.width, size.height / 2f)
                    quadraticTo(size.width * 0.5f, size.height, 0f, size.height / 2f)
                    close()
                }
                drawPath(
                    path = p,
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            CelebrationGold,
                            WarmAmberGold,
                            Color.Transparent
                        )
                    )
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tagline,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.SemiBold
                ),
                color = primaryInk.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Festive Royal Navy & Gold Celebration Banner inspired by the poster's central composition
 * (cobalt & gold balloons, gift boxes with golden bows, cursive motto, and company summary).
 */
@Composable
fun FestiveCelebrationHeroCard(
    companyName: String,
    activeAgentCount: Int,
    imposedAmount: String,
    reminderDays: Int,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalAppDarkTheme.current
    val surfaceBg = if (isDark) Color(0xFF0E1F4A) else Color(0xFFFFFCF6)
    val accentNavy = if (isDark) Color(0xFFEAF1FF) else RoyalNavy

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        color = surfaceBg
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .background(
                        Brush.linearGradient(
                            colors = if (isDark) {
                                listOf(Color(0xFF0B1C47), Color(0xFF132D6B), Color(0xFF1E2952))
                            } else {
                                listOf(Color(0xFFEEF4FF), Color(0xFFFFF8E7), Color(0xFFFFF1CF))
                            }
                        )
                    )
            ) {
                // Vector balloons, sparkles & gift boxes background
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Soft warm golden glow behind center
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                WarmAmberGold.copy(alpha = if (isDark) 0.22f else 0.34f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.55f, h * 0.45f),
                            radius = w * 0.42f
                        ),
                        center = Offset(w * 0.55f, h * 0.45f),
                        radius = w * 0.42f
                    )

                    // Left cluster of Royal Blue & Gold Balloons
                    fun drawBalloon(cx: Float, cy: Float, rx: Float, ry: Float, c1: Color, c2: Color) {
                        drawLine(
                            color = Color.Gray.copy(alpha = 0.4f),
                            start = Offset(cx, cy + ry),
                            end = Offset(cx + rx * 0.2f, h * 0.98f),
                            strokeWidth = 2.5f
                        )
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(c1, c2),
                                center = Offset(cx - rx * 0.28f, cy - ry * 0.28f),
                                radius = ry * 1.4f
                            ),
                            topLeft = Offset(cx - rx, cy - ry),
                            size = Size(rx * 2f, ry * 2f)
                        )
                        // Highlight
                        drawOval(
                            color = Color.White.copy(alpha = 0.38f),
                            topLeft = Offset(cx - rx * 0.55f, cy - ry * 0.55f),
                            size = Size(rx * 0.35f, ry * 0.48f)
                        )
                    }

                    drawBalloon(w * 0.08f, h * 0.25f, 22.dp.toPx(), 27.dp.toPx(), Color(0xFFFFDE6A), Color(0xFFD97706))
                    drawBalloon(w * 0.16f, h * 0.18f, 26.dp.toPx(), 31.dp.toPx(), Color(0xFF4C9BFF), RoyalCobalt)
                    drawBalloon(w * 0.06f, h * 0.52f, 20.dp.toPx(), 24.dp.toPx(), Color(0xFF3B82F6), RoyalNavy)

                    // Right side: Blue Gift Box with Golden Ribbon
                    val boxW = 54.dp.toPx()
                    val boxH = 44.dp.toPx()
                    val boxX = w - boxW - 18.dp.toPx()
                    val boxY = h - boxH - 12.dp.toPx()
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF1D6FE8), RoyalNavy)),
                        topLeft = Offset(boxX, boxY),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                    // Lid
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF3B82F6), RoyalCobalt)),
                        topLeft = Offset(boxX - 4.dp.toPx(), boxY - 8.dp.toPx()),
                        size = Size(boxW + 8.dp.toPx(), 13.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    // Golden ribbon
                    drawRect(
                        color = WarmAmberGold,
                        topLeft = Offset(boxX + boxW * 0.41f, boxY - 8.dp.toPx()),
                        size = Size(boxW * 0.18f, boxH + 8.dp.toPx())
                    )
                    // Golden bow loops
                    drawCircle(
                        color = WarmAmberGold,
                        radius = 7.dp.toPx(),
                        center = Offset(boxX + boxW * 0.36f, boxY - 12.dp.toPx()),
                        style = Stroke(width = 3.5.dp.toPx())
                    )
                    drawCircle(
                        color = WarmAmberGold,
                        radius = 7.dp.toPx(),
                        center = Offset(boxX + boxW * 0.64f, boxY - 12.dp.toPx()),
                        style = Stroke(width = 3.5.dp.toPx())
                    )

                    // Small White Gift Box with Gold Bow
                    val sW = 36.dp.toPx()
                    val sH = 28.dp.toPx()
                    val sX = boxX - sW - 10.dp.toPx()
                    val sY = h - sH - 10.dp.toPx()
                    drawRoundRect(
                        color = if (isDark) Color(0xFFEAF1FF) else Color.White,
                        topLeft = Offset(sX, sY),
                        size = Size(sW, sH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawRect(
                        color = CelebrationGold,
                        topLeft = Offset(sX + sW * 0.40f, sY),
                        size = Size(sW * 0.20f, sH)
                    )
                    drawCircle(
                        color = CelebrationGold,
                        radius = 4.5.dp.toPx(),
                        center = Offset(sX + sW * 0.38f, sY - 3.dp.toPx()),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    drawCircle(
                        color = CelebrationGold,
                        radius = 4.5.dp.toPx(),
                        center = Offset(sX + sW * 0.62f, sY - 3.dp.toPx()),
                        style = Stroke(width = 2.5.dp.toPx())
                    )

                    // Subtle golden confetti dots
                    listOf(
                        Offset(w * 0.34f, h * 0.16f) to 3.dp.toPx(),
                        Offset(w * 0.68f, h * 0.20f) to 2.5.dp.toPx(),
                        Offset(w * 0.85f, h * 0.24f) to 3.5.dp.toPx(),
                        Offset(w * 0.48f, h * 0.82f) to 2.5.dp.toPx(),
                    ).forEach { (pt, r) ->
                        drawCircle(color = CelebrationGold.copy(alpha = 0.65f), radius = r, center = pt)
                    }
                }

                // Foreground text & cursive celebration quote
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Célébrons les moments",
                                style = CelebrationScriptStyle.copy(fontSize = 20.sp),
                                color = accentNavy,
                                textAlign = TextAlign.End
                            )
                            Text(
                                text = "précieux de la vie !",
                                style = CelebrationScriptStyle.copy(fontSize = 20.sp),
                                color = accentNavy,
                                textAlign = TextAlign.End
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(0.68f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Surface(
                            color = if (isDark) Color(0xFF1A367A) else RoyalNavy,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = companyName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "$activeAgentCount agent(s) actif(s) • Cotisation $imposedAmount à J-$reminderDays",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = accentNavy,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom Navy + Gold ribbon strip inside the hero card
            NavyGoldWaveBanner(
                message = "Cotisations automatiques $reminderDays jours avant chaque fête"
            )
        }
    }
}

/**
 * The 4 colorful rounded quick-action tiles from the reference image:
 * 1. Blue: Mes Anniversaires
 * 2. Gold: Ajouter un Anniversaire
 * 3. Violet: Mes Notifications
 * 4. Green: Paramètres
 */
@Composable
fun ReferenceQuickActionTilesRow(
    onOpenBirthdays: () -> Unit,
    onAddBirthday: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        QuickActionTile(
            label = "Mes\nAnniversaires",
            icon = Icons.AutoMirrored.Filled.EventNote,
            topColor = TileBlueTop,
            bottomColor = TileBlueBottom,
            onClick = onOpenBirthdays,
            modifier = Modifier
                .weight(1f)
                .testTag("tile_birthdays")
        )
        QuickActionTile(
            label = "Ajouter un\nAnniversaire",
            icon = Icons.Filled.AddCircleOutline,
            topColor = TileGoldTop,
            bottomColor = TileGoldBottom,
            onClick = onAddBirthday,
            modifier = Modifier
                .weight(1f)
                .testTag("tile_add_birthday")
        )
        QuickActionTile(
            label = "Mes\nNotifications",
            icon = Icons.Filled.NotificationsActive,
            topColor = TileVioletTop,
            bottomColor = TileVioletBottom,
            onClick = onOpenNotifications,
            modifier = Modifier
                .weight(1f)
                .testTag("tile_notifications")
        )
        QuickActionTile(
            label = "Paramètres",
            icon = Icons.Filled.Settings,
            topColor = TileGreenTop,
            bottomColor = TileGreenBottom,
            onClick = onOpenSettings,
            modifier = Modifier
                .weight(1f)
                .testTag("tile_settings")
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    topColor: Color,
    bottomColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .height(98.dp)
            .shadow(4.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .border(1.dp, Color.White.copy(alpha = 0.28f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label.replace("\n", " "),
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    lineHeight = 13.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Deep Royal Navy & Gold sweeping wave ribbon inspired by the bottom banner of the reference design.
 */
@Composable
fun NavyGoldWaveBanner(
    message: String = "Profitez pleinement de la vie !",
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(DeepNavyBanner),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Sweeping gold crest along top edge
            val goldRibbon = Path().apply {
                moveTo(0f, 0f)
                cubicTo(w * 0.28f, h * 0.34f, w * 0.68f, -h * 0.14f, w, h * 0.18f)
                lineTo(w, 0f)
                close()
            }
            drawPath(
                path = goldRibbon,
                brush = Brush.horizontalGradient(listOf(WarmAmberGold, CelebrationGold, SoftGoldGlow))
            )

            // Subtle golden heart outline on the right
            val hx = w - 28.dp.toPx()
            val hy = h * 0.56f
            val s = 7.dp.toPx()
            val heartPath = Path().apply {
                moveTo(hx, hy + s * 0.7f)
                cubicTo(hx - s * 1.4f, hy - s * 0.2f, hx - s * 0.8f, hy - s * 1.2f, hx, hy - s * 0.45f)
                cubicTo(hx + s * 0.8f, hy - s * 1.2f, hx + s * 1.4f, hy - s * 0.2f, hx, hy + s * 0.7f)
            }
            drawPath(
                path = heartPath,
                color = WarmAmberGold,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        Text(
            text = message,
            style = CelebrationScriptStyle.copy(
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 16.dp, end = 48.dp, top = 4.dp)
        )
    }
}

/**
 * Vector celebration illustration for empty states (Royal Blue & Golden gifts, balloons, sparkles),
 * ensuring visual harmony without mismatched raster illustrations.
 */
@Composable
fun EmptyCelebrationIllustration(
    modifier: Modifier = Modifier,
) {
    val isDark = LocalAppDarkTheme.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(152.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(
                Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF0E214F), Color(0xFF152C66))
                    } else {
                        listOf(Color(0xFFEAF1FF), Color(0xFFFFF5DB))
                    }
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft center circle glow
            drawCircle(
                color = if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.85f),
                radius = h * 0.42f,
                center = Offset(w * 0.5f, h * 0.52f)
            )

            // Left gold balloon
            drawLine(
                color = RoyalOutlineDot(isDark),
                start = Offset(w * 0.28f, h * 0.44f),
                end = Offset(w * 0.34f, h * 0.82f),
                strokeWidth = 2.dp.toPx()
            )
            drawOval(
                brush = Brush.radialGradient(listOf(Color(0xFFFFE066), Color(0xFFD97706))),
                topLeft = Offset(w * 0.22f, h * 0.16f),
                size = Size(34.dp.toPx(), 42.dp.toPx())
            )

            // Right cobalt balloon
            drawLine(
                color = RoyalOutlineDot(isDark),
                start = Offset(w * 0.72f, h * 0.42f),
                end = Offset(w * 0.66f, h * 0.82f),
                strokeWidth = 2.dp.toPx()
            )
            drawOval(
                brush = Brush.radialGradient(listOf(Color(0xFF60A5FA), RoyalCobalt)),
                topLeft = Offset(w * 0.67f, h * 0.14f),
                size = Size(36.dp.toPx(), 44.dp.toPx())
            )

            // Central gift box
            val boxW = 72.dp.toPx()
            val boxH = 52.dp.toPx()
            val bx = (w - boxW) / 2f
            val by = h * 0.44f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(RoyalCobalt, RoyalNavy)),
                topLeft = Offset(bx, by),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF2563EB),
                topLeft = Offset(bx - 5.dp.toPx(), by - 10.dp.toPx()),
                size = Size(boxW + 10.dp.toPx(), 15.dp.toPx()),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
            drawRect(
                color = WarmAmberGold,
                topLeft = Offset(bx + boxW * 0.42f, by - 10.dp.toPx()),
                size = Size(boxW * 0.16f, boxH + 10.dp.toPx())
            )
            drawCircle(
                color = WarmAmberGold,
                radius = 8.dp.toPx(),
                center = Offset(bx + boxW * 0.36f, by - 15.dp.toPx()),
                style = Stroke(width = 3.5.dp.toPx())
            )
            drawCircle(
                color = WarmAmberGold,
                radius = 8.dp.toPx(),
                center = Offset(bx + boxW * 0.64f, by - 15.dp.toPx()),
                style = Stroke(width = 3.5.dp.toPx())
            )

            // Golden sparkles
            listOf(
                Offset(w * 0.40f, h * 0.22f),
                Offset(w * 0.60f, h * 0.24f),
                Offset(w * 0.16f, h * 0.72f),
                Offset(w * 0.84f, h * 0.70f),
            ).forEach { center ->
                drawCircle(color = WarmAmberGold, radius = 3.dp.toPx(), center = center)
            }
        }
    }
}

private fun RoyalOutlineDot(isDark: Boolean): Color =
    if (isDark) Color.White.copy(alpha = 0.35f) else RoyalNavy.copy(alpha = 0.30f)
