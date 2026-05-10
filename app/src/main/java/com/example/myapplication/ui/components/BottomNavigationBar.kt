package com.example.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.BottomBarBg
import com.example.myapplication.ui.theme.BottomBarBgDark
import com.example.myapplication.ui.theme.LocalIsDark
import com.example.myapplication.ui.theme.Slate300
import com.example.myapplication.Strings

enum class BottomNavTab(val stringKey: String, val selectedIcon: ImageVector, val unselectedIcon: ImageVector) {
    Password("tab_password", Icons.Filled.Lock, Icons.Filled.Lock),
    Mine("tab_mine", Icons.Filled.Person, Icons.Filled.Person),
}

@Composable
fun BottomNavigationBar(
    activeTab: BottomNavTab,
    onTabSelected: (BottomNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDark.current
    val barBg = if (isDark) BottomBarBgDark else BottomBarBg
    val selectedColor = MaterialTheme.colorScheme.primary
    val unselectedColor = Slate300
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                barBg,
                RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 80.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavTab.entries.forEach { tab ->
                val selected = activeTab == tab
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onTabSelected(tab) }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = Strings.get(context, tab.stringKey),
                        tint = if (selected) selectedColor else unselectedColor,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = Strings.get(context, tab.stringKey),
                        color = if (selected) selectedColor else unselectedColor,
                        fontSize = 11.sp,
                        fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.SemiBold
                                     else androidx.compose.ui.text.font.FontWeight.Normal
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .size(width = 4.dp, height = 4.dp)
                            .background(
                                if (selected) selectedColor else unselectedColor,
                                RoundedCornerShape(2.dp)
                            )
                    )
                }
            }
        }
    }
}
