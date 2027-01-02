package com.ayzal.qrcode

import android.content.Context
import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.WriterException
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.UUID

/**
 * QR Code generator for device pairing and setup.
 * 
 * Generates QR codes that can be scanned by another device to:
 * - Pair a TV with a mobile device
 * - Share sync credentials
 * - Transfer playback position
 * - Quick setup without typing URLs
 */
class QrCodeGenerator {

    private val qrCodeWriter = QRCodeWriter()

    /**
     * Generate a QR code bitmap for device pairing.
     * 
     * The QR code contains a pairing URL that includes:
     * - Device ID
     * - Pairing code
     * - Sync server URL
     */
    fun generatePairingQrCode(
        deviceId: String,
        pairingCode: String,
        syncServerUrl: String,
        size: Int = 500
    ): Bitmap {
        val pairingData = buildPairingData(deviceId, pairingCode, syncServerUrl)
        return generateQrCode(pairingData, size)
    }

    /**
     * Generate a QR code bitmap for sync setup.
     * 
     * Contains sync credentials for a new device to connect to
     * an existing device's cloud sync account.
     */
    fun generateSetupQrCode(
        syncToken: String,
        deviceId: String,
        size: Int = 500
    ): Bitmap {
        val setupData = buildSetupData(syncToken, deviceId)
        return generateQrCode(setupData, size)
    }

    /**
     * Generate a QR code bitmap for sharing a profile.
     * 
     * Contains a profile ID that can be scanned to import
     * watch history and watchlist from another device.
     */
    fun generateProfileShareQrCode(
        profileId: String,
        size: Int = 500
    ): Bitmap {
        val profileData = buildProfileShareData(profileId)
        return generateQrCode(profileData, size)
    }

    /**
     * Generate a QR code bitmap for any text data.
     */
    fun generateQrCode(data: String, size: Int): Bitmap {
        val hints = mapOf(
            com.google.zxing.EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8"
        )

        val bitMatrix: BitMatrix
        try {
            bitMatrix = qrCodeWriter.encode(data, BarcodeFormat.QR_CODE, size, size, hints)
        } catch (e: WriterException) {
            throw RuntimeException("Failed to generate QR code: ${e.message}", e)
        }

        return bitmapFromBitMatrix(bitMatrix, size)
    }

    /**
     * Generate a random pairing code for device setup.
     * Format: XXXX-XXXX (8 alphanumeric characters)
     */
    fun generatePairingCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val sb = StringBuilder(8)
        for (i in 0 until 8) {
            sb.append(chars[(Math.random() * chars.length).toInt()])
        }
        return "${sb.substring(0, 4)}-${sb.substring(4)}"
    }

    /**
     * Parse a pairing QR code data string.
     * Returns null if the data is not valid pairing data.
     */
    fun parsePairingData(data: String): PairingData? {
        return try {
            val parts = data.split("|")
            if (parts.size != 3) return null
            PairingData(
                deviceId = parts[0],
                pairingCode = parts[1],
                syncServerUrl = parts[2]
            )
        } catch (e: Exception) {
            null
        }
    }

    // --- Private Helpers ---

    private fun buildPairingData(deviceId: String, pairingCode: String, syncServerUrl: String): String {
        return "$deviceId|$pairingCode|$syncServerUrl"
    }

    private fun buildSetupData(syncToken: String, deviceId: String): String {
        return "ayzal_setup|$deviceId|$syncToken"
    }

    private fun buildProfileShareData(profileId: String): String {
        return "ayzal_profile|$profileId"
    }

    private fun bitmapFromBitMatrix(matrix: BitMatrix, size: Int): Bitmap {
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)

        for (y in 0 until height) {
            for (x in 0 until width) {
                pixels[y * width + x] = if (matrix[x, y]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
            }
        }

        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }
}

/**
 * Parsed pairing data from a QR code.
 */
data class PairingData(
    val deviceId: String,
    val pairingCode: String,
    val syncServerUrl: String
)

/**
 * Pairing request sent to the server to complete device pairing.
 */
data class PairingRequest(
    val deviceId: String,
    val pairingCode: String,
    val targetDeviceId: String
)

/**
 * Pairing response from the server.
 */
data class PairingResponse(
    val success: Boolean,
    val syncToken: String?,
    val error: String?,
    val expiresAt: Long?
)

/**
 * QR code scan result.
 */
data class QrCodeScanResult(
    val success: Boolean,
    val data: String?,
    val error: String?,
    val pairingData: PairingData?
)