package com.example.ui.util

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val PENDING_SITE_KEY_PLACEHOLDER = "recaptcha-site-key-pending-publish"

/**
 * Production-only Firebase App Check configuration using reCAPTCHA Enterprise.
 * Contains zero debug provider or debug token references.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val resId = context.resources.getIdentifier(
            RECAPTCHA_SITE_KEY_RES,
            "string",
            context.packageName
        )
        if (resId == 0) {
            Log.w(TAG, "recaptcha_site_key string resource not found; App Check remains unconfigured.")
            return
        }

        val siteKey = context.getString(resId).trim()
        if (siteKey.isBlank() || siteKey == PENDING_SITE_KEY_PLACEHOLDER) {
            Log.w(TAG, "recaptcha_site_key is not configured for release; App Check remains unconfigured.")
            return
        }

        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
        )
        Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize release Firebase App Check", e)
    }
}
