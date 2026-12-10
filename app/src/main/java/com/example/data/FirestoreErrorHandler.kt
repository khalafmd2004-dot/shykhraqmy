package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write"),
}

fun handleFirestoreError(
  exception: Throwable,
  operationType: OperationType,
  path: String?,
): String {
  val causes = generateSequence(exception) { it.cause }
  val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
    ?: causes.firstOrNull { it !is CancellationException }
    ?: exception

  val currentUser = FirebaseAuth.getInstance().currentUser
  val providerInfoList = currentUser?.providerData?.map { provider ->
    JSONObject().apply {
      put("providerId", provider.providerId)
      put("email", provider.email)
    }
  } ?: emptyList()

  val authInfoJson = JSONObject().apply {
    put("userId", currentUser?.uid)
    put("email", currentUser?.email)
    put("emailVerified", currentUser?.isEmailVerified)
    put("tenantId", currentUser?.tenantId)
    put("providerInfo", JSONArray(providerInfoList))
  }

  val errorInfoJson = JSONObject().apply {
    put("error", rootError.message ?: rootError.toString())
    put("operationType", operationType.value)
    put("path", path)
    put("authInfo", authInfoJson)
  }

  val jsonString = errorInfoJson.toString()
  Log.e("FirestoreError", "Firestore Error: $jsonString")
  return jsonString
}

fun friendlyArabicError(exception: Throwable): String {
  val firestoreEx = generateSequence(exception) { it.cause }
    .filterIsInstance<FirebaseFirestoreException>()
    .firstOrNull()

  val message = firestoreEx?.message ?: exception.localizedMessage ?: ""
  return when {
    firestoreEx?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
      "لا تملك الصلاحية الكافية لتنفيذ هذه العملية."
    firestoreEx?.code == FirebaseFirestoreException.Code.UNAVAILABLE ->
      "تعذر الاتصال بقاعدة البيانات، تحقق من اتصال الإنترنت."
    message.contains("Quota exceeded", ignoreCase = true) ->
      "تم بلوغ الحد اليومي للخطة المجانية في قاعدة البيانات."
    exception is IllegalArgumentException || exception is IllegalStateException ->
      exception.message ?: "بيانات غير صالحة، يرجى المراجعة."
    else -> exception.message ?: "حدث خطأ غير متوقع، يرجى المحاولة مجدداً."
  }
}
