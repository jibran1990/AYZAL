package com.ayzal.provider.update

import com.ayzal.core.model.ProviderUpdate
import com.ayzal.core.model.ProviderCapabilities
import com.ayzal.core.model.ProviderHealth
import com.ayzal.core.model.ProviderStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ProviderUpdateManagerTest {

    @Test
    fun providerUpdate_createsCorrectly() {
        val update = ProviderUpdate(
            title = "Nuvio Add-on v2.0",
            currentVersion = "1.0.0",
            availableVersion = "2.0.0",
            releaseNotes = "Bug fixes and improvements",
            mandatory = false
        )
        
        assertEquals("Nuvio Add-on v2.0", update.title)
        assertEquals("1.0.0", update.currentVersion)
        assertEquals("2.0.0", update.availableVersion)
        assertEquals("Bug fixes and improvements", update.releaseNotes)
        assertFalse(update.mandatory)
    }

    @Test
    fun providerUpdate_mandatory() {
        val mandatoryUpdate = ProviderUpdate(
            title = "Critical Security Update",
            currentVersion = "1.0.0",
            availableVersion = "1.0.1",
            releaseNotes = "Security patch",
            mandatory = true
        )
        
        assertTrue(mandatoryUpdate.mandatory)
    }

    @Test
    fun providerCapabilities_defaults() {
        val capabilities = ProviderCapabilities()
        
        assertTrue(capabilities.supportsCatalogues)
        assertTrue(capabilities.supportsMetadata)
        assertTrue(capabilities.supportsStreams)
        assertTrue(capabilities.supportsSubtitles)
        assertTrue(capabilities.supportsSearch)
        assertTrue(capabilities.supportsConfiguration)
    }

    @Test
    fun providerHealth_enum_values() {
        assertEquals(ProviderHealth.HEALTHY, ProviderHealth.valueOf("HEALTHY"))
        assertEquals(ProviderHealth.DEGRADED, ProviderHealth.valueOf("DEGRADED"))
        assertEquals(ProviderHealth.UNHEALTHY, ProviderHealth.valueOf("UNHEALTHY"))
        assertEquals(ProviderHealth.UNKNOWN, ProviderHealth.valueOf("UNKNOWN"))
    }

    @Test
    fun providerStatus_createsCorrectly() {
        val status = ProviderStatus(
            name = "Nuvio Add-on",
            ecosystem = "NUVIO",
            version = "1.0.0",
            isEnabled = true,
            isInstalled = true,
            healthStatus = ProviderHealth.HEALTHY,
            capabilities = ProviderCapabilities(
                supportsCatalogues = true,
                supportsMetadata = true,
                supportsStreams = true,
                supportsSubtitles = true,
                supportsSearch = true,
                supportsConfiguration = true
            )
        )
        
        assertEquals("Nuvio Add-on", status.name)
        assertEquals("NUVIO", status.ecosystem)
        assertEquals("1.0.0", status.version)
        assertTrue(status.isEnabled)
        assertTrue(status.isInstalled)
        assertEquals(ProviderHealth.HEALTHY, status.healthStatus)
    }

    @Test
    fun updateResult_createsCorrectly() {
        val result = com.ayzal.provider.update.UpdateResult(
            success = true,
            updateTitle = "Nuvio Add-on v2.0",
            message = "Update installed successfully"
        )
        
        assertTrue(result.success)
        assertEquals("Nuvio Add-on v2.0", result.updateTitle)
        assertEquals("Update installed successfully", result.message)
        assertNotNull(result.timestamp)
    }

    @Test
    fun providerRefreshResult_createsCorrectly() {
        val result = com.ayzal.provider.update.ProviderRefreshResult(
            ecosystem = "NUVIO",
            success = true,
            message = "Refreshed successfully"
        )
        
        assertEquals("NUVIO", result.ecosystem)
        assertTrue(result.success)
        assertEquals("Refreshed successfully", result.message)
        assertNotNull(result.timestamp)
    }

    @Test
    fun updateRecord_createsCorrectly() {
        val record = com.ayzal.provider.update.UpdateRecord(
            checkTime = System.currentTimeMillis(),
            updatesFound = 3,
            updatesInstalled = 1,
            success = true,
            updateTitle = "Nuvio Add-on v2.0"
        )
        
        assertEquals(3, record.updatesFound)
        assertEquals(1, record.updatesInstalled)
        assertTrue(record.success)
        assertEquals("Nuvio Add-on v2.0", record.updateTitle)
        assertNotNull(record.checkTime)
    }

    @Test
    fun providerUpdateManager_constants() {
        assertEquals(24, com.ayzal.provider.update.ProviderUpdateManager.Companion.DEFAULT_UPDATE_INTERVAL_HOURS)
        assertEquals(1, com.ayzal.provider.update.ProviderUpdateManager.Companion.MIN_UPDATE_INTERVAL_HOURS)
    }
}