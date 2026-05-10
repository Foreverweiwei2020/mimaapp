package com.example.myapplication.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel as vm
import com.example.myapplication.data.Account
import com.example.myapplication.data.CategoryManager
import com.example.myapplication.ui.components.ErrorBoundary
import com.example.myapplication.ui.components.PasswordGeneratorDialog
import com.example.myapplication.ui.theme.*
import com.example.myapplication.Strings
import com.example.myapplication.ui.viewmodel.AddAccountViewModel

private val themeColors = listOf(
    Color(0xFF2577FF), Color(0xFF17C3D8), Color(0xFF50B870),
    Color(0xFFFFC133), Color(0xFFFF9533), Color(0xFFFF4444),
    Color(0xFF9955DD), Color(0xFFA8ADB8)
)

@OptIn(ExperimentalMaterial3Api::class)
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
    val colors = if (isSystemInDarkTheme()) DarkColorsImpl() else LightColorsImpl()

    val name by viewModel.name.collectAsState()
    val subtitle by viewModel.subtitle.collectAsState()
    val password by viewModel.password.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val selectedColor by viewModel.selectedColor.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val passwordVisible by viewModel.passwordVisible.collectAsState()
    val showPasswordGenerator by viewModel.showPasswordGenerator.collectAsState()
    val showCategoryDropdown by viewModel.showCategoryDropdown.collectAsState()
    val saveError by viewModel.saveError.collectAsState()
    val categories = remember { CategoryManager.getCategories() }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("", text))
        Toast.makeText(context, Strings.get(context, "toast_copied_password"), Toast.LENGTH_SHORT).show()
    }

    ErrorBoundary {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(colors.background)
                .verticalScroll(rememberScrollState())
                .padding(top = 100.dp, start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            NavbarSection(
                isEditMode = viewModel.isEditMode,
                context = context,
                onBackClick = onNavigateBack,
                colors = colors
            )

            Spacer(modifier = Modifier.height(20.dp))

            CardSection(
                name = name, onNameChange = { viewModel.updateName(it) },
                subtitle = subtitle, onSubtitleChange = { viewModel.updateSubtitle(it) },
                password = password, onPasswordChange = { viewModel.updatePassword(it) },
                passwordVisible = passwordVisible,
                onTogglePasswordVisibility = { viewModel.togglePasswordVisibility() },
                onCopyUsername = { copyToClipboard(subtitle) },
                onCopyPassword = { copyToClipboard(password) },
                onOpenPasswordGenerator = { viewModel.openPasswordGenerator() },
                selectedCategory = selectedCategory,
                showCategoryDropdown = showCategoryDropdown,
                categories = categories,
                onCategoryDropdownToggle = {
                    if (showCategoryDropdown) viewModel.closeCategoryDropdown() else viewModel.openCategoryDropdown()
                },
                onCategorySelect = { viewModel.selectCategory(it) },
                selectedColor = selectedColor,
                onColorSelect = { viewModel.updateColor(it) },
                saveError = saveError,
                isFormValid = viewModel.isFormValid,
                isEditMode = viewModel.isEditMode,
                context = context,
                onSave = { viewModel.save() },
                colors = colors
            )
        }
    }

    if (showPasswordGenerator) {
        PasswordGeneratorDialog(
            onDismiss = { viewModel.closePasswordGenerator() },
            onPasswordSelected = { pwd -> viewModel.setGeneratedPassword(pwd) },
            initialPassword = password
        )
    }
}

@Composable
private fun NavbarSection(
    isEditMode: Boolean,
    context: Context,
    onBackClick: () -> Unit,
    colors: Any
) {
    val c = colors as DynamicColors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(c.iconBack)
                .clickable { onBackClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = Strings.get(context, "action_back"),
                tint = c.iconBackTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = if (isEditMode) Strings.get(context, "screen_edit_account") else Strings.get(context, "screen_add_account"),
                color = c.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = Strings.get(context, "screen_add_account_hint"),
                color = c.textSecondary,
                fontSize = 13.sp
            )
        }
    }
}

private interface DynamicColors {
    val background: Color
    val surface: Color
    val surfaceBorder: Color
    val textPrimary: Color
    val textSecondary: Color
    val textPlaceholder: Color
    val iconBack: Color
    val iconBackTint: Color
    val buttonText: Color
    val generatorSurface: Color
    val generatorBorder: Color
}

private class DarkColorsImpl : DynamicColors {
    override val background = Color(0xFF111111)
    override val surface = Color(0xFF1C1C1C)
    override val surfaceBorder = Color(0xFF2E2E2E)
    override val textPrimary = Color(0xFFFFFFFF)
    override val textSecondary = Color(0xFF8E98A3)
    override val textPlaceholder = Color(0xFF5A6270)
    override val iconBack = Color(0xFF2E2E2E)
    override val iconBackTint = Color(0xFF8E98A3)
    override val buttonText = Color(0xFFFFFFFF)
    override val generatorSurface = Color(0xFF1A2744)
    override val generatorBorder = Color(0xFF2D4A8C)
}

private class LightColorsImpl : DynamicColors {
    override val background = Color(0xFFFFFFFF)
    override val surface = Color(0xFFFFFFFF)
    override val surfaceBorder = Color(0xFFE5E7EB)
    override val textPrimary = Color(0xFF1A1A1A)
    override val textSecondary = Color(0xFF8E98A3)
    override val textPlaceholder = Color(0xFFB8BDC5)
    override val iconBack = Color(0xFFF1F5F9)
    override val iconBackTint = Color(0xFF475569)
    override val buttonText = Color(0xFFFFFFFF)
    override val generatorSurface = Color(0xFFF0F6FF)
    override val generatorBorder = Color(0xFF2577FF)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardSection(
    name: String, onNameChange: (String) -> Unit,
    subtitle: String, onSubtitleChange: (String) -> Unit,
    password: String, onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean, onTogglePasswordVisibility: () -> Unit,
    onCopyUsername: () -> Unit, onCopyPassword: () -> Unit,
    onOpenPasswordGenerator: () -> Unit,
    selectedCategory: String, showCategoryDropdown: Boolean,
    categories: List<String>,
    onCategoryDropdownToggle: () -> Unit, onCategorySelect: (String) -> Unit,
    selectedColor: Color, onColorSelect: (Color) -> Unit,
    saveError: String?, isFormValid: Boolean, isEditMode: Boolean,
    context: Context, onSave: () -> Unit,
    colors: Any
) {
    val c = colors as DynamicColors
    val isDark = isSystemInDarkTheme()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = c.surface,
        shadowElevation = if (isDark) 0.dp else 2.dp,
        border = if (isDark) androidx.compose.foundation.BorderStroke(1.dp, c.surfaceBorder) else null
    ) {
        Column(modifier = Modifier.padding(20.dp, 20.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            FormRow(
                label = Strings.get(context, "field_account_name"),
                subLabel = Strings.get(context, "field_account_name_hint"),
                colors = c
            ) {
                CompactTextField(
                    value = name, onValueChange = onNameChange,
                    placeholder = Strings.get(context, "field_account_name_hint"),
                    colors = c
                )
            }
            FormRow(label = Strings.get(context, "field_username"), colors = c) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactTextField(
                        value = subtitle, onValueChange = onSubtitleChange,
                        placeholder = Strings.get(context, "field_username_hint"),
                        colors = c, modifier = Modifier.weight(1f)
                    )
                    CompactCopyButton(onClick = onCopyUsername, colors = c)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactLabel(Strings.get(context, "field_password"), c)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactTextField(
                        value = password, onValueChange = onPasswordChange,
                        placeholder = Strings.get(context, "password_placeholder"),
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = onTogglePasswordVisibility, modifier = Modifier.size(28.dp)) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(onClick = onCopyPassword, modifier = Modifier.size(28.dp)) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy, contentDescription = null,
                                        tint = Color(0xFF2577FF), modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        colors = c, modifier = Modifier.weight(1f)
                    )
                }
                CompactGeneratorButton(onClick = onOpenPasswordGenerator, context = context, colors = c)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactLabel(Strings.get(context, "field_category"), c)
                Box {
                    ExposedDropdownMenuBox(
                        expanded = showCategoryDropdown,
                        onExpandedChange = { onCategoryDropdownToggle() }
                    ) {
                        OutlinedTextField(
                            value = selectedCategory, onValueChange = {},
                            readOnly = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 30.dp)
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showCategoryDropdown) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF2577FF),
                                unfocusedBorderColor = c.surfaceBorder,
                                focusedTextColor = c.textPrimary,
                                unfocusedTextColor = c.textPrimary,
                                focusedPlaceholderColor = c.textPlaceholder,
                                unfocusedPlaceholderColor = c.textPlaceholder
                            ),
                            shape = RoundedCornerShape(8.dp),
                            textStyle = LocalTextStyle.current.copy(fontSize = 14.sp, color = c.textPrimary),
                            singleLine = true
                        )
                        ExposedDropdownMenu(
                            expanded = showCategoryDropdown,
                            onDismissRequest = { onCategoryDropdownToggle() }
                        ) {
                            val textColor = c.textPrimary
                            categories.forEach { category ->
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(modifier = Modifier.size(7.dp).clip(RoundedCornerShape(2.dp)).background(CategoryManager.getCategoryColor(category)))
                                            Text(category, fontSize = 14.sp, color = textColor)
                                        }
                                    },
                                    onClick = { onCategorySelect(category) },
                                    trailingIcon = if (category == selectedCategory) {
                                        { Icon(Icons.Filled.Check, null, tint = Color(0xFF2577FF), modifier = Modifier.size(16.dp)) }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactLabel(Strings.get(context, "field_color"), c)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    themeColors.forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(if (color == selectedColor) Modifier.border(2.dp, Color(0xFF2577FF), CircleShape) else Modifier)
                                .clickable { onColorSelect(color) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (color == selectedColor) {
                                Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
            if (saveError != null) {
                Text(text = saveError, color = Color(0xFFFF4B4B), fontSize = 12.sp)
            }
            Button(
                onClick = onSave, enabled = isFormValid,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2577FF),
                    disabledContainerColor = Color(0xFF3D4450)
                )
            ) {
                Text(
                    text = if (isEditMode) Strings.get(context, "action_save_changes") else Strings.get(context, "action_save"),
                    color = c.buttonText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CompactLabel(text: String, colors: DynamicColors) {
    Text(text = text, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun FormRow(
    label: String,
    subLabel: String? = null,
    colors: DynamicColors,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CompactLabel(label, colors)
        if (subLabel != null) {
            Text(text = subLabel, color = colors.textSecondary, fontSize = 12.sp)
        }
        content()
    }
}

@Composable
private fun CompactTextField(
    value: String, onValueChange: (String) -> Unit, placeholder: String,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailingIcon: @Composable (() -> Unit)? = null,
    colors: DynamicColors
) {
    Box(modifier = modifier.defaultMinSize(minHeight = 30.dp).wrapContentHeight(Alignment.CenterVertically)) {
        OutlinedTextField(
            value = value, onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(text = placeholder, color = colors.textPlaceholder, fontSize = 14.sp) },
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            trailingIcon = trailingIcon,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF2577FF),
                unfocusedBorderColor = colors.surfaceBorder,
                cursorColor = Color(0xFF2577FF),
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                focusedPlaceholderColor = colors.textPlaceholder,
                unfocusedPlaceholderColor = colors.textPlaceholder
            ),
            shape = RoundedCornerShape(8.dp),
            textStyle = LocalTextStyle.current.copy(fontSize = 14.sp, color = colors.textPrimary),
            singleLine = true
        )
    }
}

@Composable
private fun CompactCopyButton(onClick: () -> Unit, colors: DynamicColors) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(44.dp),
        shape = RoundedCornerShape(8.dp),
        color = colors.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.surfaceBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.ContentCopy, contentDescription = null,
                tint = Color(0xFF2577FF), modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CompactGeneratorButton(onClick: () -> Unit, context: Context, colors: DynamicColors) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(40.dp),
        shape = RoundedCornerShape(8.dp),
        color = colors.generatorSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.generatorBorder)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(
                imageVector = Icons.Filled.Refresh, contentDescription = null,
                tint = Color(0xFF2577FF), modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = Strings.get(context, "action_generate_password"),
                color = Color(0xFF2577FF), fontSize = 14.sp, fontWeight = FontWeight.Medium
            )
        }
    }
}
