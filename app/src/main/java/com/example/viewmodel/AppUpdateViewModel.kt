package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.friendlyArabicError
import com.example.model.AppRelease
import com.example.model.Tribe
import com.example.update.ApkDownloader
import com.example.update.ApkInstaller
import com.example.update.AppReleaseRepository
import com.example.update.UpdateAvailability
import com.example.update.VersionUpdateEvaluator
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface AppUpdateUiState {
  data object Hidden : AppUpdateUiState
  data class Prompt(
    val release: AppRelease,
    val mandatory: Boolean,
    val isDownloading: Boolean = false,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val verifiedApkFile: File? = null,
    val needsInstallPermission: Boolean = false,
    val errorMessage: String? = null,
  ) : AppUpdateUiState
}

class AppUpdateViewModel(
  private val releaseRepository: AppReleaseRepository,
  val currentUserId: String,
  val currentUserEmail: String,
  val currentUserName: String,
  private val installedVersionCode: Long = BuildConfig.VERSION_CODE.toLong(),
) : ViewModel() {

  private val _updateState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Hidden)
  val updateState: StateFlow<AppUpdateUiState> = _updateState.asStateFlow()

  private val _latestRemoteRelease = MutableStateFlow<AppRelease?>(null)
  val latestRemoteRelease: StateFlow<AppRelease?> = _latestRemoteRelease.asStateFlow()

  private val _isChecking = MutableStateFlow(false)
  val isChecking: StateFlow<Boolean> = _isChecking.asStateFlow()

  private val _isPublishing = MutableStateFlow(false)
  val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

  private var dismissedOptionalVersionCode: Long? = null

  val releaseHistory: StateFlow<List<AppRelease>> =
    releaseRepository.observeReleaseHistory(currentUserId, currentUserEmail)
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w("AppUpdateVM", "Failed observing release history", firestoreError ?: error)
        emit(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList(),
      )

  init {
    viewModelScope.launch {
      releaseRepository.observeLatestRelease(currentUserId)
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          Log.w("AppUpdateVM", "Failed observing app_releases/latest", firestoreError ?: error)
          emit(null)
        }
        .collect { release ->
          _latestRemoteRelease.value = release
          applyRemoteRelease(release, forcePromptIfDismissed = false)
        }
    }
  }

  private fun applyRemoteRelease(release: AppRelease?, forcePromptIfDismissed: Boolean) {
    when (val eval = VersionUpdateEvaluator.evaluate(release, installedVersionCode)) {
      UpdateAvailability.UpToDate -> {
        val current = _updateState.value
        if (current is AppUpdateUiState.Prompt && !current.isDownloading) {
          _updateState.value = AppUpdateUiState.Hidden
        }
      }
      is UpdateAvailability.Optional -> {
        val current = _updateState.value
        if (current is AppUpdateUiState.Prompt && current.isDownloading) return
        if (!forcePromptIfDismissed && dismissedOptionalVersionCode == eval.release.latestVersionCode) {
          return
        }
        _updateState.value = AppUpdateUiState.Prompt(
          release = eval.release,
          mandatory = false,
        )
      }
      is UpdateAvailability.Mandatory -> {
        val current = _updateState.value
        if (current is AppUpdateUiState.Prompt && current.isDownloading) return
        _updateState.value = AppUpdateUiState.Prompt(
          release = eval.release,
          mandatory = true,
        )
      }
    }
  }

  fun checkManually(onResultMessage: (String) -> Unit) {
    viewModelScope.launch {
      _isChecking.value = true
      val res = releaseRepository.fetchLatestRelease()
      _isChecking.value = false
      res.onSuccess { release ->
        _latestRemoteRelease.value = release
        when (val eval = VersionUpdateEvaluator.evaluate(release, installedVersionCode)) {
          UpdateAvailability.UpToDate -> {
            _updateState.value = AppUpdateUiState.Hidden
            onResultMessage("تطبيق «الشيخ» محدّث لأحدث إصدار (${BuildConfig.VERSION_NAME}).")
          }
          is UpdateAvailability.Optional -> {
            dismissedOptionalVersionCode = null
            applyRemoteRelease(eval.release, forcePromptIfDismissed = true)
          }
          is UpdateAvailability.Mandatory -> {
            applyRemoteRelease(eval.release, forcePromptIfDismissed = true)
          }
        }
      }.onFailure { err ->
        onResultMessage(friendlyArabicError(err))
      }
    }
  }

  fun dismissOptionalUpdate() {
    val current = _updateState.value as? AppUpdateUiState.Prompt ?: return
    if (current.mandatory || current.isDownloading) return
    dismissedOptionalVersionCode = current.release.latestVersionCode
    _updateState.value = AppUpdateUiState.Hidden
  }

  fun startDownloadAndInstall(context: Context) {
    val current = _updateState.value as? AppUpdateUiState.Prompt ?: return
    if (current.isDownloading) return

    val readyApk = current.verifiedApkFile
    if (readyApk != null && readyApk.exists()) {
      proceedToInstall(context, current, readyApk)
      return
    }

    val release = current.release
    viewModelScope.launch {
      _updateState.value = current.copy(
        isDownloading = true,
        bytesDownloaded = 0L,
        totalBytes = release.fileSizeBytes,
        needsInstallPermission = false,
        errorMessage = null,
      )
      val downloadRes = ApkDownloader.downloadAndVerify(
        context = context.applicationContext,
        release = release,
        currentVersionCode = installedVersionCode,
        onProgress = { downloaded, total ->
          val prev = _updateState.value
          if (prev is AppUpdateUiState.Prompt && prev.isDownloading) {
            _updateState.value = prev.copy(
              bytesDownloaded = downloaded,
              totalBytes = if (total > 0L) total else release.fileSizeBytes,
            )
          }
        },
      )
      downloadRes.onSuccess { verified ->
        val updatedPrompt = AppUpdateUiState.Prompt(
          release = release,
          mandatory = current.mandatory,
          isDownloading = false,
          bytesDownloaded = verified.file.length(),
          totalBytes = verified.file.length(),
          verifiedApkFile = verified.file,
        )
        proceedToInstall(context, updatedPrompt, verified.file)
      }.onFailure { err ->
        _updateState.value = current.copy(
          isDownloading = false,
          verifiedApkFile = null,
          errorMessage = err.message ?: "تعذر تنزيل التحديث أو التحقق من سلامته.",
        )
      }
    }
  }

  private fun proceedToInstall(
    context: Context,
    prompt: AppUpdateUiState.Prompt,
    apkFile: File,
  ) {
    if (!ApkInstaller.canRequestPackageInstalls(context)) {
      _updateState.value = prompt.copy(
        isDownloading = false,
        verifiedApkFile = apkFile,
        needsInstallPermission = true,
        errorMessage = null,
      )
      return
    }
    val launchRes = ApkInstaller.launchInstaller(context, apkFile)
    if (launchRes.isSuccess) {
      _updateState.value = prompt.copy(
        isDownloading = false,
        verifiedApkFile = apkFile,
        needsInstallPermission = false,
        errorMessage = null,
      )
    } else {
      _updateState.value = prompt.copy(
        isDownloading = false,
        verifiedApkFile = apkFile,
        needsInstallPermission = false,
        errorMessage = launchRes.exceptionOrNull()?.message ?: "تعذر فتح مثبّت Android الرسمي.",
      )
    }
  }

  fun onResumeCheckPendingInstall(context: Context) {
    val current = _updateState.value as? AppUpdateUiState.Prompt ?: return
    val apkFile = current.verifiedApkFile ?: return
    if (current.needsInstallPermission && apkFile.exists() && ApkInstaller.canRequestPackageInstalls(context)) {
      proceedToInstall(context, current, apkFile)
    }
  }

  fun publishRelease(
    ownerTribe: Tribe?,
    latestVersionCode: Long,
    latestVersionName: String,
    minSupportedVersionCode: Long,
    apkUrl: String,
    sha256: String,
    expectedSigningSha256: String?,
    fileSizeBytes: Long,
    releaseNotes: String,
    mandatory: Boolean,
    onDone: (Result<Unit>) -> Unit,
  ) {
    viewModelScope.launch {
      _isPublishing.value = true
      val res = releaseRepository.publishRelease(
        actorEmail = currentUserEmail,
        actorName = currentUserName,
        ownerTribe = ownerTribe,
        latestVersionCode = latestVersionCode,
        latestVersionName = latestVersionName,
        minSupportedVersionCode = minSupportedVersionCode,
        apkUrl = apkUrl,
        sha256 = sha256,
        expectedSigningSha256 = expectedSigningSha256,
        fileSizeBytes = fileSizeBytes,
        releaseNotes = releaseNotes,
        mandatory = mandatory,
      )
      _isPublishing.value = false
      onDone(res)
    }
  }
}
