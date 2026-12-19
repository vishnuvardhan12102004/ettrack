package com.example.data.ai

import com.example.data.remote.DiscoveryRepository
import com.example.model.AiChatMessage
import com.example.model.Destination
import com.example.model.PlaceCategory
import com.example.model.PlaceItem
import com.example.model.TripDayPlan
import com.example.model.TripPlanRequest
import com.example.model.TripPlanResult
import com.example.model.TripStop
import kotlinx.coroutines.delay
import java.util.Locale
import java.util.UUID

/**
 * Clearly labeled placeholder AI implementation used when Firebase AI Logic is not enabled.
 * Uses any real OpenStreetMap places already loaded for the destination to build a helpful
 * sample preview without claiming to invoke a live cloud LLM.
 */
class PlaceholderAiRepository : AiRepository {
    override val isLiveAiEnabled: Boolean = false

    override suspend fun askTravelAssistant(
        question: String,
        destination: Destination,
        placesByCategory: Map<PlaceCategory, List<PlaceItem>>,
        history: List<AiChatMessage>
    ): String {
        delay(450L)
        val q = question.lowercase(Locale.ROOT)
        val header = "[Sample Preview — enable Firebase for live Gemini AI]\n\n"
        val city = destination.name

        val body = when {
            "temple" in q || "worship" in q || "darshan" in q -> {
                val temples = placesByCategory[PlaceCategory.TEMPLES].orEmpty().take(5)
                if (temples.isNotEmpty()) {
                    buildString {
                        append("Sacred & worship places loaded near $city:\n")
                        temples.forEachIndexed { idx, p ->
                            append("${idx + 1}. ${p.name} (${p.formattedDistance()})")
                            p.openingHours?.let { append(" · Hours: $it") }
                            append("\n")
                        }
                        append("\nTip: Tap any temple in Discover to view directions, timings, and dress-code notes from OpenStreetMap.")
                    }
                } else {
                    "No temples are loaded yet for $city. Open the Famous Temples category to fetch live OpenStreetMap shrines nearby."
                }
            }

            "food" in q || "eat" in q || "restaurant" in q || "street" in q -> {
                val foods = placesByCategory[PlaceCategory.FOOD].orEmpty().take(5)
                if (foods.isNotEmpty()) {
                    buildString {
                        append("Dining & cafe spots fetched near $city:\n")
                        foods.forEachIndexed { idx, p ->
                            append("${idx + 1}. ${p.name} — ${p.cuisine ?: p.subType} (${p.formattedDistance()})\n")
                        }
                        append("\nTip: Check individual place cards for vegetarian notes and opening hours.")
                    }
                } else {
                    "Open the Food & Restaurants category around $city to load nearby restaurants, cafes, and bakeries live."
                }
            }

            "shop" in q || "market" in q || "mall" in q -> {
                val shops = placesByCategory[PlaceCategory.SHOPPING].orEmpty().take(5)
                if (shops.isNotEmpty()) {
                    buildString {
                        append("Markets & shopping stops near $city:\n")
                        shops.forEachIndexed { idx, p ->
                            append("${idx + 1}. ${p.name} — ${p.subType} (${p.formattedDistance()})\n")
                        }
                    }
                } else {
                    "Open Shopping & Markets to query malls, bazaars, jewellery, and handicraft stores around $city."
                }
            }

            "5 km" in q || "within 5" in q || "nearby" in q -> {
                val near = placesByCategory.values.flatten()
                    .filter { it.distanceKm <= 5.0 }
                    .sortedBy { it.distanceKm }
                    .take(6)
                if (near.isNotEmpty()) {
                    buildString {
                        append("Loaded places within 5 km of $city:\n")
                        near.forEachIndexed { idx, p ->
                            append("${idx + 1}. ${p.name} (${p.category.shortLabel}) — ${p.formattedDistance()} · ~${p.formattedTravelTime()}\n")
                        }
                    }
                } else {
                    "Switch to the Map tab and pick the 5 km filter to explore every loaded marker around $city."
                }
            }

            "one-day" in q || "1 day" in q || "plan" in q || "itinerary" in q -> {
                val sample = buildList {
                    placesByCategory[PlaceCategory.TEMPLES]?.firstOrNull()?.let { add("Morning: Visit ${it.name} (${it.formattedDistance()})") }
                    placesByCategory[PlaceCategory.TOURIST]?.firstOrNull()?.let { add("Late Morning: Explore ${it.name}") }
                    placesByCategory[PlaceCategory.FOOD]?.firstOrNull()?.let { add("Lunch: Try ${it.name}") }
                    placesByCategory[PlaceCategory.SHOPPING]?.firstOrNull()?.let { add("Evening: Browse ${it.name}") }
                }
                if (sample.isNotEmpty()) {
                    "Suggested sample 1-day outline for $city:\n\n" +
                        sample.joinToString("\n• ", prefix = "• ") +
                        "\n\nOpen the Planner tab for an interactive route map and multi-day itinerary."
                } else {
                    "Open the Smart Planner tab to generate a multi-day sample itinerary for $city with route distance and map pins."
                }
            }

            "budget" in q -> {
                val freeOrNear = placesByCategory.values.flatten()
                    .filter { it.fee?.contains("free", ignoreCase = true) == true || it.category == PlaceCategory.TEMPLES || it.category == PlaceCategory.TOURIST }
                    .sortedBy { it.distanceKm }
                    .take(5)
                buildString {
                    append("Sample budget tips for $city:\n")
                    append("• Prioritize walkable clusters under 2 km to save local transport.\n")
                    append("• Look for temples, parks, and public viewpoints with free entry.\n")
                    if (freeOrNear.isNotEmpty()) {
                        append("\nNearby options to start with:\n")
                        freeOrNear.forEach { append("• ${it.name} (${it.formattedDistance()})\n") }
                    }
                }
            }

            else -> {
                val highlights = placesByCategory.values.flatten()
                    .sortedBy { it.distanceKm }
                    .take(5)
                buildString {
                    append("Overview preview for $city:\n")
                    destination.summary?.let { append("$it\n\n") }
                    if (highlights.isNotEmpty()) {
                        append("Closest discovered highlights:\n")
                        highlights.forEach { append("• ${it.name} (${it.category.shortLabel}, ${it.formattedDistance()})\n") }
                    }
                    append("\nTry asking about temples, local food, shopping, places within 5 km, or open the Planner tab for a route itinerary.")
                }
            }
        }
        return header + body.trim()
    }

    override suspend fun generateSmartItinerary(
        request: TripPlanRequest,
        placesByCategory: Map<PlaceCategory, List<PlaceItem>>
    ): TripPlanResult {
        delay(550L)
        val city = request.destination.name
        val preferredCategories = if (request.interests.isNotEmpty()) request.interests else setOf(
            PlaceCategory.TEMPLES,
            PlaceCategory.TOURIST,
            PlaceCategory.FOOD,
            PlaceCategory.SHOPPING
        )

        val pool = preferredCategories
            .flatMap { cat -> placesByCategory[cat].orEmpty() }
            .distinctBy { it.id }
            .ifEmpty { placesByCategory.values.flatten().distinctBy { it.id } }
            .toMutableList()

        val timeSlots = listOf("08:30 AM", "11:00 AM", "01:15 PM", "03:45 PM", "06:15 PM")
        val dayPlans = mutableListOf<TripDayPlan>()
        var grandTotalKm = 0.0

        for (day in 1..request.days.coerceIn(1, 5)) {
            val selected = mutableListOf<PlaceItem>()
            // Pull up to 4 real places for this day
            repeat(4) {
                if (pool.isNotEmpty()) {
                    selected += pool.removeAt(0)
                }
            }

            val stops = mutableListOf<TripStop>()
            var dayDistance = 0.0
            var prevLat = request.destination.latitude
            var prevLon = request.destination.longitude

            if (selected.isNotEmpty()) {
                selected.forEachIndexed { idx, place ->
                    val segKm = DiscoveryRepository.haversineKm(prevLat, prevLon, place.latitude, place.longitude)
                    dayDistance += segKm
                    stops += TripStop(
                        order = idx + 1,
                        timeSlot = timeSlots.getOrElse(idx) { "Evening" },
                        title = place.name,
                        category = place.category,
                        notes = "${place.subType} · ${place.address}" + (place.openingHours?.let { " · Hours: $it" } ?: ""),
                        latitude = place.latitude,
                        longitude = place.longitude,
                        distanceFromPrevKm = segKm
                    )
                    prevLat = place.latitude
                    prevLon = place.longitude
                }
            } else {
                val cats = preferredCategories.toList()
                val slotLabels = listOf(
                    "Morning Landmark Walk",
                    "Local Heritage & Temple Visit",
                    "Regional Lunch Tasting",
                    "Evening Market & Sunset"
                )
                slotLabels.forEachIndexed { idx, label ->
                    val offsetLat = request.destination.latitude + ((idx - 1.5) * 0.008)
                    val offsetLon = request.destination.longitude + ((if (idx % 2 == 0) 1 else -1) * 0.007)
                    val segKm = DiscoveryRepository.haversineKm(prevLat, prevLon, offsetLat, offsetLon)
                    dayDistance += segKm
                    stops += TripStop(
                        order = idx + 1,
                        timeSlot = timeSlots[idx],
                        title = "$city — $label",
                        category = cats[idx % cats.size],
                        notes = "Sample stop around central $city (load live places first to populate exact venues).",
                        latitude = offsetLat,
                        longitude = offsetLon,
                        distanceFromPrevKm = segKm
                    )
                    prevLat = offsetLat
                    prevLon = offsetLon
                }
            }

            grandTotalKm += dayDistance
            val theme = when (day) {
                1 -> "Highlights & Sacred Heart of $city"
                2 -> "Culture, Flavors & Local Markets"
                3 -> "Hidden Gems & Scenic Escape"
                else -> "Leisure Exploration · Day $day"
            }
            dayPlans += TripDayPlan(
                dayNumber = day,
                theme = theme,
                stops = stops,
                totalDistanceKm = dayDistance
            )
        }

        val tips = listOf(
            "Sample preview generated locally — enable Firebase for personalized Gemini AI itineraries.",
            "Tailored for ${request.groupType.label} travel on a ${request.budgetTier.label} budget.",
            "Start temples and outdoor monuments early to avoid midday heat and peak queues.",
            "Tap any stop or open Google Maps to verify real-time traffic before departing."
        )

        return TripPlanResult(
            id = "trip_${UUID.randomUUID().toString().take(8)}",
            destinationName = city,
            days = request.days,
            groupType = request.groupType.label,
            budgetTier = request.budgetTier.label,
            totalDistanceKm = grandTotalKm,
            dayPlans = dayPlans,
            tips = tips,
            isSamplePreview = true
        )
    }
}
