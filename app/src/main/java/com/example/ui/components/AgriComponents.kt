package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AgriConstants
import com.example.data.model.CropListing
import com.example.data.model.CropStatus
import com.example.data.model.DistrictLocation
import com.example.util.CropImageUtils
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AgriBrandBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Eco,
                    contentDescription = "FarmLink logo",
                    tint = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Column {
            Text(
                text = "FARMLINK",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Connecting Sellers Directly With Buyers",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CropThumbnail(
    token: String?,
    category: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(token) { CropImageUtils.decodeBase64Bitmap(token) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        val drawableId = remember(token, category) {
            CropImageUtils.resolveDrawableForToken(token, category)
        }
        Image(
            painter = painterResource(id = drawableId),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

@Composable
fun StatusPill(status: String, modifier: Modifier = Modifier) {
    val (bg, fg) = when (CropStatus.fromLabel(status)) {
        CropStatus.AVAILABLE -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        CropStatus.RESERVED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        CropStatus.SOLD -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun VerifiedBadge(modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = "Verified seller",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Verified",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

fun formatListingDate(timestamp: Timestamp?, fallbackDate: String): String {
    if (timestamp != null) {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp.seconds * 1000L))
    }
    return fallbackDate.ifBlank { "Recent" }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CropListingCard(
    listing: CropListing,
    isSaved: Boolean,
    onToggleSave: (() -> Unit)? = null,
    onViewDetails: () -> Unit,
    viewDetailsLabel: String = "View Details",
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onViewDetails)
            .testTag("crop_card_${listing.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                CropThumbnail(
                    token = listing.imageTokens.firstOrNull(),
                    category = listing.category,
                    contentDescription = "${listing.cropName} photo",
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.45f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(status = listing.status)
                        if (listing.sampleData) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Sample",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    if (onToggleSave != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            shape = CircleShape
                        ) {
                            IconButton(
                                onClick = onToggleSave,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("save_crop_${listing.id}")
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = if (isSaved) "Remove bookmark" else "Save crop",
                                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "₹${listing.pricePerUnit.toInt()} / ${listing.priceUnit}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = listing.cropName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${listing.variety} • ${listing.category}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InfoTag(text = "${formatQty(listing.quantity)} ${listing.quantityUnit}")
                    InfoTag(text = listing.qualityGrade)
                    if (listing.transportAvailable) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalShipping,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Transport",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = "Location",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${listing.town}, ${listing.district}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = formatListingDate(listing.createdAt, listing.availableFrom),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = listing.farmerName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (listing.farmerVerified) {
                            VerifiedBadge()
                        }
                    }

                    Button(
                        onClick = onViewDetails,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("view_details_${listing.id}")
                    ) {
                        Text(
                            text = viewDetailsLabel,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoTag(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

fun formatQty(qty: Double): String {
    return if (qty % 1.0 == 0.0) qty.toInt().toString() else String.format(Locale.US, "%.1f", qty)
}

@Composable
fun DistrictMapExplorer(
    listings: List<CropListing>,
    selectedDistrict: String,
    onSelectDistrict: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val countsByDistrict = remember(listings) {
        listings.groupingBy { it.district }.eachCount()
    }
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outline

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Regional Crop Discovery Map",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Tap any agricultural district pin to filter listings",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (selectedDistrict != "All Districts") {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable { onSelectDistrict("All Districts") }
                    ) {
                        Text(
                            text = "Show All",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(surfaceVariant.copy(alpha = 0.65f))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(AgriConstants.DISTRICTS) {
                            detectTapGestures { tapOffset ->
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                var closest: DistrictLocation? = null
                                var minDist = Float.MAX_VALUE
                                for (d in AgriConstants.DISTRICTS) {
                                    val px = d.mapXFraction * w
                                    val py = d.mapYFraction * h
                                    val dist = (px - tapOffset.x) * (px - tapOffset.x) + (py - tapOffset.y) * (py - tapOffset.y)
                                    if (dist < minDist) {
                                        minDist = dist
                                        closest = d
                                    }
                                }
                                if (closest != null && minDist <= 5500f) {
                                    onSelectDistrict(
                                        if (selectedDistrict == closest.name) "All Districts" else closest.name
                                    )
                                }
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height

                    // Stylized regional basin contour for Telangana & Andhra Pradesh corridor
                    val regionPath = Path().apply {
                        moveTo(w * 0.25f, h * 0.12f)
                        lineTo(w * 0.65f, h * 0.14f)
                        lineTo(w * 0.86f, h * 0.42f)
                        lineTo(w * 0.60f, h * 0.90f)
                        lineTo(w * 0.28f, h * 0.84f)
                        lineTo(w * 0.20f, h * 0.44f)
                        close()
                    }
                    drawPath(regionPath, color = primaryColor.copy(alpha = 0.09f))

                    // River Krishna & Godavari stylized arcs
                    drawLine(
                        color = Color(0xFF4B8BBE).copy(alpha = 0.35f),
                        start = Offset(w * 0.22f, h * 0.56f),
                        end = Offset(w * 0.82f, h * 0.46f),
                        strokeWidth = 4f
                    )
                    drawLine(
                        color = Color(0xFF4B8BBE).copy(alpha = 0.28f),
                        start = Offset(w * 0.28f, h * 0.20f),
                        end = Offset(w * 0.85f, h * 0.38f),
                        strokeWidth = 3f
                    )

                    // Grid lines
                    for (i in 1..4) {
                        drawLine(
                            color = outlineColor.copy(alpha = 0.18f),
                            start = Offset(0f, h * i / 5f),
                            end = Offset(w, h * i / 5f),
                            strokeWidth = 1f
                        )
                    }

                    for (district in AgriConstants.DISTRICTS) {
                        val count = countsByDistrict[district.name] ?: 0
                        val cx = district.mapXFraction * w
                        val cy = district.mapYFraction * h
                        val isSelected = district.name == selectedDistrict
                        val pinColor = when {
                            isSelected -> secondaryColor
                            count > 0 -> primaryColor
                            else -> outlineColor
                        }
                        if (isSelected) {
                            drawCircle(
                                color = secondaryColor.copy(alpha = 0.22f),
                                radius = 28f,
                                center = Offset(cx, cy)
                            )
                        }
                        drawCircle(
                            color = Color.White,
                            radius = if (isSelected) 16f else 13f,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = pinColor,
                            radius = if (isSelected) 12f else 9f,
                            center = Offset(cx, cy)
                        )
                    }
                }

                // District pin labels overlay
                AgriConstants.DISTRICTS.filter { (countsByDistrict[it.name] ?: 0) > 0 || it.name == selectedDistrict }
                    .forEach { d ->
                        val count = countsByDistrict[d.name] ?: 0
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        ) {
                            Surface(
                                color = if (d.name == selectedDistrict) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                shape = RoundedCornerShape(8.dp),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(
                                        start = (d.mapXFraction * 260).dp.coerceAtLeast(4.dp),
                                        top = (d.mapYFraction * 185).dp.coerceAtLeast(4.dp)
                                    )
                                    .clickable {
                                        onSelectDistrict(
                                            if (selectedDistrict == d.name) "All Districts" else d.name
                                        )
                                    }
                            ) {
                                Text(
                                    text = "${d.name} ($count)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (d.name == selectedDistrict) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Inventory2,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ErrorBanner(message: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Error",
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
fun CheckBullet(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Location input (District or Village/Town) with a clear small right-side picker button
 * that opens a searchable dialog listing all available options.
 */
@Composable
fun SelectableLocationFieldWithPicker(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    pickerTitle: String,
    options: List<String>,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    pickerTestTag: String = "location_picker_button",
    searchHint: String = "Search list...",
    onOptionSelected: ((String) -> Unit)? = null,
) {
    var showDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    OutlinedTextField(
        value = value,
        onValueChange = { if (!readOnly) onValueChange(it) },
        readOnly = readOnly,
        label = { Text(label) },
        singleLine = true,
        trailingIcon = {
            IconButton(
                onClick = {
                    searchQuery = ""
                    showDialog = true
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(pickerTestTag)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = "Open $pickerTitle",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Icon(
                            imageVector = Icons.Filled.ArrowDropDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        },
        modifier = modifier.fillMaxWidth()
    )

    if (showDialog) {
        val filteredOptions = remember(options, searchQuery) {
            val q = searchQuery.trim()
            if (q.isBlank()) options
            else options.filter { it.contains(q, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(pickerTitle, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(searchHint) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "${filteredOptions.size} option(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 340.dp)
                    ) {
                        items(filteredOptions) { option ->
                            val isSelected = option.equals(value, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onValueChange(option)
                                        onOptionSelected?.invoke(option)
                                        showDialog = false
                                    }
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

/**
 * Full 9-category + 160+ crop selector with horizontal visible category chips,
 * sub-grouped products (including Common Fruits & Seasonal and Other Fruits),
 * and a searchable full-catalog browser dialog.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CropCategoryProductPicker(
    selectedCategory: String,
    selectedCropName: String,
    onCategorySelected: (String) -> Unit,
    onProductSelected: (category: String, product: String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Select Crop Category & Product",
) {
    var showAllCatalogDialog by remember { mutableStateOf(false) }
    var catalogSearch by remember { mutableStateOf("") }

    val activeCategoryName = remember(selectedCategory) {
        AgriConstants.groupForCategory(selectedCategory)?.name
            ?: AgriConstants.MAIN_CROP_CATEGORY_NAMES.first()
    }
    val activeGroup = remember(activeCategoryName) {
        AgriConstants.groupForCategory(activeCategoryName) ?: AgriConstants.CROP_CATEGORY_CATALOG.first()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = {
                    catalogSearch = ""
                    showAllCatalogDialog = true
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("browse_all_crops_button")
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("All Crops (${AgriConstants.ALL_CROP_PRODUCTS.size})", style = MaterialTheme.typography.labelMedium)
            }
        }

        // All 9 Main Visible Categories
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AgriConstants.CROP_CATEGORY_CATALOG) { group ->
                val isCatSelected = activeGroup.name.equals(group.name, ignoreCase = true)
                FilterChip(
                    selected = isCatSelected,
                    onClick = { onCategorySelected(group.name) },
                    label = { Text(group.name) },
                    modifier = Modifier.testTag("crop_cat_${group.name}")
                )
            }
        }

        // Products inside active category (with nested Seasonal & Other Fruits support)
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (activeGroup.subGroups.isNotEmpty()) {
                    activeGroup.subGroups.forEach { (subTitle, itemsList) ->
                        Text(
                            text = "$subTitle (${itemsList.size})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(itemsList) { prod ->
                                FilterChip(
                                    selected = selectedCropName.equals(prod, ignoreCase = true),
                                    onClick = { onProductSelected(activeGroup.name, prod) },
                                    label = { Text(prod) }
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "${activeGroup.name} (${activeGroup.products.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(activeGroup.products) { prod ->
                            FilterChip(
                                selected = selectedCropName.equals(prod, ignoreCase = true),
                                onClick = { onProductSelected(activeGroup.name, prod) },
                                label = { Text(prod) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAllCatalogDialog) {
        val matchingEntries = remember(catalogSearch) {
            val q = catalogSearch.trim()
            AgriConstants.CROP_CATEGORY_CATALOG.flatMap { grp ->
                if (grp.subGroups.isNotEmpty()) {
                    grp.subGroups.flatMap { (subLabel, prods) ->
                        prods.filter { q.isBlank() || it.contains(q, true) || subLabel.contains(q, true) }
                            .map { prod -> Triple(grp.name, subLabel, prod) }
                    }
                } else {
                    grp.products.filter { q.isBlank() || it.contains(q, true) || grp.name.contains(q, true) }
                        .map { prod -> Triple(grp.name, grp.name, prod) }
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showAllCatalogDialog = false },
            title = { Text("Select Crop / Product", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = catalogSearch,
                        onValueChange = { catalogSearch = it },
                        placeholder = { Text("Search Spinach, Tomato, Mango, Paddy...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (catalogSearch.isNotEmpty()) {
                                IconButton(onClick = { catalogSearch = "" }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 360.dp)
                    ) {
                        items(matchingEntries) { (mainCat, subLabel, prod) ->
                            val isSelected = selectedCropName.equals(prod, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onProductSelected(mainCat, prod)
                                        showAllCatalogDialog = false
                                    }
                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = prod,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = subLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAllCatalogDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

