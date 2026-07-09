package com.example.actividad_10

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException

object GoogleSignInHelper {
    private var client: GoogleSignInClient? = null

    private fun getClient(context: Context): GoogleSignInClient {
        if (client == null) {
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestProfile()
                .build()
            client = GoogleSignIn.getClient(context, gso)
        }
        return client!!
    }

    fun getSignInIntent(context: Context): Intent {
        return getClient(context).signInIntent
    }

    fun getSignedInAccountFromIntent(data: Intent?): GoogleSignInAccount? {
        return try {
            GoogleSignIn.getSignedInAccountFromIntent(data)
                .getResult(ApiException::class.java)
        } catch (e: ApiException) {
            null
        }
    }

    fun isSignedIn(context: Context): Boolean {
        return GoogleSignIn.getLastSignedInAccount(context) != null
    }

    fun signOut(context: Context) {
        getClient(context).signOut()
    }
}
