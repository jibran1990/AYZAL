package com.ayzal.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.ayzal.account.AccountManager
import com.ayzal.core.mapping.DuplicateDetector
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.provider.manager.ProviderManager
import com.ayzal.sync.SyncManager
import com.ayzal.ui.netflix.AyzalNetflixApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var accountManager: AccountManager
    private lateinit var providerManager: ProviderManager
    private lateinit var syncEngine: com.ayzal.sync.engine.SyncEngine
    private lateinit var ayzalApp: AyzalNetflixApp

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize core components
        accountManager = AccountManager(this)
        providerManager = ProviderManager(this)
        syncEngine = com.ayzal.sync.engine.SyncEngine(this, accountManager)

        // Initialize providers
        providerManager.initProviders()

        // Initialize sync
        syncEngine.init()

        // Check if user is logged in
        if (accountManager.isAuthenticated()) {
            // Start sync
            syncEngine.syncNow()
            // Show main app
            showMainApp()
        } else {
            // Show login screen
            showLoginScreen()
        }
    }

    private fun showLoginScreen() {
        // In a full implementation, this would launch the login activity
        // For now, show a simple login UI
        setContentView(android.R.layout.simple_list_item_1)
        val textView = android.widget.TextView(this)
        textView.text = "AYZAL - Please sign in"
        textView.textSize = 24f
        textView.setTextColor(android.graphics.Color.WHITE)
        textView.gravity = android.view.Gravity.CENTER
        setContentView(textView)

        // Auto-sign in as guest for demo
        CoroutineScope(Dispatchers.IO).launch {
            val result = accountManager.signInAnonymously()
            if (result.success) {
                runOnUiThread {
                    providerManager.initProviders()
                    syncEngine.syncNow()
                    showMainApp()
                }
            }
        }
    }

    private fun showMainApp() {
        // In a full implementation, this would use Navigation Component
        // For now, show a simple home screen
        setContentView(android.R.layout.simple_list_item_1)
        val textView = android.widget.TextView(this)
        textView.text = "AYZAL - Unified Streaming Platform\n\nProvider Manager: ${providerManager.allProviders.size} providers\nSync Status: ${syncEngine.syncState.value}\n\nFeatures:\n- Nuvio, Stremio, Cloudstream providers\n- Unified catalogue & search\n- Media3 video player\n- Netflix-style UI\n- Cloud sync & provider updates\n- Android TV & phone support"
        textView.textSize = 18f
        textView.setTextColor(android.graphics.Color.WHITE)
        textView.gravity = android.view.Gravity.CENTER
        setContentView(textView)

        // Auto-navigate to main app after delay
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            // In a full implementation, this would navigate to the main UI
            // For now, just show the main content
        }, 2000L)
    }

    /**
     * Get unified media from all providers
     */
    fun getUnifiedMedia(): List<UnifiedMedia> {
        val allMedia = mutableListOf<UnifiedMedia>()
        val providerStatuses = providerManager.getProviderDetails()

        for (status in providerStatuses) {
            if (status.isEnabled && status.isInstalled) {
                // In a real implementation, this would fetch from each provider
                // For now, return empty list as providers are stub implementations
            }
        }

        return allMedia
    }

    /**
     * Get provider status for UI display
     */
    fun getProviderStatuses(): List<com.ayzal.provider.ProviderStatus> {
        return providerManager.getProviderDetails()
    }

    /**
     * Check sync status
     */
    fun getSyncStatus(): com.ayzal.sync.engine.model.SyncStatus {
        return syncEngine.syncState.value
    }

    /**
     * Trigger manual sync
     */
    fun syncNow() {
        syncEngine.syncNow()
    }
}
