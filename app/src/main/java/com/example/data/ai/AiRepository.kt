package com.example.data.ai

import com.example.model.AiChatMessage
import com.example.model.Destination
import com.example.model.PlaceCategory
import com.example.model.PlaceItem
import com.example.model.TripPlanRequest
import com.example.model.TripPlanResult

/**
 * Abstraction for ExploreX AI Travel Assistant & Smart Trip Planner.
 * Currently backed by [PlaceholderAiRepository] because Firebase setup was declined.
 * Connect to Firebase AI Logic (Gemini) once Firebase is enabled.
 */
interface AiRepository {
    val isLiveAiEnabled: Boolean

    suspend fun askTravelAssistant(
        question: String,
        destination: Destination,
        placesByCategory: Map<PlaceCategory, List<PlaceItem>>,
        history: List<AiChatMessage>
    ): String

    suspend fun generateSmartItinerary(
        request: TripPlanRequest,
        placesByCategory: Map<PlaceCategory, List<PlaceItem>>
    ): TripPlanResult
}
