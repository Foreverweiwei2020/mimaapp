package com.example.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import com.example.myapplication.ui.theme.accountCardBackground
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.example.myapplication.data.Account
import com.example.myapplication.Strings

private val CardShape = RoundedCornerShape(16.dp)
private val ActionButtonBgColor = Color(0xFFF3F7FE)
private val ShadowSpotColor = Color.Black.copy(alpha = 0.08f)
private val ShadowAmbientColor = Color.Black.copy(alpha = 0.06f)

private val AvatarColors = listOf(
    Color(0xFF1677FF),
    Color(0xFF07C160),
    Color(0xFFE2231A),
    Color(0xFFFF5000),
    Color(0xFFEA4335),
    Color(0xFF9C27B0),
    Color(0xFFFF9800),
    Color(0xFF00BCD4),
    Color(0xFF4CAF50),
    Color(0xFF795548),
    Color(0xFF607D8B),
    Color(0xFFE91E63)
)

private val AvatarColorCache = Array(256) { id ->
    val index = (id * 31 + id * 17) % AvatarColors.size
    AvatarColors[index]
}

private fun generateAvatarColor(id: Int): Color {
    return AvatarColorCache[id % AvatarColorCache.size]
}

@Composable
fun AccountCard(
    account: Account,
    onCopyClick: (Account) -> Unit,
    onCopyPasswordClick: ((Account) -> Unit)? = null,
    onViewClick: ((Account) -> Unit)? = null,
    showDelete: Boolean = false,
    onDeleteClick: () -> Unit = {},
    showPassword: Boolean = false,
    onPasswordClick: (() -> Unit)? = null,
    onEditClick: ((Account) -> Unit)? = null,
    onFavoriteClick: ((Account) -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = CardShape,
                spotColor = ShadowSpotColor,
                ambientColor = ShadowAmbientColor
            )
            .clip(CardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onViewClick?.invoke(account) }
            ),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.accountCardBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarBox(account = account)

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(0.7f)
                    .padding(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = account.name,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = account.subtitle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 15.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                PasswordRow(
                    account = account,
                    showPassword = showPassword,
                    onPasswordClick = onPasswordClick
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (showDelete) {
                DeleteButton(onClick = onDeleteClick, deleteText = Strings.get(context, "action_delete"))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UpdateDateBadge(updatedAt = account.updatedAt)
                    ActionButtonsRow(
                        account = account,
                        showPassword = showPassword,
                        onCopyPasswordClick = onCopyPasswordClick,
                        onCopyClick = { onCopyClick(account) },
                        onViewClick = onViewClick,
                        onEditClick = onEditClick,
                        onFavoriteClick = null
                    )
                }
            }
        }
    }
}

@Composable
private fun AvatarBox(account: Account) {
    val avatarColor = remember(account.id) { generateAvatarColor(account.id) }
    Box(
        modifier = Modifier
            .size(48.dp)
            .shadow(2.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(avatarColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = account.initial,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )
    }
}


@Composable
private fun PasswordRow(
    account: Account,
    showPassword: Boolean,
    onPasswordClick: (() -> Unit)?
) {
    val passwordText = if (showPassword) account.password else "••••••••"
    val textColor = if (showPassword) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val interactionSource = remember(account.id) { MutableInteractionSource() }
    val isClickable = showPassword && onPasswordClick != null

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .then(
                if (isClickable) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onPasswordClick?.invoke() }
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Text(
            text = passwordText,
            color = textColor,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 15.sp
        )
    }
}

@Composable
private fun UpdateDateBadge(
    updatedAt: Long,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                shape = RoundedCornerShape(4.dp)
            )
            .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
        Text(
            text = formatUpdateDate(updatedAt),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            fontSize = 9.sp
        )
    }
}

@Stable
private fun formatUpdateDate(timestamp: Long): String {
    val date = java.time.Instant.ofEpochMilli(timestamp)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDateTime()
    return "更新于${date.monthValue.toString().padStart(2, '0')}-${date.dayOfMonth.toString().padStart(2, '0')} ${date.hour.toString().padStart(2, '0')}:${date.minute.toString().padStart(2, '0')}"
}

@Composable
private fun ActionButtonsRow(
    account: Account,
    showPassword: Boolean,
    onCopyPasswordClick: ((Account) -> Unit)?,
    onCopyClick: () -> Unit,
    onViewClick: ((Account) -> Unit)?,
    onEditClick: ((Account) -> Unit)?,
    onFavoriteClick: ((Account) -> Unit)? = null
) {
    val context = LocalContext.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 6.dp)
    ) {
        ActionButton(
            onClick = {
                if (showPassword) {
                    onCopyPasswordClick?.invoke(account)
                } else {
                    onCopyClick()
                }
            },
            icon = Icons.Filled.ContentCopy,
            contentDescription = if (showPassword) {
                Strings.get(context, "action_copy_password")
            } else {
                Strings.get(context, "action_copy_account")
            }
        )
        if (onFavoriteClick != null) {
            ActionButton(
                onClick = { onFavoriteClick?.invoke(account) },
                icon = if (account.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = if (account.favorite) {
                    Strings.get(context, "action_unfavorite")
                } else {
                    Strings.get(context, "action_favorite")
                },
                tintColor = if (account.favorite) Color(0xFFFF4B4B) else null
            )
        }
        if (onEditClick != null) {
            ActionButton(
                onClick = { onEditClick?.invoke(account) },
                icon = Icons.Filled.Edit,
                contentDescription = Strings.get(context, "action_edit")
            )
        }
        if (onViewClick != null) {
            ActionButton(
                onClick = { onViewClick?.invoke(account) },
                icon = Icons.Filled.Visibility,
                contentDescription = Strings.get(context, "action_view_password")
            )
        }
    }
}

@Composable
private fun DeleteButton(
    onClick: () -> Unit,
    deleteText: String,
    modifier: Modifier = Modifier
) {
    ActionButton(
        background = Color.Black,
        onClick = onClick,
        icon = Icons.Filled.Delete,
        contentDescription = deleteText,
        modifier = modifier
    )
}

@Composable
private fun ActionButton(
    background: Color = ActionButtonBgColor,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    tintColor: Color? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tintColor ?: if (background == Color.Black) Color.White else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp)
        )
    }
}
