package com.example.myapplication.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.AccountManager
import com.example.myapplication.data.AppBiometricManager
import com.example.myapplication.data.AutoBackupScheduler
import com.example.myapplication.data.BackupManager
import com.example.myapplication.data.CategoryManager
import com.example.myapplication.data.ExportManager
import com.example.myapplication.data.FtpManager
import com.example.myapplication.data.ThemeManager
import com.example.myapplication.data.ThemeMode
import com.example.myapplication.ui.components.ErrorBoundary
import com.example.myapplication.ui.theme.*
import com.example.myapplication.Strings
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToFtpSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showThemeDialog by remember { mutableStateOf(false) }
    var showCategoryManager by remember { mutableStateOf(false) }
    var showBackupManager by remember { mutableStateOf(false) }
    var showBackupIntervalDialog by remember { mutableStateOf(false) }
    var showAboutBackupDialog by remember { mutableStateOf(false) }
    var isBackingUp by remember { mutableStateOf(false) }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var biometricEnabled by remember { mutableStateOf(AppBiometricManager.isBiometricEnabled) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { selectedUri ->
            scope.launch {
                val bytesResult = ExportManager.exportToJsonBytes(ExportManager.ExportOptions())
                if (bytesResult.isSuccess) {
                    context.contentResolver.openOutputStream(selectedUri)?.use { os ->
                        os.write(bytesResult.getOrNull() ?: return@launch)
                    }
                    Toast.makeText(context, Strings.get(context, "dialog_backup_success"), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, Strings.get(context, "dialog_backup_failed", bytesResult.exceptionOrNull()?.message ?: "Unknown error"), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    ErrorBoundary {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = Strings.get(context, "screen_settings"),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = Strings.get(context, "action_back")
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { paddingValues ->
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SettingsItem(
                    icon = Icons.Filled.DarkMode,
                    title = Strings.get(context, "settings_theme_mode"),
                    subtitle = when (ThemeManager.themeMode) {
                        ThemeMode.SYSTEM -> Strings.get(context, "theme_system")
                        ThemeMode.LIGHT -> Strings.get(context, "theme_light")
                        ThemeMode.DARK -> Strings.get(context, "theme_dark")
                    },
                    onClick = { showThemeDialog = true }
                )

                SettingsItem(
                    icon = Icons.Filled.Fingerprint,
                    title = Strings.get(context, "settings_biometric_unlock"),
                    subtitle = Strings.get(context, "settings_biometric_subtitle"),
                    onClick = {
                        biometricEnabled = !biometricEnabled
                        AppBiometricManager.setBiometricEnabled(biometricEnabled)
                    },
                    trailing = {
                        Switch(
                            checked = biometricEnabled,
                            onCheckedChange = { enabled ->
                                biometricEnabled = enabled
                                AppBiometricManager.setBiometricEnabled(enabled)
                            }
                        )
                    }
                )

                SettingsItem(
                    icon = Icons.Filled.Folder,
                    title = Strings.get(context, "settings_manage_backups"),
                    subtitle = Strings.get(context, "settings_backup_count", BackupManager.backupCount),
                    onClick = { showBackupManager = true }
                )
                SettingsItem(
                    icon = Icons.Filled.Info,
                    title = Strings.get(context, "settings_about_backup"),
                    subtitle = "",
                    onClick = { showAboutBackupDialog = true }
                )

                SettingsItem(
                    icon = Icons.Filled.Cloud,
                    title = Strings.get(context, "settings_ftp"),
                    subtitle = if (FtpManager.isFtpEnabled) Strings.get(context, "settings_ftp_enabled") else Strings.get(context, "settings_ftp_enabled_subtitle"),
                    onClick = onNavigateToFtpSettings
                )

                SettingsItem(
                    icon = Icons.Filled.Category,
                    title = Strings.get(context, "settings_my_categories"),
                    subtitle = "${CategoryManager.getCategories().size} ${Strings.get(context, "settings_categories_count")}",
                    onClick = { showCategoryManager = true }
                )

                SettingsItem(
                    icon = Icons.Filled.Info,
                    title = Strings.get(context, "settings_version"),
                    subtitle = Strings.get(context, "version_number"),
                    onClick = {}
                )
            }
        }
    }

    LaunchedEffect(backupMessage) {
        backupMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            backupMessage = null
        }
    }

    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentMode = ThemeManager.themeMode,
            onDismiss = { showThemeDialog = false },
            onModeSelected = { mode ->
                ThemeManager.themeMode = mode
                showThemeDialog = false
            }
        )
    }

    if (showCategoryManager) {
        CategoryManagerDialog(
            onDismiss = { showCategoryManager = false }
        )
    }

    if (showBackupManager) {
        BackupManagerDialog(
            onDismiss = { showBackupManager = false }
        )
    }

    if (showBackupIntervalDialog) {
        BackupIntervalDialog(
            currentInterval = BackupManager.backupIntervalHours,
            onDismiss = { showBackupIntervalDialog = false },
            onIntervalSelected = { hours ->
                BackupManager.backupIntervalHours = hours
                if (BackupManager.isAutoBackupEnabled) {
                    AutoBackupScheduler.scheduleAutoBackup(context, hours)
                }
                showBackupIntervalDialog = false
            }
        )
    }

    if (showAboutBackupDialog) {
        AboutBackupDialog(
            onDismiss = { showAboutBackupDialog = false }
        )
    }
}

@Composable
private fun BackupManagerDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var backupFiles by remember { mutableStateOf(BackupManager.getBackupFiles()) }
    var selectedBackup by remember { mutableStateOf<File?>(null) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var restoreMessage by remember { mutableStateOf<String?>(null) }
    var isDeleteAction by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = Strings.get(context, "settings_manage_backups"),
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp
            )
        },
        text = {
            if (backupFiles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = Strings.get(context, "settings_backup_empty"),
                        color = Slate400,
                        fontSize = 14.sp
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    backupFiles.forEach { file ->
                        val fileName = file.name.removeSuffix(".json")
                        val fileSizeKB = file.length() / 1024
                        val fileSizeFormatted = if (fileSizeKB >= 1024) {
                            String.format("%.1f MB", fileSizeKB / 1024.0)
                        } else {
                            "$fileSizeKB KB"
                        }
                        val fileDate = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
                            .format(java.util.Date(file.lastModified()))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = fileName,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "$fileDate ($fileSizeFormatted)",
                                    fontSize = 11.sp,
                                    color = Slate400
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = {
                                        selectedBackup = file
                                        isDeleteAction = false
                                        showRestoreConfirm = true
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Restore,
                                        contentDescription = Strings.get(context, "action_restore"),
                                        tint = Brand500,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        selectedBackup = file
                                        isDeleteAction = true
                                        showRestoreConfirm = true
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = Strings.get(context, "action_delete"),
                                        tint = Color(0xFFFF4B4B),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(Strings.get(context, "action_close"), color = Slate400)
            }
        },
        dismissButton = {}
    )

    if (showRestoreConfirm && selectedBackup != null) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            title = { Text(Strings.get(context, if (isDeleteAction) "dialog_delete_backup_title" else "dialog_restore_title")) },
            text = { Text(Strings.get(context, if (isDeleteAction) "dialog_delete_backup_message" else "dialog_restore_message")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (isDeleteAction) {
                            BackupManager.deleteBackupFile(selectedBackup!!)
                            backupFiles = BackupManager.getBackupFiles()
                        } else {
                            scope.launch {
                                val result = BackupManager.restoreFromBackupInternal(selectedBackup!!)
                                if (result.isSuccess) {
                                    restoreMessage = Strings.get(context, "dialog_restore_success", result.getOrNull() ?: 0)
                                } else {
                                    restoreMessage = Strings.get(context, "dialog_restore_failed", result.exceptionOrNull()?.message ?: "Unknown error")
                                }
                            }
                        }
                        showRestoreConfirm = false
                        selectedBackup = null
                    }
                ) {
                    Text(
                        Strings.get(context, if (isDeleteAction) "action_delete" else "action_restore"),
                        color = if (isDeleteAction) Color(0xFFFF4B4B) else Brand500
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) {
                    Text(Strings.get(context, "action_close"))
                }
            }
        )
    }

    LaunchedEffect(restoreMessage) {
        restoreMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            restoreMessage = null
            onDismiss()
        }
    }
}

@Composable
private fun BackupIntervalDialog(
    currentInterval: Int,
    onDismiss: () -> Unit,
    onIntervalSelected: (Int) -> Unit
) {
    val context = LocalContext.current
    val intervals = listOf(
        6 to Strings.get(context, "settings_backup_interval_6h"),
        12 to Strings.get(context, "settings_backup_interval_12h"),
        24 to Strings.get(context, "settings_backup_interval_24h"),
        48 to Strings.get(context, "settings_backup_interval_48h"),
        168 to Strings.get(context, "settings_backup_interval_168h")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = Strings.get(context, "dialog_select_backup_interval"),
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                intervals.forEach { (hours, label) ->
                    val isSelected = currentInterval == hours
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) Brand500.copy(alpha = 0.1f) else Color.Transparent)
                            .clickable { onIntervalSelected(hours) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) Brand500 else Slate700,
                            fontSize = 15.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Brand500,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(Strings.get(context, "action_close"), color = Slate400)
            }
        }
    )
}

@Composable
private fun AboutBackupDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = Color(0xFFFF9800),
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = Strings.get(context, "settings_about_backup"),
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp
            )
        },
        text = {
            Text(
                text = Strings.get(context, "settings_about_backup_message"),
                color = Slate600,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(Strings.get(context, "action_close"), color = Slate400)
            }
        },
        dismissButton = {}
    )
}

@Composable
private fun CategoryManagerDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var categories by remember { mutableStateOf(CategoryManager.getCategories()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<String?>(null) }
    var deletingCategory by remember { mutableStateOf<String?>(null) }

    val defaultCategoryNames = CategoryManager.defaultCategories.map { it.name }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Strings.get(context, "settings_my_categories"),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp
                )
                TextButton(onClick = { showAddDialog = true }) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = Brand500
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(Strings.get(context, "action_add"), color = Brand500)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { category ->
                    val color = CategoryManager.getCategoryColor(category)
                    val isDefault = defaultCategoryNames.contains(category)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(color)
                            )
                            Text(
                                text = category,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                            if (isDefault) {
                                Text(
                                    text = Strings.get(context, "category_default_tag"),
                                    fontSize = 10.sp,
                                    color = Slate400,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Slate200)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { editingCategory = category },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = Strings.get(context, "action_edit"),
                                    tint = Slate500,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { deletingCategory = category },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = Strings.get(context, "action_delete"),
                                    tint = Color(0xFFFF4B4B),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(Strings.get(context, "action_close"), color = Slate400)
            }
        },
        dismissButton = {}
    )

    if (showAddDialog) {
        CategoryAddDialog(
            existingCategories = categories,
            onDismiss = { showAddDialog = false },
            onCategoryAdded = { name ->
                if (CategoryManager.addCategory(name)) {
                    categories = CategoryManager.getCategories()
                }
            }
        )
    }

    if (editingCategory != null) {
        val categoryToRename = editingCategory!!
        CategoryRenameDialog(
            currentName = categoryToRename,
            existingCategories = categories,
            onDismiss = { editingCategory = null },
            onRenamed = { newName ->
                if (CategoryManager.renameCategory(categoryToRename, newName)) {
                    scope.launch {
                        AccountManager.renameAccountsCategory(categoryToRename, newName)
                        categories = CategoryManager.getCategories()
                    }
                }
                editingCategory = null
            }
        )
    }

    if (deletingCategory != null) {
        val categoryToDelete = deletingCategory!!
        AlertDialog(
            onDismissRequest = { deletingCategory = null },
            title = { Text(Strings.get(context, "dialog_delete_category_title")) },
            text = { Text(Strings.get(context, "dialog_delete_category_message", categoryToDelete)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            AccountManager.deleteAccountsByCategory(categoryToDelete)
                            CategoryManager.removeCategory(categoryToDelete)
                            categories = CategoryManager.getCategories()
                            deletingCategory = null
                        }
                    }
                ) {
                    Text(Strings.get(context, "action_delete"), color = Color(0xFFFF4B4B))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategory = null }) {
                    Text(Strings.get(context, "action_close"))
                }
            }
        )
    }
}

@Composable
private fun CategoryAddDialog(
    existingCategories: List<String>,
    onDismiss: () -> Unit,
    onCategoryAdded: (String) -> Unit
) {
    val context = LocalContext.current
    var newCategoryName by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val suggestedNames = listOf(
        Strings.get(context, "suggested_category_social"),
        Strings.get(context, "suggested_category_finance"),
        Strings.get(context, "suggested_category_work"),
        Strings.get(context, "suggested_category_shopping"),
        Strings.get(context, "suggested_category_entertainment"),
        Strings.get(context, "suggested_category_learning"),
        Strings.get(context, "suggested_category_travel"),
        Strings.get(context, "suggested_category_health"),
        Strings.get(context, "suggested_category_other")
    )
    val suggestedCategories = suggestedNames.filter { !existingCategories.contains(it) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = Strings.get(context, "dialog_add_category_title"),
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = {
                        newCategoryName = it
                        errorMessage = null
                    },
                    placeholder = { Text(Strings.get(context, "field_category_name_hint"), color = Slate400) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let {
                        { Text(it, color = Color(0xFFFF4B4B)) }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Brand500,
                        unfocusedBorderColor = Slate200
                    )
                )

                if (suggestedCategories.isNotEmpty()) {
                    Text(
                        text = Strings.get(context, "label_suggested_categories"),
                        color = Slate600,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestedCategories.take(6).forEach { suggestion ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Slate100)
                                    .clickable { newCategoryName = suggestion }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = Brand500
                                    )
                                    Text(
                                        text = suggestion,
                                        color = Slate600,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = newCategoryName.trim()
                    when {
                        trimmed.isBlank() -> errorMessage = Strings.get(context, "validation_category_empty")
                        existingCategories.any { it.equals(trimmed, ignoreCase = true) } -> errorMessage = Strings.get(context, "validation_category_exists")
                        else -> {
                            onCategoryAdded(trimmed)
                            onDismiss()
                        }
                    }
                },
                enabled = newCategoryName.isNotBlank()
            ) {
                Text(Strings.get(context, "action_add"), color = if (newCategoryName.isNotBlank()) Brand500 else Slate400, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(Strings.get(context, "action_close"), color = Slate400)
            }
        }
    )
}

@Composable
private fun CategoryRenameDialog(
    currentName: String,
    existingCategories: List<String>,
    onDismiss: () -> Unit,
    onRenamed: (String) -> Unit
) {
    val context = LocalContext.current
    var newName by remember { mutableStateOf(currentName) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = Strings.get(context, "dialog_rename_category_title"),
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp
            )
        },
        text = {
            OutlinedTextField(
                value = newName,
                onValueChange = {
                    newName = it
                    errorMessage = null
                },
                placeholder = { Text(Strings.get(context, "field_category_name_hint"), color = Slate400) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                isError = errorMessage != null,
                supportingText = errorMessage?.let {
                    { Text(it, color = Color(0xFFFF4B4B)) }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Brand500,
                    unfocusedBorderColor = Slate200
                )
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = newName.trim()
                    when {
                        trimmed.isBlank() -> errorMessage = Strings.get(context, "validation_category_empty")
                        existingCategories.any { it.equals(trimmed, ignoreCase = true) && !it.equals(currentName, ignoreCase = true) } -> errorMessage = Strings.get(context, "validation_category_exists")
                        else -> {
                            onRenamed(trimmed)
                        }
                    }
                },
                enabled = newName.isNotBlank()
            ) {
                Text(Strings.get(context, "action_save"), color = if (newName.isNotBlank()) Brand500 else Slate400, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(Strings.get(context, "action_close"), color = Slate400)
            }
        }
    )
}

@Composable
private fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    trailing: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(enabled = !isLoading) { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Brand500,
                strokeWidth = 2.dp
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Brand500,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
        }
        if (!isLoading) {
            trailing()
        }
    }
}

@Composable
private fun ThemeSelectionDialog(
    currentMode: ThemeMode,
    onDismiss: () -> Unit,
    onModeSelected: (ThemeMode) -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = Strings.get(context, "dialog_select_theme_title"),
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ThemeOption(
                    icon = Icons.Filled.SettingsBrightness,
                    title = Strings.get(context, "theme_system"),
                    isSelected = currentMode == ThemeMode.SYSTEM,
                    onClick = { onModeSelected(ThemeMode.SYSTEM) }
                )
                ThemeOption(
                    icon = Icons.Filled.LightMode,
                    title = Strings.get(context, "theme_light"),
                    isSelected = currentMode == ThemeMode.LIGHT,
                    onClick = { onModeSelected(ThemeMode.LIGHT) }
                )
                ThemeOption(
                    icon = Icons.Filled.DarkMode,
                    title = Strings.get(context, "theme_dark"),
                    isSelected = currentMode == ThemeMode.DARK,
                    onClick = { onModeSelected(ThemeMode.DARK) }
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(Strings.get(context, "action_close"), color = Slate400)
            }
        }
    )
}

@Composable
private fun ThemeOption(
    icon: ImageVector,
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) Brand500.copy(alpha = 0.1f) else Color.Transparent)
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isSelected) Brand500 else Slate500,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            color = if (isSelected) Brand500 else Slate700,
            fontSize = 15.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
        )
        Spacer(modifier = Modifier.weight(1f))
        if (isSelected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = Brand500,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
