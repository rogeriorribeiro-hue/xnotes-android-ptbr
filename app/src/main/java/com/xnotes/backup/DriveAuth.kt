package com.xnotes.backup

import android.content.Context
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks

/** The Drive account has to be authorised on screen before anything can run in the background. */
class NeedsSignIn : Exception()

/** Access to Drive, limited to the files this app creates (`drive.file`). */
object DriveAuth {
    private const val SCOPE = "https://www.googleapis.com/auth/drive.file"

    fun authorize(context: Context): Task<AuthorizationResult> =
        Identity.getAuthorizationClient(context)
            .authorize(AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(SCOPE))).build())

    /** An access token without showing anything. Blocks; call off the main thread. */
    fun silentToken(context: Context): String {
        val result = Tasks.await(authorize(context))
        return result.accessToken?.takeUnless { result.hasResolution() } ?: throw NeedsSignIn()
    }
}
