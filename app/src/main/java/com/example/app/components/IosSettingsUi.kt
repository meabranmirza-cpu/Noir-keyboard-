package com.example.app.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ime.ui.LocalGlassMaterial
import com.example.ime.ui.liquidGlassCapsule
import com.example.ime.ui.liquidGlassCard
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NoirBackdropDarkBottom
import com.example.ui.theme.NoirBackdropDarkMid
import com.example.ui.theme.NoirBackdropDarkTop
import com.example.ui.theme.NoirBackdropLightBottom
import com.example.ui.theme.NoirBackdropLightMid
import com.example.ui.theme.NoirBackdropLightTop

/**
 * Ambient Pearl/Ivory/Silver Liquid Glass backdrop for companion app screens.
 * Falls back to clean solid background when Reduce Transparency is active.
 */
@Composable
fun Modifier.noirAmbientBackdrop(): Modifier {
    val glass = LocalGlassMaterial.current
    val solidBg = MaterialTheme.colorScheme.background
    if (!glass.isGlassActive) {
        return this.background(solidBg)
    }
    val top = if (glass.isDark) NoirBackdropDarkTop else NoirBackdropLightTop
    val mid = if (glass.isDark) NoirBackdropDarkMid else NoirBackdropLightMid
    val bottom = if (glass.isDark) NoirBackdropDarkBottom else NoirBackdropLightBottom
    val orbA = if (glass.isDark) Color(0xFF1E3E68).copy(alpha = 0.28f) else Color(0xFFEAF3FF).copy(alpha = 0.72f)
    val orbB = if (glass.isDark) Color(0xFF1D4642).copy(alpha = 0.22f) else Color(0xFFE2F2EE).copy(alpha = 0.56f)
    val orbC = if (glass.isDark) Color(0xFF4A3828).copy(alpha = 0.18f) else Color(0xFFFFF4E6).copy(alpha = 0.52f)

    return this
        .background(
            Brush.verticalGradient(
                colors = listOf(top, mid, bottom)
            )
        )
        .drawBehind {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbA, Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.08f),
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = Offset(size.width * 0.14f, size.height * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbB, Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.34f),
                    radius = size.width * 0.78f
                ),
                radius = size.width * 0.78f,
                center = Offset(size.width * 0.88f, size.height * 0.34f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbC, Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.78f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.22f, size.height * 0.78f)
            )
        }
}

@Composable
fun IosSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.75.sp,
        modifier = modifier.padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 7.dp)
    )
}

@Composable
fun IosSectionFooter(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 22.dp, vertical = 7.dp)
    )
}

@Composable
fun IosGroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassMaterial.current
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .liquidGlassCard(glass, shape, elevation = 6.dp)
    ) {
        Column(content = content)
    }
}

@Composable
fun IosRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 58.dp, end = 14.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
    )
}

@Composable
fun IosIconBadge(
    icon: ImageVector,
    backgroundColor: Color,
    contentDescription: String? = null
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        backgroundColor.copy(alpha = 0.92f),
                        backgroundColor
                    )
                )
            )
            .border(
                width = 0.6.dp,
                color = Color.White.copy(alpha = 0.40f),
                shape = RoundedCornerShape(9.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun IosSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "Search settings…",
    tag: String = "settings_search_input",
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassMaterial.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(44.dp)
            .liquidGlassCapsule(glass, elevation = 4.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    fontFamily = InterFontFamily,
                    fontSize = 14.5.sp
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = InterFontFamily,
                    fontSize = 14.5.sp
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(tag)
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Clear,
                    contentDescription = "Clear search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
fun IosNavigationRow(
    title: String,
    subtitle: String? = null,
    value: String? = null,
    icon: ImageVector? = null,
    iconBg: Color = MaterialTheme.colorScheme.primary,
    tag: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .padding(horizontal = 15.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            IosIconBadge(icon = icon, backgroundColor = iconBg)
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (!value.isNullOrBlank()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 4.dp)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Custom iOS 27 Liquid Glass capsule switch with spring-driven pearl thumb.
 */
@Composable
fun IosLiquidSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassMaterial.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.secondary
        else if (glass.isDark) Color(0xFF3A3C44) else Color(0xFFDADAD6),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ios_switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "ios_switch_thumb"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(52.dp)
            .height(31.dp)
            .clip(CircleShape)
            .background(trackColor.copy(alpha = if (glass.isGlassActive && !checked) 0.72f else 1f))
            .border(
                width = 0.85.dp,
                brush = Brush.linearGradient(
                    colors = if (checked) {
                        listOf(Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.42f))
                    } else if (glass.isDark) {
                        listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.22f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.90f), Color.Black.copy(alpha = 0.08f), Color.White.copy(alpha = 0.70f))
                    }
                ),
                shape = CircleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onCheckedChange(!checked) }
            )
            .semantics {
                role = Role.Switch
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(27.dp)
                .shadow(elevation = 4.dp, shape = CircleShape, clip = false)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        if (glass.isGlassActive) {
                            listOf(Color(0xFFFFFFFF).copy(alpha = 0.96f), Color(0xFFF1F4F9).copy(alpha = 0.86f))
                        } else {
                            listOf(Color(0xFFFFFFFF), Color(0xFFF3F3F1))
                        }
                    )
                )
                .drawBehind {
                    val strokePx = 1.0.dp.toPx()
                    drawCircle(
                        brush = Brush.linearGradient(
                            colorStops = arrayOf(
                                0.00f to Color.White,
                                0.50f to Color.White.copy(alpha = 0.22f),
                                1.00f to Color(0xFFFFF8EC).copy(alpha = 0.78f)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height)
                        ),
                        radius = (size.minDimension - strokePx) * 0.5f,
                        style = Stroke(width = strokePx)
                    )
                }
        )
    }
}

@Composable
fun IosToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    icon: ImageVector? = null,
    iconBg: Color = MaterialTheme.colorScheme.primary,
    tag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .padding(horizontal = 15.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            IosIconBadge(icon = icon, backgroundColor = iconBg)
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IosLiquidSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun IosSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 15.dp, vertical = 11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun IosSegmentedPicker(
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassMaterial.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(CircleShape)
            .background(
                if (glass.isDark) Color.White.copy(alpha = if (glass.isGlassActive) 0.07f else 0.10f)
                else Color.Black.copy(alpha = if (glass.isGlassActive) 0.045f else 0.06f)
            )
            .then(
                if (glass.isGlassActive) {
                    Modifier.border(
                        width = 0.75.dp,
                        brush = glass.fresnelRimBrush,
                        shape = CircleShape
                    )
                } else Modifier
            )
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val pillBg by animateColorAsState(
                targetValue = if (selected) {
                    if (glass.isDark) Color(0xFF343740).copy(alpha = if (glass.isGlassActive) 0.78f else 1f)
                    else Color(0xFFFFFFFF).copy(alpha = if (glass.isGlassActive) 0.84f else 1f)
                } else Color.Transparent,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "seg_pill_bg"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .then(
                        if (selected) Modifier.shadow(2.dp, CircleShape, clip = false)
                        else Modifier
                    )
                    .clip(CircleShape)
                    .background(pillBg)
                    .then(
                        if (selected && glass.isGlassActive) {
                            Modifier.border(
                                width = 0.75.dp,
                                brush = glass.fresnelRimBrush,
                                shape = CircleShape
                            )
                        } else Modifier
                    )
                    .clickable { onSelected(idx) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
fun IosGlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    body: @Composable () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    isDestructive: Boolean = false,
    dismissText: String = "Cancel"
) {
    val glass = LocalGlassMaterial.current
    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(28.dp),
        containerColor = if (glass.isGlassActive) {
            MaterialTheme.colorScheme.surface.copy(alpha = if (glass.isDark) 0.86f else 0.90f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = body,
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmText,
                    color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = dismissText)
            }
        }
    )
}
