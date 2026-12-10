package com.example.data

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class ResolvedAuthIdentity(
  val uid: String,
  val email: String,
  val emailVerified: Boolean,
  val displayName: String,
)

private val cachedGoogleEmailByUid = ConcurrentHashMap<String, String>()

fun cachedGoogleEmailForUid(uid: String): String =
  cachedGoogleEmailByUid[uid].orEmpty()

suspend fun resolveVerifiedAuthIdentity(user: FirebaseUser): ResolvedAuthIdentity {
  var tokenEmail = ""
  var tokenEmailVerified = user.isEmailVerified
  var tokenName = ""
  try {
    val tokenResult = user.getIdToken(false).await()
    tokenEmail = (tokenResult.claims["email"] as? String).orEmpty().trim()
    if (tokenResult.claims["email_verified"] is Boolean) {
      tokenEmailVerified = tokenResult.claims["email_verified"] as Boolean
    }
    tokenName = (tokenResult.claims["name"] as? String).orEmpty().trim()
  } catch (e: Exception) {
    Log.w("Auth", "Failed reading cached ID token claims: ${e.message}")
  }

  var resolvedEmail = tokenEmail.ifBlank { user.email.orEmpty().trim() }
    .ifBlank { user.providerData.firstOrNull { !it.email.isNullOrBlank() }?.email.orEmpty().trim() }
    .ifBlank { cachedGoogleEmailForUid(user.uid) }

  if (resolvedEmail.isBlank()) {
    try {
      user.reload().await()
      val refreshed = user.getIdToken(true).await()
      resolvedEmail = (refreshed.claims["email"] as? String).orEmpty().trim()
        .ifBlank { user.email.orEmpty().trim() }
        .ifBlank { user.providerData.firstOrNull { !it.email.isNullOrBlank() }?.email.orEmpty().trim() }
      if (refreshed.claims["email_verified"] is Boolean) {
        tokenEmailVerified = refreshed.claims["email_verified"] as Boolean
      }
      if (tokenName.isBlank()) {
        tokenName = (refreshed.claims["name"] as? String).orEmpty().trim()
      }
    } catch (e: Exception) {
      Log.w("Auth", "Failed reloading user profile: ${e.message}")
    }
  }

  val normalizedEmail = resolvedEmail.trim().lowercase(Locale.ROOT)
  val resolvedName = user.displayName?.trim()?.takeIf { it.isNotEmpty() }
    ?: tokenName.takeIf { it.isNotEmpty() }
    ?: user.providerData.firstOrNull { !it.displayName.isNullOrBlank() }?.displayName?.trim()
    ?: normalizedEmail.substringBefore("@")

  return ResolvedAuthIdentity(
    uid = user.uid,
    email = normalizedEmail,
    emailVerified = tokenEmailVerified || user.isEmailVerified,
    displayName = resolvedName,
  )
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
  val listener = FirebaseAuth.AuthStateListener { auth ->
    trySend(auth.currentUser)
  }
  addAuthStateListener(listener)
  awaitClose { removeAuthStateListener(listener) }
}

private fun friendlyAuthError(e: Exception): String {
  return when (e) {
    is NoCredentialException ->
      "لا يوجد حساب Google مسجل على هذا الجهاز. أضف حساب Google من إعدادات الجهاز ثم أعد المحاولة."
    is GetCredentialException ->
      "تعذر إكمال تسجيل الدخول بحساب Google. تأكد من اتصال الإنترنت وتوفر خدمات Google Play على الجهاز."
    is FirebaseNetworkException ->
      "تعذر الاتصال بخادم المصادقة، يرجى التحقق من اتصال الإنترنت."
    is FirebaseAuthException -> when (e.errorCode) {
      "ERROR_USER_DISABLED" -> "تم تعطيل هذا الحساب. تواصل مع الشيخ أو مسؤول النظام."
      "ERROR_INVALID_CREDENTIAL" -> "بيانات اعتماد Google غير صالحة أو منتهية الصلاحية، يرجى إعادة المحاولة."
      "ERROR_NETWORK_REQUEST_FAILED" -> "فشل الاتصال بالشبكة أثناء تسجيل الدخول."
      else -> "تعذر التحقق من الهوية (${e.errorCode}). يرجى المحاولة مجدداً."
    }
    else -> "فشل تسجيل الدخول بحساب Google. تأكد من الاتصال بالإنترنت وأعد المحاولة."
  }
}

fun attemptAutoSignIn(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onUnauthenticated: () -> Unit,
  scope: CoroutineScope,
) {
  if (Firebase.auth.currentUser != null) {
    onAuthSuccess()
    return
  }
  val clientId = try {
    context.getString(R.string.default_web_client_id)
  } catch (_: Exception) {
    onUnauthenticated()
    return
  }
  val googleIdOption = GetGoogleIdOption.Builder()
    .setFilterByAuthorizedAccounts(true)
    .setServerClientId(clientId)
    .setAutoSelectEnabled(false)
    .build()
  val request = GetCredentialRequest.Builder()
    .addCredentialOption(googleIdOption)
    .build()
  scope.launch {
    try {
      val activity = context as? Activity
      val cred = credentialManager.getCredential(activity ?: context, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
        withContext(NonCancellable) {
          val authRes = Firebase.auth.signInWithCredential(
            GoogleAuthProvider.getCredential(googleCred.idToken, null)
          ).await()
          authRes.user?.uid?.let { uid ->
            val idEmail = googleCred.id.trim().lowercase(Locale.ROOT)
            if (idEmail.contains("@")) cachedGoogleEmailByUid[uid] = idEmail
          }
        }
        onAuthSuccess()
      } else {
        onUnauthenticated()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      onUnauthenticated()
    }
  }
}

fun onGoogleSignInClicked(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
  scope: CoroutineScope,
  onAuthCancelled: () -> Unit = {},
) {
  val clientId = try {
    context.getString(R.string.default_web_client_id)
  } catch (_: Exception) {
    onAuthError("تعذر العثور على إعدادات تسجيل الدخول بحساب Google.")
    return
  }
  val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
  val request = GetCredentialRequest.Builder()
    .addCredentialOption(signInOption)
    .build()
  scope.launch {
    try {
      val activity = context as? Activity
      val cred = credentialManager.getCredential(activity ?: context, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
        withContext(NonCancellable) {
          val authRes = Firebase.auth.signInWithCredential(
            GoogleAuthProvider.getCredential(googleCred.idToken, null)
          ).await()
          authRes.user?.let { user ->
            val idEmail = googleCred.id.trim().lowercase(Locale.ROOT)
            if (idEmail.contains("@")) cachedGoogleEmailByUid[user.uid] = idEmail
            try {
              user.getIdToken(false).await()
            } catch (_: Exception) {
            }
          }
        }
        onAuthSuccess()
      } else {
        onAuthError("نوع بيانات الاعتماد غير مدعوم.")
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
      onAuthCancelled()
    } catch (e: Exception) {
      Log.e("Auth", "Google Sign-In failed", e)
      onAuthError(friendlyAuthError(e))
    }
  }
}

fun signOutUser(
  credentialManager: CredentialManager,
  scope: CoroutineScope,
  onSignOutComplete: () -> Unit = {},
) {
  scope.launch {
    withContext(NonCancellable) {
      val uid = Firebase.auth.currentUser?.uid
      if (!uid.isNullOrBlank()) {
        cachedGoogleEmailByUid.remove(uid)
      }
      try {
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w("Auth", "Failed to clear credential state: ${e.message}")
      } finally {
        Firebase.auth.signOut()
        onSignOutComplete()
      }
    }
  }
}
