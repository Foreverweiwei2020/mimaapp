package com.example.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.AppLogger
import com.example.myapplication.ui.theme.Brand500
import com.example.myapplication.ui.theme.Slate400
import com.example.myapplication.ui.theme.Slate600

@Immutable
private data class ErrorState(val throwable: Throwable)

private val LocalErrorHandler = compositionLocalOf<((Throwable) -> Unit)?> { null }

@Composable
fun ErrorBoundary(
    content: @Composable () -> Unit
) {
    var errorState by remember { mutableStateOf<ErrorState?>(null) }

    CompositionLocalProvider(LocalErrorHandler provides { throwable ->
        AppLogger.e("ErrorBoundary caught exception", throwable)
        errorState = ErrorState(throwable)
    }) {
        if (errorState != null) {
            ErrorFallback(
                errorState = errorState!!,
                onReset = { errorState = null }
            )
        } else {
            ErrorBoundaryContent(
                content = content,
                onError = { errorState = ErrorState(it) }
            )
        }
    }
}

@Composable
private fun ErrorBoundaryContent(
    content: @Composable () -> Unit,
    onError: (Throwable) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        content()
    }
}

@Composable
fun handleError(throwable: Throwable) {
    LocalErrorHandler.current?.invoke(throwable)
}

@Composable
private fun ErrorFallback(
    errorState: ErrorState,
    onReset: () -> Unit
) {
    LaunchedEffect(errorState) {
        AppLogger.e("ErrorBoundary fallback shown for error", errorState.throwable)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F8FC))
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "页面加载失败",
                color = Slate600,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = errorState.throwable.message ?: "未知错误",
                color = Slate400,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onReset,
                shape = RoundedCornerShape(10.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = Brand500
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.padding(4.dp))
                Text("重试", fontSize = 14.sp)
            }
        }
    }
}
