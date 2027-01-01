package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class OperationType {
    CREATE, UPDATE, DELETE, LIST, GET, WRITE
}

@Serializable
data class FirestoreErrorInfo(
    val error: String,
    val operationType: String,
    val path: String?,
    val authInfo: AuthInfo
) {
    @Serializable
    data class AuthInfo(
        val userId: String?,
        val email: String?,
        val emailVerified: Boolean,
        val isAnonymous: Boolean,
        val providerInfo: List<ProviderDetail>
    )

    @Serializable
    data class ProviderDetail(
        val providerId: String,
        val displayName: String?,
        val email: String?,
        val photoUrl: String?
    )
}

fun handleFirestoreError(
    exception: Exception,
    operationType: OperationType,
    path: String?
) {
    val auth = Firebase.auth
    val user = auth.currentUser
    val providers = user?.providerData?.map { p ->
        FirestoreErrorInfo.ProviderDetail(
            providerId = p.providerId,
            displayName = p.displayName,
            email = p.email,
            photoUrl = p.photoUrl?.toString()
        )
    } ?: emptyList()

    val info = FirestoreErrorInfo(
        error = exception.message ?: exception.toString(),
        operationType = operationType.name,
        path = path,
        authInfo = FirestoreErrorInfo.AuthInfo(
            userId = user?.uid,
            email = user?.email,
            emailVerified = user?.isEmailVerified ?: false,
            isAnonymous = user?.isAnonymous ?: false,
            providerInfo = providers
        )
    )
    Log.e("FirestoreError", Json.encodeToString(info), exception)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
