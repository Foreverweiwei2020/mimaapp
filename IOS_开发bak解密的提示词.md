# iOS .bak 加密系统开发提示词

> 本文档是向 Cursor AI 提问 iOS .bak 加密功能的标准提示词模板。
> 直接复制以下内容使用。

---

## 一、基础提示词（推荐）

复制以下内容，粘贴到 Cursor：

```markdown
请为 iOS App 实现一个跨平台兼容的 .bak 数据加密系统。

## 背景

Android 端有两种备份格式：
- V1 (BAK\u0001): Android Keystore，仅 Android 可解密
- V2 (BAK\u0002): PBKDF2 密码保护，可跨平台

本需求实现 V2 格式，实现 Android ↔ iOS 互通。

## 文件结构

ZIP 容器，entry name = "data"，内容如下：

```
BAK\u0002\n
{salt_base64}\n
{iterations}\n
{ciphertext_base64}
```

## 密钥系统

- Salt: 16 bytes 随机（Base64 编码）
- Iterations: 100000
- 算法: PBKDF2-HMAC-SHA256
- Key: 32 bytes (AES-256)

## 加密流程

```
JSON → UTF-8 → PBKDF2 派生 Key → 随机 IV(12 bytes) → AES-256-GCM 加密 → Base64 → ZIP → .bak
```

## 实现要求

1. 使用 Swift + CryptoKit
2. 加密函数: encrypt(jsonData: Data, password: String) -> Data
3. 解密函数: decrypt(bakData: Data, password: String) -> Data
4. 错误密码或密文篡改必须解密失败

## 测试要求

1. 加密后能正确解密
2. 错误密码解密失败
3. 篡改密文后解密失败
```

---

## 二、生成测试用例

如果需要生成测试用例，使用以下提示词：

```markdown
请为上述 BackupManager 生成 XCTest 测试用例：

1. testEncryptDecryptWithPassword - 加密后能正确解密
2. testWrongPasswordFails - 错误密码解密失败
3. testTamperedCiphertextDetection - 篡改密文检测
4. testChineseAndEmojiSupport - 中文和 emoji 支持
5. testEmptyAccountsList - 空账号列表
6. testLargeDataPerformance - 大文件性能测试
```

---

## 三、添加密码验证

如果需要添加密码验证功能：

```markdown
在 BackupManager 中添加：
1. isPasswordValid(_ password: String) -> Bool（最少 4 字符）
2. 密码强度分级（弱/中/强）
3. 密码设置 UI 建议
```

---

## 四、添加文件导入导出

```markdown
添加文件处理功能：
1. exportToFile(data: Data, fileName: String, to: URL) -> Result
2. importFromFile(from: URL) -> Result<Data>
3. 获取 Documents 目录路径
4. 文件选择器（UIDocumentPickerViewController）
```

---

## 五、调试加密问题

```markdown
我的加密/解密失败，请帮我排查：
1. 检查 V2 格式是否正确（Magic = BAK\u0002）
2. 检查 Salt 是否正确 Base64 解码
3. 检查 PBKDF2 迭代次数是否匹配
4. 检查 IV 提取是否正确（前 12 bytes）
5. 检查 GCM Tag 是否包含在密文中

[粘贴具体错误信息]
```

---

## 六、协议规范速查

| 项目 | 值 |
|------|-----|
| Magic | `BAK\u0002` |
| Salt | 16 bytes → Base64 |
| Iterations | 100000 |
| Key | 32 bytes (PBKDF2) |
| IV | 12 bytes (随机) |
| Cipher | AES-256-GCM |
| Tag | 16 bytes (GCM 自动) |
| 打包 | ZIP, entry = "data" |

---

## 七、常见错误处理

| 错误类型 | 提示信息 |
|----------|----------|
| .invalidFormat | 无效的备份文件格式 |
| .wrongPassword | 密码错误，请重新输入 |
| .authFailed | 文件已损坏或被篡改 |
| .unsupportedVersion | 不支持的备份版本 |

---

## 八、快速参考代码

### 核心函数签名

```swift
// 加密
func encrypt(jsonData: Data, password: String) throws -> Data

// 解密
func decrypt(bakData: Data, password: String) throws -> Data

// 密码验证
func isPasswordValid(_ password: String) -> Bool
```

### 错误枚举

```swift
enum BackupError: Error {
    case invalidFormat
    case wrongPassword
    case authFailed
    case unsupportedVersion(String)
    case ioError(String)
}
```

### 数据流

```
加密:
┌──────────┐    ┌──────────┐    ┌──────────┐    ┌──────────┐
│ JSON     │───▶│ UTF-8    │───▶│ PBKDF2   │───▶│ AES-GCM  │
│ Data     │    │ Bytes    │    │ Key      │    │ Encrypt  │
└──────────┘    └──────────┘    └──────────┘    └────┬─────┘
                                                      │
                                                      ▼
┌──────────┐    ┌──────────┐    ┌──────────┐    ┌──────────┐
│ .bak     │◀───│ ZIP      │◀───│ Base64   │◀───│ IV+Tag   │
│ File     │    │ Container│    │ Encode   │    │ Cipher   │
└──────────┘    └──────────┘    └──────────┘    └──────────┘

解密:
┌──────────┐    ┌──────────┐    ┌──────────┐    ┌──────────┐
│ .bak     │───▶│ ZIP      │───▶│ Parse    │───▶│ Extract  │
│ File     │    │ Unzip    │    │ Meta     │    │ Salt/IV  │
└──────────┘    └──────────┘    └──────────┘    └────┬─────┘
                                                      │
                                                      ▼
┌──────────┐    ┌──────────┐    ┌──────────┐    ┌──────────┐
│ JSON     │◀───│ UTF-8    │◀───│ AES-GCM  │◀───│ PBKDF2   │
│ Data     │    │ Decode   │    │ Decrypt  │    │ Key      │
└──────────┘    └──────────┘    └──────────┘    └──────────┘
```

---

## 九、Android 兼容代码参考

如果需要参考 Android 实现：

```kotlin
// V2 加密关键代码
val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
val key = deriveKeyPBKDF2(password, salt)
val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }

val cipher = Cipher.getInstance("AES/GCM/NoPadding")
cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
val encrypted = cipher.doFinal(plainBytes)

// 输出格式
val output = "BAK\u0002\n${Base64.encodeToString(salt)}\n100000\n${Base64.encodeToString(iv + encrypted)}"
```

---

## 十、使用说明

1. **首次开发**：使用「一、基础提示词」
2. **添加测试**：使用「二、生成测试用例」
3. **功能扩展**：使用对应模块提示词
4. **问题调试**：使用「五、调试加密问题」+ 粘贴错误信息

---

*最后更新: 2026-05-08*
