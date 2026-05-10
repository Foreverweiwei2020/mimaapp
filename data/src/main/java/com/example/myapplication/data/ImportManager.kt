package com.example.myapplication.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class ImportResult(
    val successCount: Int,
    val failCount: Int,
    val message: String
)

data class ValidationError(
    val index: Int,
    val reason: String
)

object ImportManager {

    suspend fun importFromJson(context: Context, uri: Uri): Result<ImportResult> = withContext(Dispatchers.IO) {
        try {
            val jsonString = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                it.readText()
            } ?: return@withContext Result.failure(ImportException("无法打开文件，请检查文件是否存在"))

            if (jsonString.isBlank()) {
                return@withContext Result.failure(ImportException("文件内容为空"))
            }

            val jsonArray = parseJsonToAccountsArray(jsonString)
                ?: return@withContext Result.failure(ImportException("JSON 格式错误：文件不是有效的 JSON 格式"))

            val validationErrors = mutableListOf<ValidationError>()
            var successCount = 0
            var failCount = 0

            val parsedAccounts = mutableListOf<AccountEntity>()

                for (i in 0 until jsonArray.length()) {
                val entryResult = parseAndValidateEntry(jsonArray.getJSONObject(i), i)
                when (entryResult) {
                    is ParseResult.Success -> {
                        parsedAccounts.add(
                            AccountEntity(
                                name = entryResult.name,
                                subtitle = entryResult.subtitle,
                                password = entryResult.password,
                                notes = entryResult.notes,
                                colorValue = entryResult.color,
                                initial = entryResult.name.firstOrNull()?.toString() ?: "?",
                                category = entryResult.category,
                                faviconUrl = entryResult.faviconUrl,
                                favorite = entryResult.favorite,
                                updatedAt = entryResult.updatedAt
                            )
                        )
                        successCount++
                    }
                    is ParseResult.Invalid -> {
                        validationErrors.add(entryResult.error)
                        failCount++
                    }
                }
            }

            if (parsedAccounts.isNotEmpty()) {
                AccountManager.mergeAccounts(parsedAccounts)
            } else if (failCount == 0 && jsonArray.length() == 0) {
                AccountManager.clearAllAccounts()
            }

            val message = buildImportMessage(successCount, failCount, validationErrors)
            AppLogger.i("ImportManager: imported $successCount accounts, $failCount failed")
            Result.success(ImportResult(successCount, failCount, message))

        } catch (e: JSONException) {
            AppLogger.e("ImportManager: JSON format error", e)
            Result.failure(ImportException("JSON 格式错误：${e.message ?: "文件不是有效的 JSON 格式"}"))
        } catch (e: SecurityException) {
            AppLogger.e("ImportManager: permission denied", e)
            Result.failure(ImportException("文件读取权限被拒绝"))
        } catch (e: Exception) {
            AppLogger.e("ImportManager: import failed", e)
            Result.failure(ImportException("导入失败：${e.message ?: "未知错误"}"))
        }
    }

    private fun parseJsonToAccountsArray(jsonString: String): JSONArray? {
        val trimmed = jsonString.trim()
        return try {
            if (trimmed.startsWith("{")) {
                val obj = JSONObject(trimmed)
                if (obj.has("accounts") && !obj.isNull("accounts")) {
                    obj.getJSONArray("accounts")
                } else {
                    AppLogger.w("ImportManager: wrapped JSON has no 'accounts' field, treating as legacy format")
                    JSONArray(trimmed)
                }
            } else {
                JSONArray(trimmed)
            }
        } catch (e: Exception) {
            null
        }
    }

    private sealed class ParseResult {
        data class Success(
            val name: String,
            val subtitle: String,
            val password: String,
            val notes: String,
            val color: Int,
            val category: String,
            val faviconUrl: String,
            val favorite: Boolean,
            val updatedAt: Long
        ) : ParseResult()

        data class Invalid(val error: ValidationError) : ParseResult()
    }

    private fun parseAndValidateEntry(obj: JSONObject, index: Int): ParseResult {
        if (!obj.has("name")) {
            return ParseResult.Invalid(ValidationError(index, "第 ${index + 1} 条：缺少必填字段 'name'"))
        }

        val name = obj.optString("name", "").trim()
        if (name.isBlank()) {
            return ParseResult.Invalid(ValidationError(index, "第 ${index + 1} 条：账号名称为空"))
        }

        if (name.length > 200) {
            return ParseResult.Invalid(ValidationError(index, "第 ${index + 1} 条：账号名称过长（最多200字符）"))
        }

        val subtitle = obj.optString("subtitle", "").trim()
        if (subtitle.length > 200) {
            return ParseResult.Invalid(ValidationError(index, "第 ${index + 1} 条：账号/用户名过长（最多200字符）"))
        }

        val password = obj.optString("password", "").trim()
        if (password.length > 500) {
            return ParseResult.Invalid(ValidationError(index, "第 ${index + 1} 条：密码过长（最多500字符）"))
        }

        val notes = obj.optString("notes", "").trim()
        if (notes.length > 2000) {
            return ParseResult.Invalid(ValidationError(index, "第 ${index + 1} 条：备注过长（最多2000字符）"))
        }

        val category = obj.optString("category", "默认").trim().ifEmpty { "默认" }
        if (category.length > 50) {
            return ParseResult.Invalid(ValidationError(index, "第 ${index + 1} 条：分类名称过长（最多50字符）"))
        }

        val faviconUrl = obj.optString("faviconUrl", "").trim()
        val favorite = obj.optBoolean("favorite", false)

        val updatedAt = try {
            if (obj.has("updatedAt")) obj.getLong("updatedAt") else System.currentTimeMillis()
        } catch (e: JSONException) {
            System.currentTimeMillis()
        }

        val colorValue = try {
            if (obj.has("colorValue")) obj.getInt("colorValue") else 0
        } catch (e: JSONException) {
            return ParseResult.Invalid(
                ValidationError(index, "第 ${index + 1} 条：字段 'colorValue' 类型错误，应为整数")
            )
        }

        if (colorValue == 0 && !obj.has("colorValue")) {
        } else if (colorValue < Int.MIN_VALUE || colorValue > Int.MAX_VALUE) {
            return ParseResult.Invalid(
                ValidationError(index, "第 ${index + 1} 条：字段 'colorValue' 值无效")
            )
        }

        val color = try {
            colorValue
        } catch (e: Exception) {
            return ParseResult.Invalid(
                ValidationError(index, "第 ${index + 1} 条：字段 'colorValue' 无法解析为颜色值")
            )
        }

        return ParseResult.Success(
            name = name,
            subtitle = subtitle,
            password = password,
            notes = notes,
            color = color,
            category = category,
            faviconUrl = faviconUrl,
            favorite = favorite,
            updatedAt = updatedAt
        )
    }

    private fun buildImportMessage(
        successCount: Int,
        failCount: Int,
        errors: List<ValidationError>
    ): String {
        if (failCount == 0) {
            return "成功导入 $successCount 条账号"
        }

        val sb = StringBuilder()
        sb.append("导入完成：成功 $successCount 条，失败 $failCount 条")
        if (errors.size <= 5) {
            sb.append("\n失败原因：")
            errors.forEach { sb.append("\n  - ${it.reason}") }
        } else {
            sb.append("\n前 5 条失败原因：")
            errors.take(5).forEach { sb.append("\n  - ${it.reason}") }
            sb.append("\n  ... 其余 ${errors.size - 5} 条失败原因已省略")
        }
        return sb.toString()
    }
}

class ImportException(message: String) : Exception(message)
