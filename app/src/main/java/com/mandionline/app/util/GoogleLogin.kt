package com.mandionline.app.util

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.mandionline.app.BuildConfig
import com.mandionline.app.data.Backend
import java.security.MessageDigest
import java.util.UUID

/** Google sign-in through Android's account sheet, then login to Supabase with the Google ID token. */
object GoogleLogin {

    sealed interface Result {
        data object Success : Result
        data object Cancelled : Result
        data class Failed(val reason: String) : Result
    }

    /** [activityContext] must be the Activity (the account sheet is shown over it). */
    suspend fun signIn(activityContext: Context): Result {
        if (!Backend.googleConfigured) return Result.Failed("not configured")
        return try {
            val rawNonce = UUID.randomUUID().toString()
            val hashedNonce = MessageDigest.getInstance("SHA-256")
                .digest(rawNonce.toByteArray())
                .joinToString("") { "%02x".format(it) }
            val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                .setNonce(hashedNonce)
                .build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val credential = CredentialManager.create(activityContext)
                .getCredential(activityContext, request).credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val google = GoogleIdTokenCredential.createFrom(credential.data)
                Backend.signInWithGoogleIdToken(google.idToken, rawNonce)
                Result.Success
            } else {
                Result.Failed("unexpected credential")
            }
        } catch (e: GetCredentialCancellationException) {
            Result.Cancelled
        } catch (e: Exception) {
            Result.Failed(e.javaClass.simpleName)
        }
    }

    suspend fun signOut(context: Context) {
        runCatching { Backend.signOut() }
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }
}
