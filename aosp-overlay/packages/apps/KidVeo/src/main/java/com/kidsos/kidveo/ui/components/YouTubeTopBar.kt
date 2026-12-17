package com.kidsos.kidveo.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidsos.kidveo.ui.theme.FredokaFont
import com.kidsos.kidveo.ui.theme.LocalKidVeoColors

@Composable
fun YouTubeTopBar(
    searchActive: Boolean,
    searchQuery: String,
    categories: List<String>,
    selectedCategory: String,
    showCategoryChips: Boolean,
    onSearchToggle: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onSafeBadgeClick: () -> Unit
) {
    val ext = LocalKidVeoColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        AnimatedContent(
            targetState = searchActive,
            label = "TopBarSearchTransition"
        ) { isSearching ->
            if (isSearching) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSearchToggle(false) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Close search"
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(ext.chipDefaultBg)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search KidVeo videos & channels",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search"
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Original KidVeo Play-Buddy TV brand mark
                    KidVeoBrandMark(modifier = Modifier.size(width = 36.dp, height = 30.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "KidVeo",
                        fontFamily = FredokaFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        letterSpacing = (-0.3).sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ext.skyBlueContainer
                    ) {
                        Text(
                            text = "KIDS",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.skyBlue,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Surface(
                        onClick = onSafeBadgeClick,
                        shape = RoundedCornerShape(999.dp),
                        color = ext.safeMintContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "Offline safe mode",
                                tint = ext.safeMint,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Safe",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.safeMint
                            )
                        }
                    }

                    IconButton(onClick = { onSearchToggle(true) }) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search videos",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (showCategoryChips) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ext.chipDefaultBg)
                            .clickable { onCategorySelected("All") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = "Explore all",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                items(categories) { category ->
                    val selected = category == selectedCategory
                    Surface(
                        onClick = { onCategorySelected(category) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ext.chipSelectedBg else ext.chipDefaultBg
                    ) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) ext.chipSelectedText else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        if (searchActive && searchQuery.isEmpty()) {
            val quickTags = listOf("Solar", "Pizza", "Dolphins", "Alphabet", "Origami", "Robot")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickTags.forEach { tag ->
                    Surface(
                        onClick = { onSearchQueryChange(tag) },
                        shape = RoundedCornerShape(999.dp),
                        color = ext.chipDefaultBg
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.6.dp, color = ext.subtleDivider)
    }
}

@Composable
fun KidVeoBrandMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Playful V-antennas
        drawLine(
            color = Color(0xFF2B9AF3),
            start = Offset(w * 0.34f, h * 0.14f),
            end = Offset(w * 0.46f, h * 0.30f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF9B7BFF),
            start = Offset(w * 0.66f, h * 0.14f),
            end = Offset(w * 0.54f, h * 0.30f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round
        )
        // Sunny & Mint antenna dots
        drawCircle(
            color = Color(0xFFF7B731),
            radius = w * 0.075f,
            center = Offset(w * 0.32f, h * 0.12f)
        )
        drawCircle(
            color = Color(0xFF2EB88A),
            radius = w * 0.075f,
            center = Offset(w * 0.68f, h * 0.12f)
        )

        // Gradient KidVeo rounded TV body
        val tvTop = h * 0.25f
        val tvHeight = h * 0.72f
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF2B9AF3), Color(0xFF5B7CFA), Color(0xFF9B7BFF)),
                start = Offset(0f, tvTop),
                end = Offset(w, h)
            ),
            topLeft = Offset(0f, tvTop),
            size = Size(w, tvHeight),
            cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
        )

        // Crisp white play triangle
        val playPath = Path().apply {
            moveTo(w * 0.40f, tvTop + tvHeight * 0.26f)
            lineTo(w * 0.67f, tvTop + tvHeight * 0.50f)
            lineTo(w * 0.40f, tvTop + tvHeight * 0.74f)
            close()
        }
        drawPath(path = playPath, color = Color.White)

        // Tiny sunny sparkle dot in top-right corner of TV
        drawCircle(
            color = Color(0xFFFFD15C),
            radius = w * 0.06f,
            center = Offset(w * 0.80f, tvTop + tvHeight * 0.26f)
        )
    }
}
