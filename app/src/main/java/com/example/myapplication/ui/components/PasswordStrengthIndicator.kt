package com.example.myapplication.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.PasswordGenerator
import com.example.myapplication.ui.theme.Slate200
import com.example.myapplication.Strings

@Composable
fun PasswordStrengthIndicator(
    password: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strength = remember(password) { PasswordGenerator.evaluateStrength(password) }

    val totalBars = 5
    val activeBars = strength.score

    val strengthColor by animateColorAsState(
        targetValue = Color(strength.colorHex),
        label = "strengthColor"
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(totalBars) { index ->
                val isActive = index < activeBars
                val barWidth by animateFloatAsState(
                    targetValue = if (isActive) 1f else 0f,
                    label = "barWidth"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (isActive) strengthColor else Slate200
                        )
                )
            }
        }
        if (password.isNotEmpty()) {
            Text(
                text = Strings.get(context, "password_strength", strength.label),
                color = strengthColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
