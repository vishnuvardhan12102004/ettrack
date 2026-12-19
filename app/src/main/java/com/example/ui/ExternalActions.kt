package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.model.PlaceItem
import java.net.URLEncoder

object ExternalActions {
    fun openDirections(context: Context, lat: Double, lon: Double, label: String) {
        val encodedLabel = URLEncoder.encode(label, "UTF-8")
        val googleMapsUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lon")
        val geoUri = Uri.parse("geo:$lat,$lon?q=$lat,$lon($encodedLabel)")
        val intent = Intent(Intent.ACTION_VIEW, googleMapsUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallback = Intent(Intent.ACTION_VIEW, geoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            runCatching { context.startActivity(fallback) }
                .onFailure { Toast.makeText(context, "No maps app available", Toast.LENGTH_SHORT).show() }
        }
    }

    fun sharePlace(context: Context, place: PlaceItem) {
        val mapUrl = "https://www.google.com/maps/search/?api=1&query=${place.latitude},${place.longitude}"
        val text = buildString {
            append("${place.name} (${place.category.label})\n")
            append("Address: ${place.address}\n")
            place.openingHours?.let { append("Hours: $it\n") }
            place.fee?.let { append("Entry: $it\n") }
            append("Map: $mapUrl\n")
            append("Shared via ExploreX")
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, place.name)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Share ${place.name}"))
        }
    }

    fun dialPhone(context: Context, phone: String) {
        val clean = phone.filter { it.isDigit() || it == '+' }
        if (clean.isEmpty()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openWebsite(context: Context, url: String) {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return
        val scheme = uri.scheme?.lowercase()
        if (scheme != "https" && scheme != "http") return
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "Unable to open website", Toast.LENGTH_SHORT).show() }
    }
}
