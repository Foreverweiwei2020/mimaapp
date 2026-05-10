package com.example.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.CategoryManager
import com.example.myapplication.ui.theme.Slate100
import com.example.myapplication.ui.theme.Slate400
import com.example.myapplication.ui.theme.Slate500
import com.example.myapplication.ui.theme.Slate700
import com.example.myapplication.ui.theme.White
import com.example.myapplication.Strings

@Composable
fun CategoryFilter(
    categories: List<String>,
    selectedCategory: String?,
    onCategorySelected: (String?) -> Unit,
    showFavorites: Boolean = false,
    favoritesCount: Int = 0,
    isExpanded: Boolean = false,
    onExpandClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryChip(
                text = Strings.get(context, "category_all"),
                isSelected = selectedCategory == null,
                color = MaterialTheme.colorScheme.primary,
                onClick = {
                    onCategorySelected(null)
                    if (isExpanded) onExpandClick()
                }
            )

            if (showFavorites && favoritesCount > 0) {
                CategoryChip(
                    text = Strings.get(context, "category_favorites"),
                    isSelected = selectedCategory == "收藏",
                    color = Color(0xFFFF4B4B),
                    onClick = {
                        onCategorySelected("收藏")
                        if (isExpanded) onExpandClick()
                    }
                )
            }

            categories.forEach { category ->
                val color = CategoryManager.getCategoryColor(category)
                CategoryChip(
                    text = category,
                    isSelected = selectedCategory == category,
                    color = color,
                    onClick = {
                        onCategorySelected(category)
                        if (isExpanded) onExpandClick()
                    }
                )
            }
        }
    }
}

@Composable
fun CategoryChip(
    text: String,
    isSelected: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val backgroundColor = if (isSelected) color else if (isDark) Slate700 else White
    val textColor = if (isSelected) White else if (isDark) Slate400 else Slate500

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(backgroundColor)
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable { onClick() }
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
