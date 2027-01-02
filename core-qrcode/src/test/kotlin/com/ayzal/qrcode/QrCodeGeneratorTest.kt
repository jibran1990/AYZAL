package com.ayzal.qrcode

import com.ayzal.qrcode.QrCodeGenerator
import com.ayzal.qrcode.PairingData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QrCodeGeneratorTest {

    @Test
    fun generatePairingCode_returnsCorrectFormat() {
        val generator = QrCodeGenerator()
        val code = generator.generatePairingCode()

        // Format: XXXX-XXXX (8 alphanumeric characters)
        assertEquals(9, code.length)
        assertEquals('-', code[4])
        assertTrue(code.substring(0, 4).all { it.isLetterOrDigit() })
        assertTrue(code.substring(5, 9).all { it.isLetterOrDigit() })
    }

    @Test
    fun generatePairingQrCode_createsBitmap() {
        val generator = QrCodeGenerator()
        val bitmap = generator.generatePairingQrCode(
            deviceId = "device_123",
            pairingCode = "ABCD-1234",
            syncServerUrl = "https://sync.ayzal.com",
            size = 500
        )

        assertNotNull(bitmap)
        assertEquals(500, bitmap.width)
        assertEquals(500, bitmap.height)
        bitmap.recycle()
    }

    @Test
    fun generateSetupQrCode_createsBitmap() {
        val generator = QrCodeGenerator()
        val bitmap = generator.generateSetupQrCode(
            syncToken = "sync_token_xyz",
            deviceId = "device_456",
            size = 300
        )

        assertNotNull(bitmap)
        assertEquals(300, bitmap.width)
        assertEquals(300, bitmap.height)
        bitmap.recycle()
    }

    @Test
    fun generateProfileShareQrCode_createsBitmap() {
        val generator = QrCodeGenerator()
        val bitmap = generator.generateProfileShareQrCode(
            profileId = "profile_789",
            size = 400
        )

        assertNotNull(bitmap)
        assertEquals(400, bitmap.width)
        assertEquals(400, bitmap.height)
        bitmap.recycle()
    }

    @Test
    fun parsePairingData_validData() {
        val generator = QrCodeGenerator()
        val data = generator.parsePairingData("device_123|ABCD-1234|https://sync.ayzal.com")

        assertNotNull(data)
        assertEquals("device_123", data.deviceId)
        assertEquals("ABCD-1234", data.pairingCode)
        assertEquals("https://sync.ayzal.com", data.syncServerUrl)
    }

    @Test
    fun parsePairingData_invalidData() {
        val generator = QrCodeGenerator()
        
        // Too few parts
        assertNull(generator.parsePairingData("device_123|ABCD-1234"))
        
        // Too many parts
        assertNull(generator.parsePairingData("device_123|ABCD-1234|url|extra"))
        
        // Empty string
        assertNull(generator.parsePairingData(""))
    }

    @Test
    fun pairingRequest_createsCorrectly() {
        val request = com.ayzal.qrcode.PairingRequest(
            deviceId = "device_1",
            pairingCode = "ABCD-1234",
            targetDeviceId = "device_2"
        )
        assertEquals("device_1", request.deviceId)
        assertEquals("ABCD-1234", request.pairingCode)
        assertEquals("device_2", request.targetDeviceId)
    }

    @Test
    fun pairingResponse_createsCorrectly() {
        val response = com.ayzal.qrcode.PairingResponse(
            success = true,
            syncToken = "token_xyz",
            error = null,
            expiresAt = System.currentTimeMillis() + 3600000
        )
        assertTrue(response.success)
        assertEquals("token_xyz", response.syncToken)
        assertNull(response.error)
    }

    @Test
    fun qrCodeScanResult_createsCorrectly() {
        val result = com.ayzal.qrcode.QrCodeScanResult(
            success = true,
            data = "device_1|ABCD-1234|https://sync.ayzal.com",
            error = null,
            pairingData = null
        )
        assertTrue(result.success)
        assertEquals("device_1|ABCD-1234|https://sync.ayzal.com", result.data)
        assertNull(result.error)
        assertNull(result.pairingData)
    }
}