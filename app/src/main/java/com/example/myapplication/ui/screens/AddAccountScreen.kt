package com.example.myapplication.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel as vm
import com.example.myapplication.data.Account
import com.example.myapplication.data.CategoryManager
import com.example.myapplication.ui.components.ErrorBoundary
import com.example.myapplication.ui.components.PasswordGeneratorDialog
import com.example.myapplication.ui.theme.*
import com.example.myapplication.ui.viewmodel.AddAccountViewModel

// ── HTML Colors ──
private val TextPrimary = Color(0xFF1C1C1E)
private val TextSecondary = Color(0xFF6D6D72)
private val TextPlaceholder = Color(0xFFC7C7CD)
private val LinkBlue = Color(0xFF007AFF)
private val SeparatorColor = Color(0xFFE5E5EA)
private val EyeColor = Color(0xFF8E8E93)

// ── Color Circle Colors (matching HTML exactly) ──
private val CircleGreen = Color(0xFF34C759)
private val CircleOrange = Color(0xFFFF9500)
private val CircleBlue = Color(0xFF007AFF)
private val CirclePurple = Color(0xFFAF52DE)
private val CircleRed = Color(0xFFFF3B30)
private val CircleDark = Color(0xFF4A4A4A)

private val htmlColorList = listOf(CircleGreen, CircleOrange, CircleBlue, CirclePurple, CircleRed, CircleDark)

// ── Custom Icons (matching HTML SVG paths exactly) ──

private val ArrowBackSvg = ImageVector.Builder(
    name = "ArrowBack", defaultWidth = 20.dp, defaultHeight = 20.dp,
    viewportWidth = 20f, viewportHeight = 20f
).apply {
    path(fill = null, stroke = SolidColor(LinkBlue), strokeLineWidth = 2.5f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(13f, 4f)
        lineTo(6.70711f, 10.2929f)
        curveTo(6.31658f, 10.6834f, 6.31658f, 11.3166f, 6.70711f, 11.7071f)
        lineTo(13f, 18f)
    }
}.build()

private val PwdGenSvg = ImageVector.Builder(
    name = "PwdGen", defaultWidth = 16.dp, defaultHeight = 16.dp,
    viewportWidth = 16f, viewportHeight = 16f
).apply {
    path(fill = null, stroke = SolidColor(LinkBlue), strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(5.5f, 5.5f); lineTo(3f, 8f); lineTo(5.5f, 10.5f)
    }
    path(fill = null, stroke = SolidColor(LinkBlue), strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(10.5f, 5.5f); lineTo(13f, 8f); lineTo(10.5f, 10.5f)
    }
    path(fill = null, stroke = SolidColor(LinkBlue), strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        // circle center (8,8) radius 6.5, approximated with four cubic beziers
        moveTo(8f, 1.5f)
        curveTo(11.6f, 1.5f, 14.5f, 4.4f, 14.5f, 8f)
        curveTo(14.5f, 11.6f, 11.6f, 14.5f, 8f, 14.5f)
        curveTo(4.4f, 14.5f, 1.5f, 11.6f, 1.5f, 8f)
        curveTo(1.5f, 4.4f, 4.4f, 1.5f, 8f, 1.5f)
        close()
    }
}.build()

private val CheckSvg = ImageVector.Builder(
    name = "Check", defaultWidth = 14.dp, defaultHeight = 10.dp,
    viewportWidth = 14f, viewportHeight = 10f
).apply {
    path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2.2f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(1f, 5f); lineTo(5f, 9f); lineTo(13f, 1f)
    }
}.build()

private val ChevronSvg = ImageVector.Builder(
    name = "ChevronRight", defaultWidth = 12.dp, defaultHeight = 12.dp,
    viewportWidth = 12f, viewportHeight = 12f
).apply {
    path(fill = null, stroke = SolidColor(TextPlaceholder), strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(4f, 2f); lineTo(8f, 6f); lineTo(4f, 10f)
    }
}.build()

@Composable
fun AddAccountScreen(
    onNavigateBack: () -> Unit,
    onSaveAccount: (name: String, subtitle: String, password: String, notes: String, color: Color, category: String) -> Unit,
    editAccount: Account? = null,
    modifier: Modifier = Modifier,
    viewModel: AddAccountViewModel = vm(
        factory = AddAccountViewModel.Factory(onNavigateBack, onSaveAccount, editAccount)
    )
) {
    val context = LocalContext.current
    val name by viewModel.name.collectAsState()
    val subtitle by viewModel.subtitle.collectAsState()
    val password by viewModel.password.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val selectedColor by viewModel.selectedColor.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val passwordVisible by viewModel.passwordVisible.collectAsState()
    val showPasswordGenerator by viewModel.showPasswordGenerator.collectAsState()
    val showCategoryPicker by viewModel.showCategoryDropdown.collectAsState()
    val saveError by viewModel.saveError.collectAsState()
    val categories = remember { CategoryManager.getCategories() }

    LaunchedEffect(saveError) {
        saveError?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearSaveError()
        }
    }

    ErrorBoundary {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.screenBackground)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // ── Nav Bar ──
                NavBar(
                    title = "编辑/添加账号",
                    onBackClick = onNavigateBack
                )

                // ── Scrollable Content ──
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(modifier = Modifier.height(10.dp))
                    // ── Form Card ──
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 16.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.formCardBackground,
                        shadowElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            // 名称
                            FormRow(
                                label = "名称",
                                value = name,
                                placeholder = "请输入名称",
                                onValueChange = { viewModel.updateName(it) }
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = SeparatorColor)

                            // 账号/用户名
                            FormRow(
                                label = "账号/用户名",
                                value = subtitle,
                                placeholder = "请输入账号或用户名",
                                onValueChange = { viewModel.updateSubtitle(it) }
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = SeparatorColor)

                            // 密码 (with eye toggle + password generator link)
                            PasswordSection(
                                password = password,
                                passwordVisible = passwordVisible,
                                onPasswordChange = { viewModel.updatePassword(it) },
                                onToggleVisibility = { viewModel.togglePasswordVisibility() },
                                onOpenGenerator = { viewModel.openPasswordGenerator() }
                            )

                            HorizontalDivider(thickness = 0.5.dp, color = SeparatorColor)

                            // 分类
                            CategoryRow(
                                selectedCategory = selectedCategory,
                                onClick = { viewModel.openCategoryDropdown() }
                            )

                            HorizontalDivider(thickness = 0.5.dp, color = SeparatorColor)

                            // 颜色
                            ColorRow(
                                colors = htmlColorList,
                                selectedColor = selectedColor,
                                onColorSelected = { viewModel.updateColor(it) }
                            )

                            HorizontalDivider(thickness = 0.5.dp, color = SeparatorColor)

                            // 备注
                            NotesRow(
                                value = notes,
                                placeholder = "请输入备注（可选）",
                                onValueChange = { viewModel.updateNotes(it) }
                            )
                        }
                    }

                    // ── Button Container ──
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 16.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.formCardBackground,
                        shadowElevation = 0.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 20.dp)
                        ) {
                            Button(
                                onClick = { viewModel.save() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LinkBlue,
                                    contentColor = Color.White
                                )
                            ) {
                                Text(
                                    text = "保存修改",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.2).sp,
                                    lineHeight = 22.sp
                                )
                            }
                        }
                    }

                    // ── Bottom Safe Area ──
                    Box(modifier = Modifier.height(34.dp))
                }
            }
        }
    }

    // ── Category Picker Dialog (iOS style) ──
    if (showCategoryPicker) {
        Dialog(
            onDismissRequest = { viewModel.closeCategoryDropdown() }
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.formCardBackground,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Title
                    Text(
                        text = "选择分类",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        textAlign = TextAlign.Center
                    )

                    HorizontalDivider(thickness = 0.5.dp, color = SeparatorColor)

                    // Category items
                    Column {
                        categories.forEachIndexed { index, cat ->
                            val isLast = index == categories.lastIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.selectCategory(cat) }
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = cat,
                                    fontSize = 16.sp,
                                    color = TextPrimary
                                )
                                if (cat == selectedCategory) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = LinkBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (!isLast) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = SeparatorColor,
                                    modifier = Modifier.padding(start = 20.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = SeparatorColor)

                    // Cancel button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.closeCategoryDropdown() }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "取消",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LinkBlue
                        )
                    }
                }
            }
        }
    }

    // ── Password Generator Dialog ──
    if (showPasswordGenerator) {
        PasswordGeneratorDialog(
            onDismiss = { viewModel.closePasswordGenerator() },
            onPasswordSelected = { pwd -> viewModel.setGeneratedPassword(pwd) },
            initialPassword = password
        )
    }
}

// ── Navigation Bar ──
//  Height: 44px, bg: white, bottom border: 0.5px solid #E5E5EA
//  Back button: 44x44, absolute left 8px, SVG arrow #007AFF
//  Title: 17px/600/#1C1C1E, centered
@Composable
private fun NavBar(title: String, onBackClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(88.dp)
            .background(MaterialTheme.colorScheme.formCardBackground)
    ) {
        // Back button
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 8.dp, y = 10.dp)
                .size(44.dp)
                .clickable(onClick = onBackClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = ArrowBackSvg,
                contentDescription = "返回",
                tint = Color.Unspecified,
                modifier = Modifier.size(20.dp)
            )
        }

        // Title
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            letterSpacing = (-0.2).sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 10.dp)
        )

        // Bottom border
        HorizontalDivider(
            modifier = Modifier.align(Alignment.BottomCenter),
            thickness = 0.5.dp,
            color = SeparatorColor
        )
    }
}

// ── Form Input Row (name, username) ──
//  Padding: 12px top & bottom | Label: 13px/400/#6D6D72, mb 4px
//  Input: 16px/400/#1C1C1E, transparent bg, no border
//  Placeholder: 16px/400/#C7C7CD
@Composable
private fun FormRow(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit
) {
    Column(modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
            color = TextSecondary,
            letterSpacing = (-0.1).sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = TextStyle(
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                color = TextPrimary,
                letterSpacing = (-0.2).sp,
                lineHeight = 22.sp
            ),
            cursorBrush = SolidColor(LinkBlue),
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            color = TextPlaceholder,
                            letterSpacing = (-0.2).sp,
                            lineHeight = 22.sp
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

// ── Password Section ──
//  Padding: 12px top, 6px bottom | Eye icon: 24x24 container, 20x20 SVG, #8E8E93
//  Password generator link: 14px/#007AFF, icon 16x16, margin-top 6px
@Composable
private fun PasswordSection(
    password: String,
    passwordVisible: Boolean,
    onPasswordChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    onOpenGenerator: () -> Unit
) {
    Column(modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)) {
        Text(
            text = "密码",
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
            color = TextSecondary,
            letterSpacing = (-0.1).sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            BasicTextField(
                value = password,
                onValueChange = onPasswordChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    color = TextPrimary,
                    letterSpacing = (-0.2).sp,
                    lineHeight = 22.sp
                ),
                cursorBrush = SolidColor(LinkBlue),
                decorationBox = { innerTextField ->
                    Box {
                        if (password.isEmpty()) {
                            Text(
                                text = "请输入密码",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Normal,
                                color = TextPlaceholder,
                                letterSpacing = (-0.2).sp,
                                lineHeight = 22.sp
                            )
                        }
                        innerTextField()
                    }
                },
                visualTransformation = if (!passwordVisible)
                    PasswordVisualTransformation() else VisualTransformation.None
            )

            // Eye toggle button
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clickable(onClick = onToggleVisibility),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (passwordVisible)
                        Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = null,
                    tint = EyeColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Password generator link
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.clickable(onClick = onOpenGenerator),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = PwdGenSvg,
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "密码生成器",
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = LinkBlue,
                letterSpacing = (-0.2).sp,
                lineHeight = 20.sp
            )
        }
    }
}

// ── Category Select Row ──
//  Flex row: label "分类" left, value + arrow right
//  Padding: 12px top & bottom
@Composable
private fun CategoryRow(
    selectedCategory: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "分类",
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
            color = TextSecondary,
            letterSpacing = (-0.1).sp,
            lineHeight = 18.sp
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = selectedCategory,
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal,
            color = TextPrimary,
            letterSpacing = (-0.2).sp,
            lineHeight = 22.sp
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = ChevronSvg,
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(18.dp)
        )
    }
}

// ── Color Selection Row ──
//  Label: "颜色" | 6 circles: 32x32, gap 14dp
//  Selected circle shows white checkmark SVG
@Composable
private fun ColorRow(
    colors: List<Color>,
    selectedColor: Color,
    onColorSelected: (Color) -> Unit
) {
    Column(modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)) {
        Text(
            text = "颜色",
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
            color = TextSecondary,
            letterSpacing = (-0.1).sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            colors.forEach { color ->
                val isSelected = color == selectedColor
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(color)
                        .clickable { onColorSelected(color) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = CheckSvg,
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

// ── Notes Textarea Row ──
//  Same font as inputs | min-height: 44px
@Composable
private fun NotesRow(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit
) {
    Column(modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)) {
        Text(
            text = "备注",
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
            color = TextSecondary,
            letterSpacing = (-0.1).sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp),
            textStyle = TextStyle(
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                color = TextPrimary,
                letterSpacing = (-0.2).sp,
                lineHeight = 22.sp
            ),
            cursorBrush = SolidColor(LinkBlue),
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            color = TextPlaceholder,
                            letterSpacing = (-0.2).sp,
                            lineHeight = 22.sp
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}
