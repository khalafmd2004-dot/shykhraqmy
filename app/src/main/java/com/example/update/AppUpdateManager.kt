package com.example.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.example.model.AppRelease
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed interface UpdateAvailability {
  data object UpToDate : UpdateAvailability
  data class Optional(val release: AppRelease) : UpdateAvailability
  data class Mandatory(val release: AppRelease) : UpdateAvailability
}

object VersionUpdateEvaluator {
  private val HEX_64_REGEX = Regex("^[a-fA-F0-9]{64}$")

  fun evaluate(release: AppRelease?, currentVersionCode: Long): UpdateAvailability {
    if (release == null) return UpdateAvailability.UpToDate
    if (release.latestVersionCode <= currentVersionCode) return UpdateAvailability.UpToDate
    if (!release.apkUrl.trim().startsWith("https://")) return UpdateAvailability.UpToDate
    if (!HEX_64_REGEX.matches(release.sha256.trim())) return UpdateAvailability.UpToDate

    return if (release.isForcedFor(currentVersionCode)) {
      UpdateAvailability.Mandatory(release)
    } else {
      UpdateAvailability.Optional(release)
    }
  }
}

data class VerifiedApkInfo(
  val file: File,
  val packageName: String,
  val versionCode: Long,
  val sha256: String,
  val signingSha256s: Set<String>,
)

object ApkIntegrityVerifier {
  fun sha256Hex(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    return digest.joinToString("") { "%02x".format(it) }
  }

  fun computeFileSha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    FileInputStream(file).use { input ->
      val buffer = ByteArray(8192)
      while (true) {
        val read = input.read(buffer)
        if (read <= 0) break
        digest.update(buffer, 0, read)
      }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
  }

  fun formatFingerprint(hex: String): String =
    hex.trim().uppercase(Locale.ROOT).chunked(2).joinToString(":")

  fun extractSigningSha256s(packageInfo: PackageInfo): Set<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val signingInfo = packageInfo.signingInfo
      val rawSigners = when {
        signingInfo == null -> emptyArray()
        signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners
        else -> signingInfo.signingCertificateHistory ?: signingInfo.apkContentsSigners
      }
      rawSigners.orEmpty().map { sha256Hex(it.toByteArray()) }.toSet()
    } else {
      @Suppress("DEPRECATION")
      packageInfo.signatures.orEmpty().map { sha256Hex(it.toByteArray()) }.toSet()
    }
  }

  fun getInstalledSigningSha256s(context: Context): Set<String> {
    return try {
      val pm = context.packageManager
      val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
      } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
      }
      extractSigningSha256s(pkgInfo)
    } catch (_: Exception) {
      emptySet()
    }
  }

  fun verifyArchiveMetadata(
    expectedPackageName: String,
    currentVersionCode: Long,
    installedSigningSha256s: Set<String>,
    expectedSigningSha256: String?,
    archivePackageName: String?,
    archiveVersionCode: Long,
    archiveSigningSha256s: Set<String>,
  ): Result<Unit> {
    if (archivePackageName != expectedPackageName) {
      return Result.failure(
        IllegalStateException("معرّف حزمة التحديث ($archivePackageName) لا يطابق التطبيق الحالي.")
      )
    }
    if (archiveVersionCode <= currentVersionCode) {
      return Result.failure(
        IllegalStateException("رقم إصدار التحديث ($archiveVersionCode) ليس أحدث من الإصدار المثبت حالياً ($currentVersionCode).")
      )
    }
    if (archiveSigningSha256s.isEmpty()) {
      return Result.failure(
        IllegalStateException("تعذر التحقق من شهادة التوقيع الرقمي لملف التحديث.")
      )
    }
    val expectedSigningClean = expectedSigningSha256?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
    if (expectedSigningClean != null && expectedSigningClean !in archiveSigningSha256s) {
      return Result.failure(
        IllegalStateException("توقيع ملف التحديث لا يطابق بصمة التوقيع المعتمدة للإصدار.")
      )
    }
    if (installedSigningSha256s.isNotEmpty() && archiveSigningSha256s.intersect(installedSigningSha256s).isEmpty()) {
      return Result.failure(
        IllegalStateException("شهادة توقيع التحديث تختلف عن النسخة المثبتة، مما قد يمنع التحديث أو يمس البيانات.")
      )
    }
    return Result.success(Unit)
  }

  fun verifyApkFile(
    context: Context,
    apkFile: File,
    expectedSha256: String,
    expectedSigningSha256: String?,
    currentVersionCode: Long,
  ): Result<VerifiedApkInfo> {
    if (!apkFile.exists() || apkFile.length() <= 0L) {
      return Result.failure(IllegalStateException("ملف التحديث غير موجود أو فارغ."))
    }

    val actualSha256 = computeFileSha256(apkFile).lowercase(Locale.ROOT)
    val expectedClean = expectedSha256.trim().lowercase(Locale.ROOT)
    if (actualSha256 != expectedClean) {
      return Result.failure(
        IllegalStateException("فشل التحقق من سلامة الملف (عدم تطابق SHA-256). تم إيقاف التثبيت لحمايتك.")
      )
    }

    val pm = context.packageManager
    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      PackageManager.GET_SIGNING_CERTIFICATES
    } else {
      @Suppress("DEPRECATION")
      PackageManager.GET_SIGNATURES
    }
    @Suppress("DEPRECATION")
    val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
      ?: return Result.failure(IllegalStateException("تعذر قراءة حزمة APK، الملف تالف أو غير صالح."))

    val archiveVersionCode = PackageInfoCompat.getLongVersionCode(archiveInfo)
    val archiveSigners = extractSigningSha256s(archiveInfo)
    val installedSigners = getInstalledSigningSha256s(context)

    val metaResult = verifyArchiveMetadata(
      expectedPackageName = context.packageName,
      currentVersionCode = currentVersionCode,
      installedSigningSha256s = installedSigners,
      expectedSigningSha256 = expectedSigningSha256,
      archivePackageName = archiveInfo.packageName,
      archiveVersionCode = archiveVersionCode,
      archiveSigningSha256s = archiveSigners,
    )
    if (metaResult.isFailure) {
      return Result.failure(metaResult.exceptionOrNull()!!)
    }

    return Result.success(
      VerifiedApkInfo(
        file = apkFile,
        packageName = archiveInfo.packageName,
        versionCode = archiveVersionCode,
        sha256 = actualSha256,
        signingSha256s = archiveSigners,
      )
    )
  }
}

object ApkDownloader {
  private val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(90, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()
  }

  suspend fun downloadAndVerify(
    context: Context,
    release: AppRelease,
    currentVersionCode: Long,
    onProgress: (bytesDownloaded: Long, totalBytes: Long) -> Unit,
  ): Result<VerifiedApkInfo> = withContext(Dispatchers.IO) {
    val cleanUrl = release.apkUrl.trim()
    if (!cleanUrl.startsWith("https://")) {
      return@withContext Result.failure(IllegalArgumentException("رابط التحديث يجب أن يستخدم HTTPS الآمن."))
    }

    val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
    val targetName = "alsheikh_v${release.latestVersionCode}.apk"
    updatesDir.listFiles()?.forEach { file ->
      if (file.name != targetName) {
        file.delete()
      }
    }

    val targetFile = File(updatesDir, targetName)
    if (targetFile.exists()) {
      val cachedCheck = ApkIntegrityVerifier.verifyApkFile(
        context = context,
        apkFile = targetFile,
        expectedSha256 = release.sha256,
        expectedSigningSha256 = release.expectedSigningSha256,
        currentVersionCode = currentVersionCode,
      )
      if (cachedCheck.isSuccess) {
        val len = targetFile.length()
        onProgress(len, len)
        return@withContext cachedCheck
      } else {
        targetFile.delete()
      }
    }

    val tempFile = File(updatesDir, "$targetName.tmp")
    tempFile.delete()

    return@withContext try {
      val request = Request.Builder().url(cleanUrl).get().build()
      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          return@withContext Result.failure(
            IllegalStateException("تعذر تنزيل التحديث من الخادم (رمز الاستجابة ${response.code}).")
          )
        }
        val body = response.body
          ?: return@withContext Result.failure(IllegalStateException("استجابة التنزيل فارغة من الخادم."))
        val totalBytes = body.contentLength().takeIf { it > 0L } ?: release.fileSizeBytes

        body.byteStream().use { input ->
          FileOutputStream(tempFile).use { output ->
            val buffer = ByteArray(16 * 1024)
            var downloaded = 0L
            var lastReportedAt = 0L
            while (true) {
              val read = input.read(buffer)
              if (read <= 0) break
              output.write(buffer, 0, read)
              downloaded += read
              val now = System.currentTimeMillis()
              if (now - lastReportedAt >= 120L || (totalBytes > 0L && downloaded >= totalBytes)) {
                lastReportedAt = now
                onProgress(downloaded, totalBytes)
              }
            }
            output.flush()
          }
        }
      }

      if (targetFile.exists()) targetFile.delete()
      if (!tempFile.renameTo(targetFile)) {
        tempFile.copyTo(targetFile, overwrite = true)
        tempFile.delete()
      }

      val verified = ApkIntegrityVerifier.verifyApkFile(
        context = context,
        apkFile = targetFile,
        expectedSha256 = release.sha256,
        expectedSigningSha256 = release.expectedSigningSha256,
        currentVersionCode = currentVersionCode,
      )
      if (verified.isFailure) {
        targetFile.delete()
      }
      verified
    } catch (e: Exception) {
      tempFile.delete()
      targetFile.delete()
      Result.failure(e)
    }
  }
}

object ApkInstaller {
  fun canRequestPackageInstalls(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }
  }

  fun buildUnknownSourcesSettingsIntent(packageName: String): Intent {
    return Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
      data = Uri.parse("package:$packageName")
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  fun buildInstallApkIntent(context: Context, apkFile: File): Intent {
    val contentUri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      apkFile,
    )
    return Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(contentUri, "application/vnd.android.package-archive")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  fun launchInstaller(context: Context, apkFile: File): Result<Unit> {
    return try {
      val intent = buildInstallApkIntent(context, apkFile)
      context.startActivity(intent)
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}
