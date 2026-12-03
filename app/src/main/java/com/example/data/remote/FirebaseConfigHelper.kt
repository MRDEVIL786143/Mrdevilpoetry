package com.example.data.remote

import android.content.Context
import com.google.firebase.FirebaseApp

object FirebaseConfigHelper {

    fun isConfigured(context: Context): Boolean {
        val resId = context.resources.getIdentifier("google_app_id", "string", context.packageName)
        if (resId == 0) return false
        val appId = runCatching { context.getString(resId) }.getOrNull()?.trim().orEmpty()
        if (appId.isBlank() || appId.contains("placeholder", ignoreCase = true) || appId == "1:000000000000:android:0000000000000000") {
            return false
        }
        val projectIdRes = context.resources.getIdentifier("project_id", "string", context.packageName)
        if (projectIdRes != 0) {
            val projectId = runCatching { context.getString(projectIdRes) }.getOrNull()?.trim().orEmpty()
            if (projectId.isBlank() || projectId == "remixed-project-id") return false
        }
        return ensureInitialized(context) != null
    }

    fun ensureInitialized(context: Context): FirebaseApp? {
        return try {
            val existing = FirebaseApp.getApps(context)
            if (existing.isNotEmpty()) {
                existing.first()
            } else {
                FirebaseApp.initializeApp(context)
            }
        } catch (_: Throwable) {
            null
        }
    }
}
