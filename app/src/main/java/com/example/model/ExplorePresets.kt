package com.example.model

/**
 * Curated real-world destination presets with accurate coordinates.
 * Selecting any preset triggers LIVE Nominatim, Overpass, and Wikipedia fetches.
 */
object ExplorePresets {
    val popularDestinations: List<Destination> = listOf(
        Destination(
            id = "preset_tirupati",
            name = "Tirupati",
            displayName = "Tirupati, Andhra Pradesh, India",
            region = "Andhra Pradesh",
            country = "India",
            latitude = 13.6288,
            longitude = 79.4192,
            summary = "Renowned temple city at the foothills of Tirumala, drawing pilgrims and heritage travelers year-round."
        ),
        Destination(
            id = "preset_varanasi",
            name = "Varanasi",
            displayName = "Varanasi, Uttar Pradesh, India",
            region = "Uttar Pradesh",
            country = "India",
            latitude = 25.3176,
            longitude = 82.9739,
            summary = "Ancient spiritual city along the Ganges known for sacred ghats, temples, silk weaving, and street food."
        ),
        Destination(
            id = "preset_jaipur",
            name = "Jaipur",
            displayName = "Jaipur, Rajasthan, India",
            region = "Rajasthan",
            country = "India",
            latitude = 26.9124,
            longitude = 75.7873,
            summary = "The Pink City featuring historic forts, royal palaces, vibrant bazaars, and Rajasthani cuisine."
        ),
        Destination(
            id = "preset_madurai",
            name = "Madurai",
            displayName = "Madurai, Tamil Nadu, India",
            region = "Tamil Nadu",
            country = "India",
            latitude = 9.9252,
            longitude = 78.1198,
            summary = "Cultural heart of Tamil Nadu centered around grand Dravidian temples and legendary night markets."
        ),
        Destination(
            id = "preset_goa",
            name = "Panaji, Goa",
            displayName = "Panaji, Goa, India",
            region = "Goa",
            country = "India",
            latitude = 15.4909,
            longitude = 73.8278,
            summary = "Coastal capital blending heritage Latin Quarter lanes, beaches, seafood, and riverside promenades."
        ),
        Destination(
            id = "preset_kyoto",
            name = "Kyoto",
            displayName = "Kyoto, Kansai, Japan",
            region = "Kyoto Prefecture",
            country = "Japan",
            latitude = 35.0116,
            longitude = 135.7681,
            summary = "Historic Japanese capital celebrated for shrines, bamboo groves, tea houses, and artisan districts."
        ),
        Destination(
            id = "preset_paris",
            name = "Paris",
            displayName = "Paris, Île-de-France, France",
            region = "Île-de-France",
            country = "France",
            latitude = 48.8566,
            longitude = 2.3522,
            summary = "Global art and culinary capital with iconic monuments, museums, cafes, and riverside boulevards."
        ),
        Destination(
            id = "preset_rome",
            name = "Rome",
            displayName = "Rome, Lazio, Italy",
            region = "Lazio",
            country = "Italy",
            latitude = 41.9028,
            longitude = 12.4964,
            summary = "The Eternal City uniting ancient ruins, piazzas, basilicas, markets, and classic Roman dining."
        )
    )

    val quickAiPrompts: List<String> = listOf(
        "What are the top places to visit here?",
        "Which temples are famous?",
        "What food is special in this area?",
        "What are the best shopping places?",
        "Plan a one-day trip",
        "Find places within 5 km",
        "Suggest budget-friendly spots"
    )
}
