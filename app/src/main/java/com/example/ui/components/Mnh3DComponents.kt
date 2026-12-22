package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.HospitalSettings
import com.example.model.PatientRecord
import com.example.model.PatientStatus
import com.example.model.SyncStatus
import com.example.ui.theme.LocalMnhColors
import com.example.util.PdfAndShareHelper

@Composable
fun Mnh3DGreenPlusLogo(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(10.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x550284C7), spotColor = Color(0x881D4ED8))
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFEFF6FF), Color(0xFFDBEAFE))
                )
            )
            .border(1.5.dp, Color(0xFF60A5FA), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.17f)) {
            val w = this.size.width
            val h = this.size.height
            val arm = w * 0.34f
            val offsetX = (w - arm) / 2f
            val offsetY = (h - arm) / 2f
            val radius = CornerRadius(arm * 0.25f, arm * 0.25f)

            // 3D Bottom extrusion shadow
            val depth = w * 0.08f
            val shadowColor = Color(0xFF1E40AF)
            drawRoundRect(
                color = shadowColor,
                topLeft = Offset(offsetX + depth * 0.5f, depth),
                size = Size(arm, h - depth * 0.5f),
                cornerRadius = radius,
            )
            drawRoundRect(
                color = shadowColor,
                topLeft = Offset(depth * 0.5f, offsetY + depth),
                size = Size(w - depth * 0.5f, arm),
                cornerRadius = radius,
            )

            // Main glossy 3D blue gradient face
            val faceBrush = Brush.linearGradient(
                colors = listOf(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF1D4ED8)),
                start = Offset.Zero,
                end = Offset(w, h),
            )
            drawRoundRect(
                brush = faceBrush,
                topLeft = Offset(offsetX, 0f),
                size = Size(arm, h - depth),
                cornerRadius = radius,
            )
            drawRoundRect(
                brush = faceBrush,
                topLeft = Offset(0f, offsetY),
                size = Size(w - depth * 0.5f, arm),
                cornerRadius = radius,
            )

            // Specular highlight rim
            drawRoundRect(
                color = Color.White.copy(alpha = 0.35f),
                topLeft = Offset(offsetX + arm * 0.14f, arm * 0.1f),
                size = Size(arm * 0.72f, arm * 0.22f),
                cornerRadius = CornerRadius(arm * 0.12f, arm * 0.12f),
            )
        }
    }
}

@Composable
fun Mnh3DCard(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val mnh = LocalMnhColors.current
    val borderColor = accentColor?.copy(alpha = if (mnh.isDark) 0.55f else 0.35f) ?: mnh.cardBorder
    val shape = RoundedCornerShape(22.dp)

    Surface(
        modifier = modifier
            .shadow(
                elevation = if (mnh.isDark) 10.dp else 8.dp,
                shape = shape,
                ambientColor = mnh.cardShadow,
                spotColor = mnh.cardShadow,
            )
            .clip(shape)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = mnh.cardSurface,
        border = BorderStroke(1.2.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content,
        )
    }
}

@Composable
fun PatientNameText(
    name: String,
    darkUnderline: Boolean,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleMedium,
) {
    val mnh = LocalMnhColors.current
    val underlineColor = mnh.darkUnderline
    Text(
        text = name,
        style = style.copy(
            fontWeight = FontWeight.Bold,
            textDecoration = if (darkUnderline) TextDecoration.Underline else TextDecoration.None,
        ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.then(
            if (darkUnderline) {
                Modifier.drawBehind {
                    val y = size.height - 1.dp.toPx()
                    drawLine(
                        color = underlineColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 2.dp.toPx(),
                    )
                }
            } else {
                Modifier
            }
        ),
    )
}

@Composable
fun SyncStatusBadge(syncStatus: SyncStatus, modifier: Modifier = Modifier) {
    val mnh = LocalMnhColors.current
    val (bg, fg, icon, label) = when {
        !syncStatus.isOnline -> Quad(
            mnh.otAmber.copy(alpha = 0.2f),
            if (mnh.isDark) mnh.otAmber else Color(0xFF92400E),
            Icons.Filled.CloudOff,
            "Offline • Cached",
        )
        syncStatus.hasPendingWrites -> Quad(
            mnh.ipdBlue.copy(alpha = 0.2f),
            if (mnh.isDark) mnh.ipdBlue else Color(0xFF075985),
            Icons.Filled.CloudSync,
            "Syncing...",
        )
        else -> Quad(
            Color(0xFF10B981).copy(alpha = 0.22f),
            Color(0xFFD1FAE5),
            Icons.Filled.CloudDone,
            "Online • Synced",
        )
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1)
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun HospitalHeroBanner(
    settings: HospitalSettings,
    syncStatus: SyncStatus,
    currentDateTime: String,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onCallPhone: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(26.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(14.dp, shape, ambientColor = Color(0x44064E3B), spotColor = Color(0x66064E3B)),
        shape = shape,
        color = Color(0xFF064E3B),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hospital_banner_1797469984932),
                contentDescription = "Hospital 3D Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xE804392C),
                                Color(0xC8064E3B),
                                Color(0x66065F46),
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFEF4444).copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = "24/7 EMERGENCY OPEN",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFEE2E2),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                        SyncStatusBadge(syncStatus = syncStatus)
                    }

                    IconButton(
                        onClick = onToggleDarkMode,
                        modifier = Modifier.testTag("day_night_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = "Toggle Day and Night Mode",
                            tint = Color(0xFFFDE68A),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Mnh3DGreenPlusLogo(size = 44.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.hospitalName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${settings.doctorName} • Est. ${settings.openingDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFA7F3D0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = settings.address,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE2E8F0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = currentDateTime,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFCCFBF1),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PhonePill(phone = settings.phonePrimary, onClick = { onCallPhone(settings.phonePrimary) })
                        if (settings.phoneSecondary.isNotBlank()) {
                            PhonePill(phone = settings.phoneSecondary, onClick = { onCallPhone(settings.phoneSecondary) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhonePill(phone: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(Icons.Filled.Call, contentDescription = "Call $phone", tint = Color(0xFF6EE7B7), modifier = Modifier.size(12.dp))
            Text(phone, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}

@Composable
fun BedTile3D(
    bedNumber: Int,
    patient: PatientRecord?,
    darkUnderline: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mnh = LocalMnhColors.current
    val statusColor by animateColorAsState(
        targetValue = when (patient?.statusEnum()) {
            PatientStatus.EMERGENCY -> mnh.emergencyRed
            PatientStatus.OT -> mnh.otAmber
            PatientStatus.ADMITTED -> mnh.ipdBlue
            else -> mnh.emerald
        },
        label = "bedStatusColor",
    )
    val isOccupied = patient != null
    val shape = RoundedCornerShape(18.dp)

    Surface(
        modifier = modifier
            .shadow(
                elevation = if (isOccupied) 8.dp else 3.dp,
                shape = shape,
                ambientColor = statusColor.copy(alpha = 0.28f),
                spotColor = statusColor.copy(alpha = 0.35f),
            )
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("bed_tile_$bedNumber"),
        shape = shape,
        color = if (isOccupied) statusColor.copy(alpha = if (mnh.isDark) 0.18f else 0.10f) else mnh.cardSurface,
        border = BorderStroke(
            width = if (isOccupied) 1.5.dp else 1.dp,
            color = statusColor.copy(alpha = if (isOccupied) 0.7f else 0.32f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bed,
                        contentDescription = "Bed $bedNumber",
                        tint = statusColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "B-${bedNumber.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (patient != null) {
                PatientNameText(
                    name = patient.name,
                    darkUnderline = darkUnderline,
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = "${patient.statusEnum().label} • Due ₹${PdfAndShareHelper.formatRupees(patient.balanceDue)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = "Available",
                    style = MaterialTheme.typography.labelLarge,
                    color = mnh.emerald,
                )
                Text(
                    text = "Tap to Admit",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun PatientSummaryCard(
    patient: PatientRecord,
    darkUnderline: Boolean,
    onCardClick: () -> Unit,
    onCallClick: () -> Unit,
    onSmsClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onPdfClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mnh = LocalMnhColors.current
    val status = patient.statusEnum()
    val accent = when (status) {
        PatientStatus.EMERGENCY, PatientStatus.DEATH -> mnh.emergencyRed
        PatientStatus.OT -> mnh.otAmber
        PatientStatus.ADMITTED -> mnh.ipdBlue
        PatientStatus.DISCHARGED -> mnh.dischargeTeal
        PatientStatus.BIRTH -> mnh.birthViolet
        PatientStatus.LAMA, PatientStatus.REFERRED -> mnh.otAmber
        PatientStatus.OPD -> mnh.emerald
    }

    Mnh3DCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("patient_card_${patient.uhid}"),
        accentColor = accent,
        onClick = onCardClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accent.copy(alpha = 0.14f),
            ) {
                Text(
                    text = patient.uhid,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (patient.bedNumber > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = mnh.ipdBlue.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = "Bed #${patient.bedNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = mnh.ipdBlue,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.18f),
                ) {
                    Text(
                        text = "${patient.department} • ${status.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                PatientNameText(
                    name = patient.name,
                    darkUnderline = darkUnderline,
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${patient.age} / ${patient.gender}" +
                        if (patient.mobile.isNotBlank()) " • 📱 ${patient.mobile}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (patient.diagnosis.isNotBlank() || patient.address.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = listOfNotNull(
                    patient.diagnosis.takeIf { it.isNotBlank() }?.let { "Dx: $it" },
                    patient.address.takeIf { it.isNotBlank() },
                ).joinToString("  •  "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Per-patient separate financial breakdown right on the patient card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AmountChip("Bill", "₹${PdfAndShareHelper.formatRupees(patient.totalBilled)}", MaterialTheme.colorScheme.onSurface)
                AmountChip("Less", "₹${PdfAndShareHelper.formatRupees(patient.discountAmount)}", mnh.otAmber)
                AmountChip("Paid", "₹${PdfAndShareHelper.formatRupees(patient.paidAmount)}", mnh.emerald)
                AmountChip(
                    "Due",
                    "₹${PdfAndShareHelper.formatRupees(patient.balanceDue)}",
                    if (patient.balanceDue > 0.0) mnh.emergencyRed else mnh.emerald,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = patient.admitTimeDisplay,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (patient.mobile.isNotBlank()) {
                    CompactActionIcon(Icons.Filled.Call, "Call patient", mnh.ipdBlue, onCallClick)
                    CompactActionIcon(Icons.Filled.Sms, "SMS summary", mnh.otAmber, onSmsClick)
                    CompactActionIcon(Icons.AutoMirrored.Filled.Chat, "WhatsApp", mnh.emerald, onWhatsAppClick)
                }
                CompactActionIcon(Icons.Filled.PictureAsPdf, "Generate PDF", mnh.birthViolet, onPdfClick)
            }
        }
    }
}

@Composable
private fun AmountChip(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun CompactActionIcon(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}
