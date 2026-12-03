package com.example.model

enum class ProposalType {
    INDOOR_SHOWCASE,
    OUTDOOR_SHOWCASE,
    HOME_OFFICE,
}

enum class ItemCategory {
    PRODUCTS,
    FURNITURE,
}

enum class ZoneIconType {
    SHELVES,
    STOREFRONT,
    WALK,
    WINDOW,
    LAMP,
    PARK,
    DESK,
}

enum class MeasurementUnit(val displayName: String) {
    METRIC("سم / م (النظام المتري)"),
    IMPERIAL("بوصة / قدم"),
}

data class SpatialZone(
    val id: String,
    val title: String,
    val metric: String,
    val description: String,
    val iconType: ZoneIconType,
)

data class ShowcaseProposal(
    val id: String,
    val type: ProposalType,
    val title: String,
    val screenTitle: String,
    val subtitle: String,
    val matchPercentage: Int,
    val matchLabel: String,
    val previewHeading: String,
    val afterImageUrl: String,
    val beforeImageUrl: String,
    val afterBadgeLabel: String,
    val beforeBadgeLabel: String,
    val toggleAfterLabel: String,
    val toggleBeforeLabel: String,
    val zonesHeading: String,
    val zones: List<SpatialZone>,
    val shortDescription: String,
    val isBookmarked: Boolean = false,
)

data class UploadedItem(
    val id: String,
    val name: String,
    val dimensions: String,
    val category: ItemCategory,
    val imageUrl: String? = null,
    val localUriString: String? = null,
    val isRecent: Boolean = false,
)

data class ImplementationStep(
    val id: String,
    val text: String,
    val isCompleted: Boolean = false,
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val summary: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

data class AdvisorMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
)

data class GeminiSpaceAnalysisResult(
    val matchPercentage: Int,
    val heroTitle: String,
    val summary: String,
    val areaEstimate: String,
    val efficiencyPercentage: Int,
    val zones: List<SpatialZone>,
    val implementationSteps: List<ImplementationStep>,
)
