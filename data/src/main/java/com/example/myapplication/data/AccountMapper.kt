package com.example.myapplication.data

import androidx.compose.ui.graphics.Color

fun AccountEntity.toAccount(): Account = Account(
    id = id,
    name = name,
    subtitle = subtitle,
    password = password,
    notes = notes,
    color = Color(colorValue.toLong() and 0xFFFFFFFFL),
    initial = initial,
    category = category,
    faviconUrl = faviconUrl,
    updatedAt = updatedAt,
    favorite = favorite
)

fun Account.toEntity(): AccountEntity = AccountEntity(
    id = id,
    name = name,
    subtitle = subtitle,
    password = password,
    notes = notes,
    colorValue = color.value.toInt(),
    initial = initial,
    category = category,
    faviconUrl = faviconUrl,
    updatedAt = updatedAt,
    favorite = favorite
)
