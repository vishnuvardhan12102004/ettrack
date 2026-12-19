package com.example.data.remote

import com.example.model.Destination
import com.example.model.PlaceCategory
import com.example.model.PlaceItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

class DiscoveryRepository(
    private val nominatimApi: NominatimApi = ExploreNetworkClient.nominatimApi,
    private val overpassApi: OverpassApi = ExploreNetworkClient.overpassApi,
    private val wikipediaApi: WikipediaApi = ExploreNetworkClient.wikipediaApi
) {
    private val categoryCache = mutableMapOf<String, List<PlaceItem>>()
    private val wikiNearbyCache = mutableMapOf<String, List<WikiPageItem>>()

    suspend fun searchLocations(query: String): Result<List<Destination>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext Result.success(emptyList())
        try {
            val results = nominatimApi.searchPlaces(query = trimmed, limit = 8)
            val destinations = results.mapNotNull { place ->
                val lat = place.lat.toDoubleOrNull() ?: return@mapNotNull null
                val lon = place.lon.toDoubleOrNull() ?: return@mapNotNull null
                val cleanName = place.name?.takeIf { it.isNotBlank() }
                    ?: place.address?.city
                    ?: place.address?.town
                    ?: place.address?.village
                    ?: place.displayName.substringBefore(",").trim()
                val region = listOfNotNull(
                    place.address?.stateDistrict ?: place.address?.county,
                    place.address?.state
                ).distinct().joinToString(", ")
                val country = place.address?.country.orEmpty()
                Destination(
                    id = "nom_${place.placeId}",
                    name = cleanName,
                    displayName = place.displayName,
                    region = region,
                    country = country,
                    latitude = lat,
                    longitude = lon,
                    lastUpdatedLabel = currentTimestampLabel()
                )
            }
            Result.success(destinations)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reverseGeocode(lat: Double, lon: Double): Result<Destination> = withContext(Dispatchers.IO) {
        try {
            val place = nominatimApi.reverseGeocode(lat = lat, lon = lon)
            val name = place.address?.city
                ?: place.address?.town
                ?: place.address?.village
                ?: place.address?.suburb
                ?: place.name?.takeIf { it.isNotBlank() }
                ?: "Current Location"
            val region = listOfNotNull(place.address?.state, place.address?.country).joinToString(", ")
            Result.success(
                Destination(
                    id = "geo_${place.placeId}",
                    name = name,
                    displayName = place.displayName.ifBlank { name },
                    region = place.address?.state.orEmpty(),
                    country = place.address?.country.orEmpty(),
                    latitude = lat,
                    longitude = lon,
                    summary = region.takeIf { it.isNotBlank() }?.let { "Discovered around $it via OpenStreetMap." },
                    lastUpdatedLabel = currentTimestampLabel()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun enrichDestination(destination: Destination): Destination = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(destination.name.replace(" ", "_"), "UTF-8")
            val summary = wikipediaApi.getSummary(encoded)
            destination.copy(
                summary = summary.extract?.takeIf { it.isNotBlank() } ?: destination.summary,
                imageUrl = summary.thumbnail?.source ?: summary.originalimage?.source ?: destination.imageUrl,
                lastUpdatedLabel = currentTimestampLabel()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            destination
        }
    }

    suspend fun fetchPlacesByCategory(
        lat: Double,
        lon: Double,
        category: PlaceCategory,
        radiusMeters: Int = 8000,
        forceRefresh: Boolean = false
    ): Result<List<PlaceItem>> = withContext(Dispatchers.IO) {
        val cacheKey = "${formatCoord(lat)}_${formatCoord(lon)}_${category.id}_$radiusMeters"
        if (!forceRefresh) {
            categoryCache[cacheKey]?.let { return@withContext Result.success(it) }
        }
        try {
            val ql = buildOverpassQuery(lat, lon, category, radiusMeters)
            val response = overpassApi.queryPlaces(ql)
            val wikiPages = fetchWikiNearbyCached(lat, lon, radiusMeters.coerceAtMost(10000))

            val seenNames = mutableSetOf<String>()
            val items = response.elements.mapNotNull { elem ->
                val tags = elem.tags ?: return@mapNotNull null
                val name = tags["name:en"]?.takeIf { it.isNotBlank() }
                    ?: tags["name"]?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val normName = name.lowercase(Locale.ROOT).trim()
                if (!seenNames.add(normName)) return@mapNotNull null

                val pLat = elem.lat ?: elem.center?.lat ?: return@mapNotNull null
                val pLon = elem.lon ?: elem.center?.lon ?: return@mapNotNull null
                val distKm = haversineKm(lat, lon, pLat, pLon)
                val minutes = estimateTravelMinutes(distKm)
                val matchedWiki = findBestWikiMatch(name, wikiPages)

                val addressParts = listOfNotNull(
                    tags["addr:housenumber"],
                    tags["addr:street"],
                    tags["addr:suburb"] ?: tags["addr:neighbourhood"],
                    tags["addr:city"],
                    tags["addr:postcode"]
                ).filter { it.isNotBlank() }
                val address = if (addressParts.isNotEmpty()) {
                    addressParts.joinToString(", ")
                } else {
                    String.format(Locale.US, "Near %.4f, %.4f", pLat, pLon)
                }

                val subType = resolveSubType(category, tags)
                val rawWebsite = tags["website"] ?: tags["contact:website"]
                val safeWebsite = normalizeSafeUrl(rawWebsite)
                val phone = tags["phone"] ?: tags["contact:phone"]
                val fee = tags["fee"]?.let { value ->
                    when (value.lowercase(Locale.ROOT)) {
                        "yes" -> tags["charge"] ?: "Entry fee applies"
                        "no" -> "Free entry"
                        else -> value
                    }
                }
                val extraNotes = buildExtraNotes(category, tags)

                PlaceItem(
                    id = "${elem.type}_${elem.id}",
                    name = name,
                    category = category,
                    subType = subType,
                    latitude = pLat,
                    longitude = pLon,
                    address = address,
                    distanceKm = distKm,
                    estTravelMinutes = minutes,
                    openingHours = tags["opening_hours"],
                    phone = phone,
                    website = safeWebsite,
                    fee = fee,
                    cuisine = tags["cuisine"]?.replace(";", ", ")?.replaceFirstChar { it.uppercase() },
                    description = matchedWiki?.extract ?: tags["description"],
                    religion = tags["religion"]?.replaceFirstChar { it.uppercase() },
                    extraNotes = extraNotes,
                    imageUrl = matchedWiki?.thumbnail?.source,
                    wikiTitle = tags["wikipedia"]?.substringAfter(":") ?: matchedWiki?.title,
                    sourceLabel = "OpenStreetMap · Updated ${currentTimestampLabel()}"
                )
            }
                .sortedBy { it.distanceKm }
                .take(40)

            categoryCache[cacheKey] = items
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchDestinationOverview(
        destination: Destination
    ): Map<PlaceCategory, List<PlaceItem>> = withContext(Dispatchers.IO) {
        val lat = destination.latitude
        val lon = destination.longitude
        val radius = 10000
        val wikiPages = fetchWikiNearbyCached(lat, lon, radius)

        val ql = """
            [out:json][timeout:20];
            (
              nwr["amenity"="place_of_worship"]["name"](around:$radius,$lat,$lon);
              nwr["tourism"~"^(attraction|museum|viewpoint|monument|theme_park|zoo|gallery)$"]["name"](around:$radius,$lat,$lon);
              nwr["historic"~"^(monument|memorial|castle|fort|palace|ruins|temple)$"]["name"](around:$radius,$lat,$lon);
              nwr["amenity"~"^(restaurant|cafe|bakery)$"]["name"](around:6000,$lat,$lon);
              nwr["shop"~"^(mall|department_store|jewelry|clothes)$"]["name"](around:8000,$lat,$lon);
              nwr["amenity"="marketplace"]["name"](around:8000,$lat,$lon);
              nwr["tourism"~"^(hotel|resort|guest_house|hostel)$"]["name"](around:8000,$lat,$lon);
            );
            out center 120;
        """.trimIndent()

        val resultMap = mutableMapOf<PlaceCategory, MutableList<PlaceItem>>()
        PlaceCategory.entries.forEach { resultMap[it] = mutableListOf() }

        try {
            val response = overpassApi.queryPlaces(ql)
            val seen = mutableSetOf<String>()
            response.elements.forEach { elem ->
                val tags = elem.tags ?: return@forEach
                val name = tags["name:en"]?.takeIf { it.isNotBlank() }
                    ?: tags["name"]?.takeIf { it.isNotBlank() }
                    ?: return@forEach
                val norm = name.lowercase(Locale.ROOT).trim()
                if (!seen.add(norm)) return@forEach
                val pLat = elem.lat ?: elem.center?.lat ?: return@forEach
                val pLon = elem.lon ?: elem.center?.lon ?: return@forEach
                val category = classifyTags(tags) ?: return@forEach
                val distKm = haversineKm(lat, lon, pLat, pLon)
                val matchedWiki = findBestWikiMatch(name, wikiPages)

                val item = PlaceItem(
                    id = "${elem.type}_${elem.id}",
                    name = name,
                    category = category,
                    subType = resolveSubType(category, tags),
                    latitude = pLat,
                    longitude = pLon,
                    address = buildShortAddress(tags, pLat, pLon),
                    distanceKm = distKm,
                    estTravelMinutes = estimateTravelMinutes(distKm),
                    openingHours = tags["opening_hours"],
                    phone = tags["phone"] ?: tags["contact:phone"],
                    website = normalizeSafeUrl(tags["website"] ?: tags["contact:website"]),
                    fee = tags["fee"]?.let { if (it == "no") "Free entry" else tags["charge"] ?: "Entry fee applies" },
                    cuisine = tags["cuisine"]?.replace(";", ", ")?.replaceFirstChar { it.uppercase() },
                    description = matchedWiki?.extract ?: tags["description"],
                    religion = tags["religion"]?.replaceFirstChar { it.uppercase() },
                    extraNotes = buildExtraNotes(category, tags),
                    imageUrl = matchedWiki?.thumbnail?.source,
                    wikiTitle = tags["wikipedia"]?.substringAfter(":") ?: matchedWiki?.title,
                    sourceLabel = "OpenStreetMap · Updated ${currentTimestampLabel()}"
                )
                resultMap[category]?.add(item)
            }
            // Sort so places with photos & closer proximity surface first
            resultMap.keys.forEach { key ->
                val sorted = resultMap[key].orEmpty()
                    .sortedWith(
                        compareByDescending<PlaceItem> { !it.imageUrl.isNullOrBlank() }
                            .thenByDescending { !it.description.isNullOrBlank() }
                            .thenBy { it.distanceKm }
                    )
                    .take(12)
                resultMap[key] = sorted.toMutableList()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Return empty buckets gracefully; UI shows retry state when empty
        }
        resultMap
    }

    private suspend fun fetchWikiNearbyCached(lat: Double, lon: Double, radius: Int): List<WikiPageItem> {
        val key = "${formatCoord(lat)}_${formatCoord(lon)}"
        wikiNearbyCache[key]?.let { return it }
        return try {
            val res = wikipediaApi.searchNearbyWithPhotos(
                coords = "$lat|$lon",
                radiusMeters = radius.coerceIn(1000, 10000),
                limit = 20
            )
            val pages = res.query?.pages?.values?.toList().orEmpty()
            wikiNearbyCache[key] = pages
            pages
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun findBestWikiMatch(name: String, pages: List<WikiPageItem>): WikiPageItem? {
        val norm = name.lowercase(Locale.ROOT)
        return pages.firstOrNull { page ->
            val pTitle = page.title?.lowercase(Locale.ROOT) ?: return@firstOrNull false
            pTitle == norm || (pTitle.length > 5 && norm.contains(pTitle)) || (norm.length > 5 && pTitle.contains(norm))
        }
    }

    private fun buildOverpassQuery(lat: Double, lon: Double, category: PlaceCategory, radius: Int): String {
        val filters = when (category) {
            PlaceCategory.TEMPLES -> """
                nwr["amenity"="place_of_worship"]["name"](around:$radius,$lat,$lon);
                nwr["historic"="temple"]["name"](around:$radius,$lat,$lon);
            """.trimIndent()
            PlaceCategory.TOURIST -> """
                nwr["tourism"~"^(attraction|museum|viewpoint|theme_park|zoo|gallery)$"]["name"](around:$radius,$lat,$lon);
                nwr["historic"~"^(monument|memorial|castle|fort|palace|ruins)$"]["name"](around:$radius,$lat,$lon);
                nwr["natural"~"^(waterfall|peak|beach)$"]["name"](around:$radius,$lat,$lon);
                nwr["leisure"="park"]["name"](around:$radius,$lat,$lon);
            """.trimIndent()
            PlaceCategory.SHOPPING -> """
                nwr["shop"~"^(mall|department_store|clothes|jewelry|electronics|gift|handicraft|supermarket)$"]["name"](around:$radius,$lat,$lon);
                nwr["amenity"="marketplace"]["name"](around:$radius,$lat,$lon);
            """.trimIndent()
            PlaceCategory.FOOD -> """
                nwr["amenity"~"^(restaurant|cafe|bakery|fast_food|food_court|ice_cream)$"]["name"](around:$radius,$lat,$lon);
            """.trimIndent()
            PlaceCategory.STAY -> """
                nwr["tourism"~"^(hotel|resort|guest_house|hostel|motel|apartment)$"]["name"](around:$radius,$lat,$lon);
            """.trimIndent()
            PlaceCategory.TRANSPORT -> """
                nwr["railway"~"^(station|halt|subway_entrance)$"]["name"](around:$radius,$lat,$lon);
                nwr["amenity"~"^(bus_station|taxi|ferry_terminal)$"]["name"](around:$radius,$lat,$lon);
                nwr["aeroway"="aerodrome"]["name"](around:${radius.coerceAtLeast(25000)},$lat,$lon);
            """.trimIndent()
            PlaceCategory.ENTERTAINMENT -> """
                nwr["amenity"~"^(cinema|theatre|arts_centre|community_centre)$"]["name"](around:$radius,$lat,$lon);
                nwr["leisure"~"^(amusement_arcade|water_park|sports_centre|stadium|park)$"]["name"](around:$radius,$lat,$lon);
            """.trimIndent()
            PlaceCategory.ESSENTIALS -> """
                nwr["amenity"~"^(hospital|clinic|pharmacy|police|atm|bank|townhall|courthouse|post_office)$"]["name"](around:$radius,$lat,$lon);
            """.trimIndent()
        }
        return "[out:json][timeout:20];($filters);out center 60;"
    }

    private fun classifyTags(tags: Map<String, String>): PlaceCategory? = when {
        tags["amenity"] == "place_of_worship" || tags["historic"] == "temple" -> PlaceCategory.TEMPLES
        tags["tourism"] in setOf("hotel", "resort", "guest_house", "hostel", "motel") -> PlaceCategory.STAY
        tags["tourism"] in setOf("attraction", "museum", "viewpoint", "monument", "theme_park", "zoo", "gallery") ||
            tags["historic"] != null -> PlaceCategory.TOURIST
        tags["amenity"] in setOf("restaurant", "cafe", "bakery", "fast_food", "food_court") -> PlaceCategory.FOOD
        tags["shop"] != null || tags["amenity"] == "marketplace" -> PlaceCategory.SHOPPING
        tags["railway"] != null || tags["aeroway"] != null || tags["amenity"] in setOf("bus_station", "taxi") -> PlaceCategory.TRANSPORT
        tags["amenity"] in setOf("cinema", "theatre") || tags["leisure"] in setOf("amusement_arcade", "water_park") -> PlaceCategory.ENTERTAINMENT
        tags["amenity"] in setOf("hospital", "pharmacy", "police", "atm", "bank", "townhall") -> PlaceCategory.ESSENTIALS
        else -> null
    }

    private fun resolveSubType(category: PlaceCategory, tags: Map<String, String>): String {
        val raw = when (category) {
            PlaceCategory.TEMPLES -> tags["denomination"] ?: tags["religion"] ?: "Temple & Worship"
            PlaceCategory.TOURIST -> tags["tourism"] ?: tags["historic"] ?: tags["natural"] ?: tags["leisure"] ?: "Attraction"
            PlaceCategory.SHOPPING -> tags["shop"] ?: tags["amenity"] ?: "Market"
            PlaceCategory.FOOD -> tags["amenity"] ?: "Dining"
            PlaceCategory.STAY -> tags["tourism"] ?: "Hotel"
            PlaceCategory.TRANSPORT -> tags["aeroway"] ?: tags["railway"] ?: tags["amenity"] ?: "Transit"
            PlaceCategory.ENTERTAINMENT -> tags["amenity"] ?: tags["leisure"] ?: "Entertainment"
            PlaceCategory.ESSENTIALS -> tags["amenity"] ?: "Public Facility"
        }
        return raw.replace("_", " ").replaceFirstChar { it.uppercase() }
    }

    private fun buildShortAddress(tags: Map<String, String>, lat: Double, lon: Double): String {
        val parts = listOfNotNull(tags["addr:street"], tags["addr:suburb"] ?: tags["addr:city"]).filter { it.isNotBlank() }
        return if (parts.isNotEmpty()) parts.joinToString(", ")
        else String.format(Locale.US, "%.4f° N, %.4f° E", lat, lon)
    }

    private fun buildExtraNotes(category: PlaceCategory, tags: Map<String, String>): String? {
        val notes = mutableListOf<String>()
        tags["diet:vegetarian"]?.let { if (it == "only") notes += "Pure Vegetarian" else if (it == "yes") notes += "Veg options" }
        tags["wheelchair"]?.let { if (it == "yes") notes += "Wheelchair accessible" }
        tags["air_conditioning"]?.let { if (it == "yes") notes += "AC available" }
        tags["internet_access"]?.let { if (it == "wlan" || it == "yes") notes += "Wi-Fi available" }
        tags["stars"]?.let { notes += "$it-star property" }
        if (category == PlaceCategory.TEMPLES && tags["dress_code"] != null) {
            notes += "Dress code: ${tags["dress_code"]}"
        }
        return notes.takeIf { it.isNotEmpty() }?.joinToString(" · ")
    }

    private fun normalizeSafeUrl(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.removePrefix("http://")
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> null
        }
    }

    private fun formatCoord(v: Double): String = String.format(Locale.US, "%.3f", v)

    private fun currentTimestampLabel(): String =
        SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())

    companion object {
        fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6371.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return r * c
        }

        fun estimateTravelMinutes(distanceKm: Double): Int {
            return if (distanceKm < 1.2) {
                ((distanceKm / 4.8) * 60).roundToInt().coerceAtLeast(2)
            } else {
                ((distanceKm / 26.0) * 60).roundToInt().coerceAtLeast(4)
            }
        }
    }
}
