package com.example.myapplication.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel as vm
import com.example.myapplication.data.Account
import com.example.myapplication.data.AccountManager
import com.example.myapplication.data.AppLogger
import com.example.myapplication.data.ExportManager
import com.example.myapplication.data.ImportManager
import com.example.myapplication.data.rememberAccounts
import com.example.myapplication.ui.components.*
import com.example.myapplication.ui.theme.*
import com.example.myapplication.ui.viewmodel.PasswordManagerViewModel
import com.example.myapplication.Strings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private const val CLIPBOARD_AUTO_CLEAR_MS = 60_000L
private const val INITIAL_LOAD_SIZE = 5
private const val ITEMS_PER_PAGE = 4

private val specialCharsRegex = Regex("[\\s\\-_.,!@#$%^&*()]+")

private fun fuzzyMatch(text: String, pattern: String): Boolean {
    if (pattern.isBlank()) return true
    val t = text.lowercase()
    val p = pattern.lowercase()
    if (t.contains(p)) return true
    val pNoSpecial = p.replace(specialCharsRegex, "")
    if (pNoSpecial.length >= 2) {
        val pChars = pNoSpecial.toList()
        var tIdx = 0
        for (ch in pChars) {
            val found = t.indexOf(ch, tIdx)
            if (found == -1) return false
            tIdx = found + 1
        }
        return true
    }
    return false
}

private fun matchesFilter(account: Account, query: String, category: String?): Boolean {
    if (query.isNotEmpty()) {
        if (fuzzyMatch(account.name, query)) return true
        if (fuzzyMatch(account.subtitle, query)) return true
        if (fuzzyMatch(account.notes, query)) return true
        if (fuzzyMatch(account.category, query)) return true
        return false
    }
    if (category == null) return true
    if (category == "收藏") return account.favorite
    return account.category == category
}

@Composable
private fun EmptyStateView(
    context: android.content.Context,
    query: String,
    selectedCategory: String?
) {
    val isNoAccounts = query.isEmpty() && selectedCategory == null
    val isNoResults = query.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(
                id = if (isNoAccounts) {
                    com.example.myapplication.R.drawable.ic_empty_vault
                } else {
                    com.example.myapplication.R.drawable.ic_empty_search
                }
            ),
            contentDescription = null,
            modifier = Modifier.size(120.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = when {
                isNoResults -> Strings.get(context, "empty_no_results")
                selectedCategory != null -> Strings.get(context, "empty_category_empty")
                else -> Strings.get(context, "empty_no_accounts")
            },
            color = Slate600,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = when {
                isNoResults -> Strings.get(context, "empty_no_results_hint")
                isNoAccounts -> Strings.get(context, "empty_no_accounts_hint")
                else -> ""
            },
            color = Slate400,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
    }
}

@Composable
private fun AccountCardItem(
    account: Account,
    showPassword: Boolean,
    isDeletePending: Boolean,
    onCopy: (Account) -> Unit,
    onCopyPassword: (Account) -> Unit,
    onView: (Account) -> Unit,
    onPasswordHide: () -> Unit,
    onDeleteConfirm: (Account) -> Unit,
    onEdit: (Account) -> Unit,
    onSwipeDelete: (Int) -> Unit,
    onFavorite: ((Account) -> Unit)? = null
) {
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }

    key(account.id, showDeleteDialog) {
        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text(Strings.get(context, "dialog_delete_title")) },
                text = { Text(Strings.get(context, "dialog_delete_message", account.name)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteConfirm(account)
                            showDeleteDialog = false
                        }
                    ) {
                        Text(Strings.get(context, "action_delete"), color = Color(0xFFFF4B4B))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) {
                        Text(Strings.get(context, "action_close"))
                    }
                }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    val touchSlop = 20f
                    var totalDragX = 0f
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (totalDragX < -touchSlop) {
                                onSwipeDelete(account.id)
                            }
                            totalDragX = 0f
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            totalDragX += dragAmount
                        }
                    )
                }
        ) {
            AccountCard(
                account = account,
                showDelete = isDeletePending,
                showPassword = showPassword,
                onDeleteClick = { showDeleteDialog = true },
                onCopyClick = { onCopy(account) },
                onCopyPasswordClick = { onCopyPassword(account) },
                onViewClick = { onView(account) },
                onPasswordClick = { onPasswordHide() },
                onEditClick = { onEdit(account) },
                onFavoriteClick = onFavorite
            )
        }
    }
}

@Composable
fun PasswordManagerScreen(
    onAddAccountClick: () -> Unit,
    onEditAccountClick: (Account) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    passwordViewModel: PasswordManagerViewModel = vm(factory = PasswordManagerViewModel.Factory())
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val accounts by rememberAccounts().collectAsState()
    val query by passwordViewModel.query.collectAsState()
    val debouncedQuery by passwordViewModel.debouncedQuery.collectAsState()
    val selectedCategory by passwordViewModel.selectedCategory.collectAsState()
    val toastMessage by passwordViewModel.toastMessage.collectAsState()
    val showExportDialog by passwordViewModel.showExportDialog.collectAsState()
    val exportedUri by passwordViewModel.exportedUri.collectAsState()
    val activeTab by passwordViewModel.activeTab.collectAsState()
    val visiblePasswordAccountId by passwordViewModel.visiblePasswordAccountId.collectAsState()
    val pendingDeleteAccountId by passwordViewModel.pendingDeleteAccountId.collectAsState()
    val isInitialLoading by passwordViewModel.isInitialLoading.collectAsState()
    var isExpanded by remember { mutableStateOf(false) }

    fun clearClipboardIfMatches(clipboard: ClipboardManager, expectedText: String) {
        try {
            if (clipboard.hasPrimaryClip() &&
                clipboard.primaryClipDescription?.hasMimeType("text/plain") == true) {
                val currentClipText = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                if (currentClipText == expectedText) {
                    clipboard.clearPrimaryClip()
                    AppLogger.d("Clipboard: auto-cleared password")
                }
            }
        } catch (e: Exception) {
            AppLogger.e("Clipboard: auto-clear failed", e)
        }
    }

    val onCopyAccount: (Account) -> Unit = remember {
        { acc: Account ->
            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("account", acc.subtitle)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(context, Strings.get(context, "toast_copied_username", acc.subtitle), Toast.LENGTH_SHORT).show()
        }
    }
    val onCopyPasswordAccount: (Account) -> Unit = remember {
        { acc: Account ->
            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("password", acc.password)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(context, Strings.get(context, "toast_password_copied_confirm"), Toast.LENGTH_SHORT).show()
            scope.launch {
                delay(CLIPBOARD_AUTO_CLEAR_MS)
                clearClipboardIfMatches(clipboard, acc.password)
            }
        }
    }

    val onViewAccount: (Account) -> Unit = remember {
        { acc: Account -> passwordViewModel.setShowPasswordForAccount(acc.id) }
    }
    val onPasswordHide: () -> Unit = remember {
        { passwordViewModel.hidePasswordForAccount() }
    }
    val onDeleteConfirmAccount: (Account) -> Unit = remember {
        { acc: Account ->
            scope.launch {
                try {
                    AccountManager.deleteAccountById(acc.id)
                } catch (e: Exception) {
                    passwordViewModel.showToast(Strings.get(context, "error_delete_failed", e.message ?: "Unknown error"))
                }
            }
        }
    }
    val onSwipeDelete: (Int) -> Unit = remember {
        { id: Int -> passwordViewModel.showDeleteForAccount(id) }
    }
    val onFavoriteAccount: (Account) -> Unit = remember {
        { acc: Account -> AccountManager.toggleFavorite(acc) }
    }
    val onCategorySelected: (String?) -> Unit = remember {
        { category: String? -> passwordViewModel.onCategorySelected(category) }
    }
    val onTabSelected: (BottomNavTab) -> Unit = remember {
        { tab: BottomNavTab ->
            passwordViewModel.onActiveTabSelected(tab)
            if (tab == BottomNavTab.Mine) {
                onSettingsClick()
            }
        }
    }

    var visibleItemCount by remember { mutableIntStateOf(INITIAL_LOAD_SIZE) }
    val itemsPerPage = ITEMS_PER_PAGE

    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo }
            .distinctUntilChanged()
            .collect { layoutInfo ->
                val totalItems = layoutInfo.totalItemsCount
                val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                if (totalItems > 0 && lastVisibleIndex >= visibleItemCount - 2) {
                    if (visibleItemCount < totalItems) {
                        visibleItemCount = minOf(visibleItemCount + itemsPerPage, totalItems)
                    }
                }
            }
    }

    val filteredAccounts by remember {
        derivedStateOf {
            accounts.filter { matchesFilter(it, debouncedQuery, selectedCategory) }
        }
    }
    val displayedAccounts = remember(filteredAccounts, visibleItemCount) {
        filteredAccounts.asReversed().take(visibleItemCount.coerceAtMost(filteredAccounts.size))
    }
    val totalFilteredCount = filteredAccounts.size

    val hasMore = remember(totalFilteredCount, visibleItemCount) {
        totalFilteredCount > visibleItemCount
    }

    val categories by passwordViewModel.categoriesFlow.collectAsState()
    val favoritesCount by passwordViewModel.favoritesCount.collectAsState()

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            passwordViewModel.clearToast()
        }
    }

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
                    passwordViewModel.onExportResult(selectedUri)
                    passwordViewModel.showToast(Strings.get(context, "dialog_export_success_title"))
                } else {
                    passwordViewModel.showToast(
                        Strings.get(context, "action_export") + "失败: ${bytesResult.exceptionOrNull()?.message}"
                    )
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            scope.launch {
                val result = ImportManager.importFromJson(context, it)
                if (result.isSuccess) {
                    val msg = result.getOrNull()?.message
                    passwordViewModel.onImportResult(
                        msg ?: (Strings.get(context, "action_import") + "成功")
                    )
                } else {
                    passwordViewModel.onImportResult("导入失败: ${result.exceptionOrNull()?.message}")
                }
            }
        }
    }

    if (showExportDialog && exportedUri != null) {
        AlertDialog(
            onDismissRequest = { passwordViewModel.dismissExportDialog() },
            title = { Text(Strings.get(context, "dialog_export_success_title")) },
            text = {
                Column {
                    Text(Strings.get(context, "dialog_export_success_message"))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        Strings.get(context, "dialog_export_account_count", accounts.size),
                        color = Slate600,
                        fontSize = 13.sp
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val uri = exportedUri
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, Strings.get(context, "action_share")))
                        passwordViewModel.dismissExportDialog()
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(Strings.get(context, "action_share"))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { passwordViewModel.dismissExportDialog() }) {
                    Text(Strings.get(context, "action_close"))
                }
            }
        )
    }

    ErrorBoundary {
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.screenBackground)
            ) {
                TopBanner(
                    height = 80.dp,
                    onExportClick = {
                        exportLauncher.launch(ExportManager.getFileName())
                    },
                    onImportClick = {
                        importLauncher.launch(arrayOf("application/json"))
                    },
                    onSettingsClick = onSettingsClick,
                    onExpandClick = { isExpanded = !isExpanded },
                    isExpanded = isExpanded
                )

                Box(modifier = Modifier.weight(1f)) {
                    if (isInitialLoading) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Brand500)
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.screenBackground)
                                .padding(horizontal = 20.dp),
                            contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                        item(key = "search_bar") {
                            SearchBarWithHistory(
                                query = query,
                                onQueryChange = { passwordViewModel.onQueryChange(it) },
                                onCancel = {
                                    passwordViewModel.onQueryChange("")
                                    focusManager.clearFocus()
                                },
                                modifier = Modifier.padding(bottom = 0.dp)
                            )
                        }

                        val accountsToShow = if (filteredAccounts.isEmpty()) {
                            if (debouncedQuery.isEmpty() && selectedCategory == null) emptyList() else displayedAccounts
                        } else {
                            displayedAccounts
                        }

                        if (accountsToShow.isEmpty()) {
                            item(key = "empty_state") {
                                EmptyStateView(
                                    context = context,
                                    query = debouncedQuery,
                                    selectedCategory = selectedCategory
                                )
                            }
                        } else {
                            items(
                                items = displayedAccounts,
                                key = { account: Account -> account.id }
                            ) { account: Account ->
                                AccountCardItem(
                                    account = account,
                                    showPassword = visiblePasswordAccountId == account.id,
                                    isDeletePending = pendingDeleteAccountId == account.id,
                                    onCopy = onCopyAccount,
                                    onCopyPassword = onCopyPasswordAccount,
                                    onView = onViewAccount,
                                    onPasswordHide = onPasswordHide,
                                    onDeleteConfirm = onDeleteConfirmAccount,
                                    onEdit = onEditAccountClick,
                                    onSwipeDelete = onSwipeDelete,
                                    onFavorite = onFavoriteAccount
                                )
                            }
                        }
                        }
                    }

                    AddFAB(
                        onClick = onAddAccountClick,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 20.dp, bottom = 16.dp)
                    )
                }

                BottomNavigationBar(
                    activeTab = activeTab,
                    onTabSelected = onTabSelected
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                modifier = Modifier
                    .align(androidx.compose.ui.Alignment.TopCenter)
                    .padding(top = 92.dp),
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.screenBackground)
                ) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = Color.White
                    )
                    ExpandableCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        categories = categories,
                        selectedCategory = selectedCategory,
                        onCategorySelected = onCategorySelected,
                        showFavorites = true,
                        favoritesCount = favoritesCount,
                        isExpanded = isExpanded,
                        onExpandClick = { isExpanded = !isExpanded }
                    )
                }
            }
        }
    }
}
