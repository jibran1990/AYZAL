package com.ayzal.player.ui.longpress

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import com.ayzal.core.model.UnifiedMedia
import com.ayzal.ui.netflix.AyzalNetflixTheme.*

/**
 * Stream selection dialog shown when long-pressing Play button.
 * Displays available streams with quality badges, language tags, provider info,
 * and copy-link button per stream.
 */
class StreamSelectionDialog(
    context: Context,
    private val streams: List<StreamSource>,
    private val media: UnifiedMedia?,
    private val onSelection: (StreamSelectionResult) -> Unit
) : androidx.appcompat.app.AlertDialog(context, R.style.AyzalDialogTheme) {

    private lateinit var listView: android.widget.ListView
    private lateinit var copyDefaultButton: android.widget.Button

    init {
        setContentView(R.layout.ayzaal_stream_selection_dialog)
        setCancelable(true)
        setCanceledOnTouchOutside(true)

        val titleView = findViewById<TextView>(R.id.ayzaal_stream_selection_title)
        titleView.text = media?.let { "Select Source: ${it.title}" } ?: "Select Stream Source"

        copyDefaultButton = findViewById(R.id.ayzaal_copy_default_button)
        copyDefaultButton.setOnClickListener {
            copyDefaultLink()
        }

        listView = findViewById(R.id.ayzaal_stream_list)
        val adapter = StreamSourceAdapter(context, streams)
        listView.adapter = adapter

        listView.setOnItemClickListener { _, _, position, _ ->
            val selected = streams[position]
            onSelection(StreamSelectionResult(selected, SelectionAction.PLAY_STREAM))
            dismiss()
        }

        val closeButton = findViewById<Button>(R.id.ayzaal_close_button)
        closeButton.setOnClickListener {
            onSelection(StreamSelectionResult(null, SelectionAction.CANCEL))
            dismiss()
        }
    }

    private fun copyDefaultLink() {
        val stream = streams.firstOrNull()
        if (stream != null) {
            ClipboardUtils.copyStreamUrl(context, stream.url)
            ClipboardUtils.showToast(context, "Stream link copied to clipboard")
            onSelection(StreamSelectionResult(stream, SelectionAction.COPY_LINK))
            dismiss()
        }
    }

    private class StreamSourceAdapter(
        private val context: Context,
        private val streams: List<StreamSource>
    ) : ArrayAdapter<StreamSource>(context, R.layout.ayzaal_stream_item, streams) {

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.ayzaal_stream_item, parent, false)

            val stream = streams[position]

            val titleView = view.findViewById<TextView>(R.id.ayzaal_stream_title)
            val qualityBadge = view.findViewById<TextView>(R.id.ayzaal_stream_quality)
            val languageBadge = view.findViewById<TextView>(R.id.ayzaal_stream_language)
            val providerText = view.findViewById<TextView>(R.id.ayzaal_stream_provider)
            val sizeText = view.findViewById<TextView>(R.id.ayzaal_stream_size)
            val copyButton = view.findViewById<Button>(R.id.ayzaal_stream_copy)

            titleView.text = stream.title

            if (stream.quality != null) {
                qualityBadge.text = stream.quality
                qualityBadge.visibility = View.VISIBLE
                qualityBadge.setTextColor(qualityColor(stream.quality))
            } else {
                qualityBadge.visibility = View.GONE
            }

            if (stream.language != null) {
                languageBadge.text = stream.language
                languageBadge.visibility = View.VISIBLE
            } else {
                languageBadge.visibility = View.GONE
            }

            providerText.text = stream.providerName

            if (stream.fileSize != null && stream.fileSize > 0) {
                sizeText.text = formatFileSize(stream.fileSize)
                sizeText.visibility = View.VISIBLE
            } else {
                sizeText.visibility = View.GONE
            }

            copyButton.setOnClickListener {
                ClipboardUtils.copyStreamUrl(context, stream.url)
                ClipboardUtils.showToast(context, "Stream link copied to clipboard")
            }

            return view
        }

        private fun qualityColor(quality: String): Int {
            return when (quality.lowercase()) {
                "4k", "uhd" -> Color.parseColor("#FF00FF")
                "1080p" -> Color.parseColor("#00FF00")
                "720p" -> Color.parseColor("#00CCFF")
                "480p" -> Color.parseColor("#FFFF00")
                else -> Color.parseColor("#FFFFFF")
            }
        }

        private fun formatFileSize(bytes: Long): String {
            val kb = bytes / 1024
            val mb = kb / 1024
            val gb = mb / 1024
            return when {
                gb > 0 -> "${gb} GB"
                mb > 0 -> "${mb} MB"
                kb > 0 -> "${kb} KB"
                else -> "$bytes B"
            }
        }
    }
}