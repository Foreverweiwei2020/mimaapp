package com.example.myapplication.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.example.myapplication.Strings
import com.example.myapplication.data.BackupManager
import com.example.myapplication.data.FtpManager
import com.example.myapplication.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PrimaryBlue = Color(0xFF377DFF)
private val LightBlue = Color(0xFF4B8EF7)
private val DividerColor = Color(0xFFECECEC)
private val SuccessGreen = Color(0xFF54B46F)
private val BorderDash = Color(0xFFCFDCF8)
private val CloudBg = Color(0xFFEDF4FF)

@Composable
fun FtpSettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var ftpHost by remember { mutableStateOf(FtpManager.ftpHost) }
    var ftpPort by remember { mutableStateOf(if (FtpManager.ftpPort == 0) "21" else FtpManager.ftpPort.toString()) }
    var ftpUsername by remember { mutableStateOf(FtpManager.ftpUsername) }
    var ftpPassword by remember { mutableStateOf(FtpManager.ftpPassword) }
    var ftpRemotePath by remember { mutableStateOf(FtpManager.ftpRemotePath) }
    var isFtpEnabled by remember { mutableStateOf(FtpManager.isFtpEnabled) }
    var isConfigExpanded by remember { mutableStateOf(false) }
    var isBackupExpanded by remember { mutableStateOf(false) }
    var isCloudFilesExpanded by remember { mutableStateOf(false) }

    var isTesting by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var isBackingUp by remember { mutableStateOf(false) }
    var backupResult by remember { mutableStateOf<FtpBackupResult?>(null) }
    var showPassword by remember { mutableStateOf(false) }

    var isLoadingCloudFiles by remember { mutableStateOf(false) }
    var cloudFiles by remember { mutableStateOf<List<FtpManager.RemoteFile>>(emptyList()) }
    var cloudFilesError by remember { mutableStateOf<String?>(null) }
    var downloadingFile by remember { mutableStateOf<String?>(null) }
    var showRestoreDialog by remember { mutableStateOf<FtpManager.RemoteFile?>(null) }
    var restoreMessage by remember { mutableStateOf<String?>(null) }

    val saveConfig = {
        FtpManager.ftpHost = ftpHost.trim()
        FtpManager.ftpPort = ftpPort.toIntOrNull() ?: 21
        FtpManager.ftpUsername = ftpUsername.trim()
        FtpManager.ftpPassword = ftpPassword
        FtpManager.ftpRemotePath = ftpRemotePath.trim().ifEmpty { "/" }
        FtpManager.isFtpEnabled = isFtpEnabled
    }

    val loadCloudFiles: () -> Unit = {
        if (!FtpManager.isConfigured()) {
            cloudFilesError = "请先配置FTP服务器"
            cloudFiles = emptyList()
        } else {
            saveConfig()
            isLoadingCloudFiles = true
            cloudFilesError = null
            scope.launch {
                val result = FtpManager.listRemoteFiles()
                isLoadingCloudFiles = false
                cloudFiles = result.getOrNull()?.filter { !it.isDirectory && it.name.endsWith(".bak") } ?: emptyList()
                cloudFilesError = result.exceptionOrNull()?.message
            }
        }
    }

    LaunchedEffect(Unit) {
        loadCloudFiles()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.screenBackground)
    ) {
        TopNavBar(
            title = "云端同步",
            onBack = onNavigateBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 40.dp)
        ) {
            EnableCard(
                isEnabled = isFtpEnabled,
                onToggle = {
                    isFtpEnabled = it
                    saveConfig()
                    if (it) {
                        isBackupExpanded = true
                    }
                }
            )

            FtpConfigCard(
                ftpHost = ftpHost,
                ftpPort = ftpPort,
                ftpUsername = ftpUsername,
                ftpPassword = ftpPassword,
                ftpRemotePath = ftpRemotePath,
                showPassword = showPassword,
                testResult = testResult,
                isTesting = isTesting,
                isExpanded = isConfigExpanded,
                onToggleExpand = { isConfigExpanded = !isConfigExpanded },
                onHostChange = { ftpHost = it },
                onPortChange = { ftpPort = it.filter { c -> c.isDigit() } },
                onUsernameChange = { ftpUsername = it },
                onPasswordChange = { ftpPassword = it },
                onRemotePathChange = { ftpRemotePath = it },
                onTogglePassword = { showPassword = !showPassword },
                onTestConnection = {
                    if (ftpHost.isBlank() || ftpUsername.isBlank()) {
                        testResult = Strings.get(context, "validation_fill_required")
                        return@FtpConfigCard
                    }
                    saveConfig()
                    isTesting = true
                    testResult = null
                    scope.launch {
                        val result = FtpManager.testConnection()
                        isTesting = false
                        testResult = if (result.isSuccess) {
                            Strings.get(context, "dialog_ftp_test_success")
                        } else {
                            Strings.get(context, "dialog_ftp_test_failed", result.exceptionOrNull()?.message ?: "Unknown error")
                        }
                    }
                }
            )

            BackupCard(
                isFtpEnabled = isFtpEnabled,
                isBackingUp = isBackingUp,
                backupResult = backupResult,
                isExpanded = isBackupExpanded,
                onToggleExpand = { isBackupExpanded = !isBackupExpanded },
                onBackup = {
                    saveConfig()
                    isBackingUp = true
                    backupResult = null
                    scope.launch {
                        val result = BackupManager.performBackupInternal()
                        isBackingUp = false
                        val backupStatus = if (result.isSuccess) {
                            val file = java.io.File(result.getOrNull() ?: "")
                            if (FtpManager.isFtpEnabled && FtpManager.isConfigured()) {
                                val uploadResult = FtpManager.uploadFile(file)
                                if (uploadResult.isSuccess) FtpBackupResult.SUCCESS else FtpBackupResult.FAILED
                            } else {
                                FtpBackupResult.SUCCESS
                            }
                        } else {
                            FtpBackupResult.FAILED
                        }
                        backupResult = backupStatus
                        if (backupStatus == FtpBackupResult.SUCCESS) {
                            isBackupExpanded = true
                            loadCloudFiles()
                        }
                    }
                }
            )

            CloudFilesCard(
                cloudFiles = cloudFiles,
                isLoading = isLoadingCloudFiles,
                error = cloudFilesError,
                downloadingFile = downloadingFile,
                isExpanded = isCloudFilesExpanded,
                onToggleExpand = { isCloudFilesExpanded = !isCloudFilesExpanded },
                onRefresh = loadCloudFiles,
                onDownload = { file ->
                    downloadingFile = file.name
                    scope.launch {
                        val tempFile = java.io.File(context.cacheDir, file.name)
                        val downloadResult = FtpManager.downloadFile(file.name, tempFile)
                        downloadingFile = null

                        if (downloadResult.isSuccess) {
                            showRestoreDialog = file
                        } else {
                            Toast.makeText(
                                context,
                                "下载失败: ${downloadResult.exceptionOrNull()?.message ?: "Unknown error"}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            )
        }
    }

    if (showRestoreDialog != null) {
        val file = showRestoreDialog!!
        AlertDialog(
            onDismissRequest = { showRestoreDialog = null },
            title = { Text("恢复备份") },
            text = { Text("确定要从云端恢复此备份吗？当前数据将被覆盖。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            val tempFile = java.io.File(context.cacheDir, file.name)
                            val restoreResult = BackupManager.restoreFromBackupInternal(tempFile)
                            tempFile.delete()
                            showRestoreDialog = null

                            if (restoreResult.isSuccess) {
                                restoreMessage = "恢复成功，已恢复 ${restoreResult.getOrNull() ?: 0} 条数据"
                            } else {
                                restoreMessage = "恢复失败: ${restoreResult.exceptionOrNull()?.message ?: "Unknown error"}"
                            }
                        }
                    }
                ) {
                    Text("恢复", color = PrimaryBlue, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = null }) {
                    Text("取消")
                }
            }
        )
    }

    LaunchedEffect(restoreMessage) {
        restoreMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            restoreMessage = null
        }
    }
}

@Composable
private fun TopNavBar(
    title: String,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(88.dp)
            .background(MaterialTheme.colorScheme.formCardBackground)
            .padding(top = 42.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 20.dp)
                .size(24.dp)
                .clickable { onBack() }
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(12.dp)
                    .offset(x = (-4).dp, y = 2.dp)
                    .border(
                        width = 3.dp,
                        color = Color(0xFF222222),
                        shape = RoundedCornerShape(1.dp)
                    )
            )
        }

        Text(
            text = title,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF111111),
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
private fun EnableCard(
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.formCardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp, 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudUpload,
                    contentDescription = null,
                    tint = LightBlue,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "启用 FTP 上传",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1E1E)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "备份完成后自动上传到 FTP 服务器",
                        fontSize = 13.sp,
                        color = Color(0xFF9CA3AF)
                    )
                }
            }
            FtpSwitch(
                checked = isEnabled,
                onCheckedChange = onToggle
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FtpSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = PrimaryBlue,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = Color(0xFFD1D5DB)
        )
    )
}

@Composable
private fun FtpConfigCard(
    ftpHost: String,
    ftpPort: String,
    ftpUsername: String,
    ftpPassword: String,
    ftpRemotePath: String,
    showPassword: Boolean,
    testResult: String?,
    isTesting: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onHostChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onRemotePathChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onTestConnection: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 0.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.formCardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp, 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onToggleExpand() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Dns,
                        contentDescription = null,
                        tint = LightBlue,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "FTP 服务器配置",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E1E1E)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "请填写 FTP 服务器的连接信息",
                            fontSize = 13.sp,
                            color = Color(0xFF9CA3AF)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(CloudBg)
                        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onToggleExpand() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "收起" else "展开",
                        tint = LightBlue,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(18.dp))

                InputRow(
                    icon = { InputIcon(icon = Icons.Filled.Language, label = "服务器地址") },
                    value = ftpHost,
                    onValueChange = onHostChange,
                    placeholder = "请输入服务器地址"
                )

                InputRow(
                    icon = { InputIcon(icon = Icons.Filled.Numbers, label = "端口") },
                    value = ftpPort,
                    onValueChange = onPortChange,
                    placeholder = "21"
                )

                InputRow(
                    icon = { InputIcon(icon = Icons.Filled.Person, label = "用户名") },
                    value = ftpUsername,
                    onValueChange = onUsernameChange,
                    placeholder = "请输入用户名"
                )

                PasswordInputRow(
                    value = ftpPassword,
                    onValueChange = onPasswordChange,
                    showPassword = showPassword,
                    onTogglePassword = onTogglePassword
                )

                InputRow(
                    icon = { InputIcon(icon = Icons.Filled.Folder, label = "远程目录") },
                    value = ftpRemotePath,
                    onValueChange = onRemotePathChange,
                    placeholder = "/json"
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onTestConnection,
                    enabled = !isTesting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "测试连接",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (testResult != null) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (testResult!!.startsWith("连接成功")) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = testResult!!,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (testResult!!.startsWith("连接成功")) SuccessGreen else Color(0xFFFF4B4B)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InputIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    Icon(
        imageVector = icon,
        contentDescription = label,
        tint = LightBlue,
        modifier = Modifier.size(16.dp)
    )
}

@Composable
private fun InputRow(
    icon: @Composable () -> Unit,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, DividerColor, RoundedCornerShape(14.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .width(92.dp)
                .padding(start = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = when {
                    placeholder.contains("地址") -> "服务器地址"
                    placeholder.contains("端口") -> "端口"
                    placeholder.contains("用户名") -> "用户名"
                    else -> "远程目录"
                },
                fontSize = 13.sp,
                color = Color(0xFF7A7A7A)
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(24.dp)
                .background(DividerColor)
        )

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            singleLine = true,
            placeholder = {
                Text(
                    text = placeholder,
                    fontSize = 14.sp,
                    color = Color(0xFF9CA3AF)
                )
            },
            textStyle = TextStyle(fontSize = 14.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent
            )
        )
    }
    Spacer(modifier = Modifier.height(14.dp))
}

@Composable
private fun PasswordInputRow(
    value: String,
    onValueChange: (String) -> Unit,
    showPassword: Boolean,
    onTogglePassword: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, DividerColor, RoundedCornerShape(14.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .width(92.dp)
                .padding(start = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "密码",
                tint = LightBlue,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "密码",
                fontSize = 15.sp,
                color = Color(0xFF7A7A7A)
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(24.dp)
                .background(DividerColor)
        )

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            singleLine = true,
            placeholder = {
                Text(
                    text = "请输入密码",
                    fontSize = 16.sp,
                    color = Color(0xFF9CA3AF)
                )
            },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = onTogglePassword) {
                    Icon(
                        imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (showPassword) "隐藏密码" else "显示密码",
                        tint = Color(0xFF9AA0A6),
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent
            )
        )
    }
    Spacer(modifier = Modifier.height(14.dp))
}

@Composable
private fun BackupCard(
    isFtpEnabled: Boolean,
    isBackingUp: Boolean,
    backupResult: FtpBackupResult?,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onBackup: () -> Unit
) {
    val buttonEnabled = isFtpEnabled && !isBackingUp

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.formCardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp, 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onToggleExpand() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Cloud,
                        contentDescription = null,
                        tint = LightBlue,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "立即备份",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E1E1E)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "手动执行数据备份并上传到 FTP",
                            fontSize = 13.sp,
                            color = Color(0xFF9CA3AF)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(CloudBg)
                        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onToggleExpand() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "收起" else "展开",
                        tint = LightBlue,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(28.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(138.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    color = BorderDash,
                                    shape = CircleShape
                                )
                                .clickable(enabled = buttonEnabled) { onBackup() },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(78.dp)
                                    .clip(CircleShape)
                                    .background(CloudBg),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    isBackingUp -> {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(40.dp),
                                            color = PrimaryBlue,
                                            strokeWidth = 3.dp
                                        )
                                    }
                                    backupResult == FtpBackupResult.SUCCESS -> {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "成功",
                                            tint = SuccessGreen,
                                            modifier = Modifier.size(48.dp)
                                        )
                                    }
                                    backupResult == FtpBackupResult.FAILED -> {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "失败",
                                            tint = Color(0xFFFF4B4B),
                                            modifier = Modifier.size(48.dp)
                                        )
                                    }
                                    else -> {
                                        CloudUploadIcon()
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        Text(
                            text = when {
                                isBackingUp -> "备份中..."
                                backupResult == FtpBackupResult.SUCCESS -> "备份成功"
                                backupResult == FtpBackupResult.FAILED -> "备份失败，点击重试"
                                !isFtpEnabled -> "请打开FTP开关"
                                else -> "点击上传备份"
                            },
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!isFtpEnabled && backupResult == null) Color(0xFF9CA3AF) else Color(0xFF2A2A2A)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = when {
                                isBackingUp -> "正在上传到 FTP 服务器"
                                backupResult == FtpBackupResult.SUCCESS -> "备份已保存"
                                !isFtpEnabled -> "打开开关后可上传到 FTP"
                                else -> "立即备份并上传到 FTP 服务器"
                            },
                            fontSize = 15.sp,
                            color = Color(0xFF9CA3AF)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudUploadIcon() {
    Box(
        modifier = Modifier.size(38.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.CloudUpload,
            contentDescription = null,
            tint = PrimaryBlue,
            modifier = Modifier.size(38.dp)
        )
    }
}

@Composable
private fun CloudFilesCard(
    cloudFiles: List<FtpManager.RemoteFile>,
    isLoading: Boolean,
    error: String?,
    downloadingFile: String?,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onRefresh: () -> Unit,
    onDownload: (FtpManager.RemoteFile) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 0.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.formCardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp, 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onToggleExpand() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudDownload,
                        contentDescription = null,
                        tint = LightBlue,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "云端备份列表",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E1E1E)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "从 FTP 服务器拉取历史备份",
                            fontSize = 13.sp,
                            color = Color(0xFF9CA3AF)
                        )
                    }
                }
                Row {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CloudBg)
                            .clickable(enabled = !isLoading) { onRefresh() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = PrimaryBlue,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "刷新",
                                tint = PrimaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CloudBg)
                            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onToggleExpand() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                            contentDescription = if (isExpanded) "收起" else "展开",
                            tint = LightBlue,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            if (isExpanded) {
                if (error != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = error,
                        fontSize = 13.sp,
                        color = Color(0xFFFF4B4B)
                    )
                }

                if (cloudFiles.isEmpty() && !isLoading && error == null) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Inbox,
                                contentDescription = null,
                                tint = Color(0xFF9CA3AF),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "暂无云端备份",
                                fontSize = 14.sp,
                                color = Color(0xFF9CA3AF)
                            )
                        }
                    }
                } else if (cloudFiles.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    cloudFiles.forEach { file ->
                        Spacer(modifier = Modifier.height(14.dp))
                        CloudFileItem(
                            file = file,
                            isDownloading = downloadingFile == file.name,
                            onDownload = { onDownload(file) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudFileItem(
    file: FtpManager.RemoteFile,
    isDownloading: Boolean,
    onDownload: () -> Unit
) {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF8F9FA))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = file.name.removeSuffix(".json"),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF1E1E1E)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = dateFormat.format(Date(file.timestamp)),
                    fontSize = 12.sp,
                    color = Color(0xFF9CA3AF)
                )
                Text(
                    text = formatFileSize(file.size),
                    fontSize = 12.sp,
                    color = Color(0xFF9CA3AF)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(CloudBg)
                .clickable(enabled = !isDownloading) { onDownload() },
            contentAlignment = Alignment.Center
        ) {
            if (isDownloading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = PrimaryBlue
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.CloudDownload,
                    contentDescription = "拉取",
                    tint = PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun formatFileSize(size: Long): String {
    return when {
        size < 1024 -> "${size}B"
        size < 1024 * 1024 -> "${size / 1024}KB"
        else -> "${size / (1024 * 1024)}MB"
    }
}

private enum class FtpBackupResult {
    SUCCESS, FAILED
}
