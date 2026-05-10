package com.example.myapplication

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.example.myapplication.data.Account
import com.example.myapplication.data.AccountManager
import com.example.myapplication.data.AppLogger
import com.example.myapplication.data.GestureLockManager
import com.example.myapplication.ui.screens.AddAccountScreen
import com.example.myapplication.ui.screens.FtpSettingsScreen
import com.example.myapplication.ui.screens.GestureLockScreen
import com.example.myapplication.ui.screens.PasswordManagerScreen
import com.example.myapplication.ui.screens.SettingsScreen
import com.example.myapplication.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.MutableStateFlow

object Routes {
    const val PASSWORD_MANAGER = "password_manager"
    const val ADD_ACCOUNT = "add_account"
    const val EDIT_ACCOUNT = "edit_account/{account}"
    const val SETTINGS = "settings"
    const val ACCOUNT_DETAIL = "account_detail/{accountId}"
    const val FTP_SETTINGS = "ftp_settings"

    private const val DEEP_LINK_SCHEME = "pwdmanager"

    fun passwordManagerRoute(): String = PASSWORD_MANAGER
    fun addAccountRoute(): String = ADD_ACCOUNT
    fun editAccountRoute(account: Account): String {
        return "edit_account/${encodeAccount(account)}"
    }
    fun accountDetailRoute(accountId: Long): String {
        return "account_detail/$accountId"
    }
    fun settingsRoute(): String = SETTINGS
    fun deepLinkUri(accountId: Long): Uri {
        return Uri.parse("$DEEP_LINK_SCHEME://open/account/$accountId")
    }

    private fun encodeAccount(account: Account): String {
        return listOf(
            account.id.toString(),
            encode(account.name),
            encode(account.subtitle),
            encode(account.password),
            encode(account.notes),
            account.color.value.toLong().toString(),
            encode(account.category),
            account.updatedAt.toString(),
            encode(account.faviconUrl),
            encode(account.initial)
        ).joinToString("|")
    }
}

private val resumeTrigger = MutableStateFlow(0)
private val pendingDeepLinkUri = MutableStateFlow<Uri?>(null)

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent {
            MyApplicationTheme {
                AppNavigation(initialDeepLinkUri = intent?.data)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // App comes to foreground → lock if gesture is set and user had unlocked
        if (GestureLockManager.isGestureSet && GestureLockManager.hasUnlockedThisSession) {
            GestureLockManager.setLocked()
            GestureLockManager.resetUnlockState()
            resumeTrigger.value = 0
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent?.data?.let { uri ->
            if (uri.scheme == "pwdmanager" && uri.host == "open") {
                AppLogger.i("Deep link received: $uri")
                pendingDeepLinkUri.value = uri
                AppLogger.d("Deep link: queued for navigation after unlock")
            }
        }
    }
}

@Composable
fun AppNavigation(initialDeepLinkUri: Uri? = null) {
    val navController = rememberNavController()
    val resumeCount by resumeTrigger.collectAsState()
    val deepLinkUri by pendingDeepLinkUri.collectAsState()

    val handleUri: (Uri) -> Unit = { uri ->
        try {
            val pathSegments = uri.pathSegments
            if (pathSegments.size >= 2 && pathSegments[0] == "account") {
                val accountId = pathSegments[1].toLongOrNull()
                if (accountId != null) {
                    navController.navigate(Routes.accountDetailRoute(accountId))
                    AppLogger.d("Deep link: navigated to account $accountId")
                } else {
                    AppLogger.w("Deep link: invalid account ID in path: ${pathSegments[1]}")
                }
            } else {
                AppLogger.w("Deep link: unsupported path format: ${uri.path}")
            }
        } catch (e: Exception) {
            AppLogger.e("Deep link parsing failed: $uri", e)
        }
    }

    LaunchedEffect(deepLinkUri) {
        deepLinkUri?.let { uri ->
            if (resumeCount > 0) {
                handleUri(uri)
            }
            pendingDeepLinkUri.value = null
        }
    }

    if (resumeCount == 0) {
        Surface(modifier = Modifier.fillMaxSize()) {
            GestureLockScreen(
                manager = GestureLockManager,
                onUnlocked = {
                    GestureLockManager.setUnlocked()
                    resumeTrigger.value = 1
                    initialDeepLinkUri?.let { uri ->
                        handleUri(uri)
                    }
                }
            )
        }
    } else {
        Surface(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.PASSWORD_MANAGER,
                enterTransition = {
                    fadeIn(animationSpec = tween(300)) +
                    slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(300))
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(300)) +
                    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(300))
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(300)) +
                    slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(300))
                },
                popExitTransition = {
                    fadeOut(animationSpec = tween(300)) +
                    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(300))
                }
            ) {
            composable(Routes.PASSWORD_MANAGER) {
                PasswordManagerScreen(
                    onAddAccountClick = {
                        navController.navigate(Routes.ADD_ACCOUNT)
                    },
                    onEditAccountClick = { account ->
                        navController.navigate(Routes.editAccountRoute(account))
                    },
                    onSettingsClick = {
                        navController.navigate(Routes.SETTINGS)
                    }
                )
            }
            composable(Routes.ADD_ACCOUNT) {
                AddAccountScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onSaveAccount = { _, _, _, _, _, _ -> }
                )
            }
            composable(Routes.EDIT_ACCOUNT) { backStackEntry ->
                val account = backStackEntry.arguments?.getString("account")
                    ?.let { decodeAccount(it) }
                if (account != null) {
                    AddAccountScreen(
                        onNavigateBack = {
                            navController.popBackStack()
                        },
                        onSaveAccount = { _, _, _, _, _, _ -> },
                        editAccount = account
                    )
                }
            }
            composable(
                route = Routes.ACCOUNT_DETAIL,
                arguments = listOf(
                    navArgument("accountId") { type = NavType.LongType }
                ),
                deepLinks = listOf(
                    navDeepLink {
                        uriPattern = "pwdmanager://open/account/{accountId}"
                    }
                )
            ) { backStackEntry ->
                val accountId = backStackEntry.arguments?.getLong("accountId") ?: 0L
                val account = AccountManager.accountsFlow.value.find { it.id.toLong() == accountId }
                if (account != null) {
                    AddAccountScreen(
                        onNavigateBack = {
                            navController.popBackStack()
                        },
                        onSaveAccount = { _, _, _, _, _, _ -> },
                        editAccount = account
                    )
                } else {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        androidx.compose.material3.Text("Account not found")
                    }
                }
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onNavigateToFtpSettings = {
                        navController.navigate(Routes.FTP_SETTINGS)
                    }
                )
            }
            composable(Routes.FTP_SETTINGS) {
                FtpSettingsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}
}

private fun encode(s: String): String = java.net.URLEncoder.encode(s, "UTF-8")
private fun decode(s: String): String = java.net.URLDecoder.decode(s, "UTF-8")

private fun decodeAccount(encoded: String): Account? {
    return try {
        val parts = encoded.split("|")
        if (parts.size < 8) {
            AppLogger.w("Deep link decode: insufficient parts (${parts.size} < 8)")
            return null
        }
        val id = parts[0].toIntOrNull()
        if (id == null) {
            AppLogger.w("Deep link decode: invalid account ID: ${parts[0]}")
            return null
        }
        val colorValue = parts[5].toLongOrNull()
        if (colorValue == null) {
            AppLogger.w("Deep link decode: invalid color value: ${parts[5]}")
            return null
        }
        Account(
            id = id,
            name = decode(parts[1]),
            subtitle = decode(parts[2]),
            password = decode(parts[3]),
            notes = decode(parts[4]),
            color = Color(colorValue),
            initial = if (parts.size >= 10) decode(parts[9]) else decode(parts[1]).firstOrNull()?.toString() ?: "?",
            category = decode(parts[6]),
            updatedAt = parts[7].toLong(),
            faviconUrl = if (parts.size >= 9) decode(parts[8]) else ""
        )
    } catch (e: Exception) {
        AppLogger.e("Deep link decode failed", e)
        null
    }
}
