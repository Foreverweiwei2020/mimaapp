package com.example.myapplication.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.Strings
import com.example.myapplication.ui.theme.BannerSubtitleColor
import com.example.myapplication.ui.theme.BannerTextColor
import com.example.myapplication.ui.theme.screenBackground

@Composable
fun TopBanner(
    modifier: Modifier = Modifier,
    height: Dp = 160.dp,
    onExportClick: () -> Unit = {},
    onImportClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onExpandClick: () -> Unit = {},
    isExpanded: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val context = LocalContext.current
    val screenBg = MaterialTheme.colorScheme.screenBackground
    val rotationAngle by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "expandRotation"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { clip = false }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .background(screenBg)
                .drawBehind {
                    drawRect(
                        color = screenBg,
                        size = androidx.compose.ui.geometry.Size(size.width, 3f)
                    )
                }
        ) {
            Text(
                text = Strings.get(context, "banner_title"),
                color = BannerTextColor,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 19.dp, bottom = 15.dp)
            )
            BannerSubtitle(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 19.dp, top = 62.dp)
            )
            ExpandButton(
                isExpanded = isExpanded,
                rotationAngle = rotationAngle,
                onClick = onExpandClick,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 19.dp, bottom = 8.dp)
            )
            content()
        }
    }
}

@Composable
fun ExpandableCard(
    modifier: Modifier = Modifier,
    categories: List<String> = emptyList(),
    selectedCategory: String? = null,
    onCategorySelected: (String?) -> Unit = {},
    showFavorites: Boolean = false,
    favoritesCount: Int = 0,
    isExpanded: Boolean = false,
    onExpandClick: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFF5F5F5))
            .padding(vertical = 100.dp)
    ) {
        if (categories.isNotEmpty()) {
            CategoryFilter(
                categories = categories,
                selectedCategory = selectedCategory,
                onCategorySelected = onCategorySelected,
                showFavorites = showFavorites,
                favoritesCount = favoritesCount,
                isExpanded = isExpanded,
                onExpandClick = onExpandClick
            )
        }
    }
}

@Composable
private fun ExpandButton(
    isExpanded: Boolean,
    rotationAngle: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .clickable { onClick() }
    ) {
        Icon(
            imageVector = Icons.Filled.ExpandMore,
            contentDescription = if (isExpanded) {
                Strings.get(context, "action_collapse")
            } else {
                Strings.get(context, "action_expand")
            },
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.Center)
                .size(24.dp)
                .rotate(rotationAngle)
        )
    }
}

@Composable
private fun BannerSubtitle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(Color.Unspecified, RoundedCornerShape(3.dp))
            .padding(horizontal = 0.dp, vertical = 0.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "安全存储，随时访问",
            color = BannerSubtitleColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
