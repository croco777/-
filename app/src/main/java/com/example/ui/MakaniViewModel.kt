package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MakaniAiRepository
import com.example.data.MakaniDefaults
import com.example.data.MakaniPreferencesRepository
import com.example.model.AdvisorMessage
import com.example.model.AiUiState
import com.example.model.ImplementationStep
import com.example.model.ItemCategory
import com.example.model.MeasurementUnit
import com.example.model.ProposalType
import com.example.model.ShowcaseProposal
import com.example.model.UploadedItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "MakaniViewModel"

data class MakaniUiState(
    val proposals: List<ShowcaseProposal> = MakaniDefaults.initialProposals,
    val previewAfterByProposalId: Map<String, Boolean> = mapOf(
        "indoor_showcase" to true,
        "outdoor_showcase" to true,
        "home_office" to true,
    ),
    val isAlternativeIndoorLayout: Boolean = false,
    val uploadedItems: List<UploadedItem> = MakaniDefaults.initialUploadedItems,
    val selectedUploadTab: ItemCategory = ItemCategory.PRODUCTS,
    val implementationSteps: List<ImplementationStep> = MakaniDefaults.initialImplementationSteps,
    val projectsSavedOnlyFilter: Boolean = false,
    val selectedHomeSpaceTarget: ProposalType = ProposalType.INDOOR_SHOWCASE,
    val customSpacePhotoByProposalId: Map<String, String> = emptyMap(),
    val isDarkTheme: Boolean = false,
    val measurementUnit: MeasurementUnit = MeasurementUnit.METRIC,
    val statusMessage: String? = null,
    val reportHeroTitle: String = "فاترينة عرض تجارية مدمجة",
    val reportHeroDescription: String = "الأنسب لطبيعة الإضاءة الطبيعية ومساحة الواجهة، حيث يحقق أعلى استغلال فعلي للمتر المربع مع سهولة حركة الزوار.",
    val reportAreaEstimate: String = "14.7 م²",
    val reportEfficiencyPercentage: Int = 88,
    val reportMatchPercentage: Int = 96,
    val aiAnalysisState: AiUiState = AiUiState.Idle,
    val lastAnalyzedProposalId: String = "indoor_showcase",
    val lastAnalysisAlternative: Boolean = false,
    val advisorState: AiUiState = AiUiState.Idle,
    val advisorMessages: List<AdvisorMessage> = emptyList(),
    val isAdvisorSheetVisible: Boolean = false,
) {
    val indoorProposal: ShowcaseProposal
        get() = proposals.first { it.id == "indoor_showcase" }

    val outdoorProposal: ShowcaseProposal
        get() = proposals.first { it.id == "outdoor_showcase" }

    val homeOfficeProposal: ShowcaseProposal
        get() = proposals.first { it.id == "home_office" }

    val savedProposalsCount: Int
        get() = proposals.count { it.isBookmarked }
}

class MakaniViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo = MakaniPreferencesRepository(application.applicationContext)
    private val aiRepo = MakaniAiRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(MakaniUiState())
    val uiState: StateFlow<MakaniUiState> = _uiState.asStateFlow()

    private var analysisJob: Job? = null
    private var advisorJob: Job? = null

    init {
        viewModelScope.launch {
            prefsRepo.isDarkTheme.collect { dark ->
                _uiState.update { state ->
                    val updatedArea = if (state.reportAreaEstimate == "14.7 م²" && dark != state.isDarkTheme) {
                        state.reportAreaEstimate
                    } else {
                        state.reportAreaEstimate
                    }
                    state.copy(isDarkTheme = dark, reportAreaEstimate = updatedArea)
                }
            }
        }
        viewModelScope.launch {
            prefsRepo.measurementUnit.collect { unit ->
                _uiState.update { state ->
                    val syncedArea = when {
                        unit == MeasurementUnit.IMPERIAL && state.reportAreaEstimate == "14.7 م²" -> "158 ft²"
                        unit == MeasurementUnit.METRIC && state.reportAreaEstimate == "158 ft²" -> "14.7 م²"
                        else -> state.reportAreaEstimate
                    }
                    state.copy(measurementUnit = unit, reportAreaEstimate = syncedArea)
                }
            }
        }
    }

    fun getProposal(proposalId: String): ShowcaseProposal {
        return _uiState.value.proposals.find { it.id == proposalId }
            ?: _uiState.value.indoorProposal
    }

    fun setPreviewAfter(proposalId: String, isAfter: Boolean) {
        _uiState.update { state ->
            state.copy(
                previewAfterByProposalId = state.previewAfterByProposalId + (proposalId to isAfter),
            )
        }
    }

    fun selectHomeSpaceTarget(type: ProposalType) {
        _uiState.update { it.copy(selectedHomeSpaceTarget = type) }
    }

    fun updateSpacePhoto(proposalId: String, uri: Uri, switchToBeforePreview: Boolean = true) {
        val uriString = uri.toString()
        _uiState.update { state ->
            val targetIds = if (proposalId == "indoor_showcase" || proposalId == "home_office") {
                setOf("indoor_showcase", "home_office")
            } else {
                setOf(proposalId)
            }
            val updatedProposals = state.proposals.map { proposal ->
                if (proposal.id in targetIds) {
                    proposal.copy(beforeImageUrl = uriString)
                } else {
                    proposal
                }
            }
            val updatedCustomMap = targetIds.fold(state.customSpacePhotoByProposalId) { acc, id ->
                acc + (id to uriString)
            }
            val updatedPreview = if (switchToBeforePreview) {
                state.previewAfterByProposalId + (proposalId to false)
            } else {
                state.previewAfterByProposalId
            }
            state.copy(
                proposals = updatedProposals,
                customSpacePhotoByProposalId = updatedCustomMap,
                previewAfterByProposalId = updatedPreview,
                statusMessage = "تم تحديث صورة المكان بنجاح",
            )
        }
    }

    fun resetSpacePhoto(proposalId: String) {
        val defaultMap = MakaniDefaults.initialProposals.associateBy { it.id }
        _uiState.update { state ->
            val targetIds = if (proposalId == "indoor_showcase" || proposalId == "home_office") {
                setOf("indoor_showcase", "home_office")
            } else {
                setOf(proposalId)
            }
            val updatedProposals = state.proposals.map { proposal ->
                if (proposal.id in targetIds) {
                    val defaultUrl = defaultMap[proposal.id]?.beforeImageUrl ?: proposal.beforeImageUrl
                    proposal.copy(beforeImageUrl = defaultUrl)
                } else {
                    proposal
                }
            }
            state.copy(
                proposals = updatedProposals,
                customSpacePhotoByProposalId = state.customSpacePhotoByProposalId - targetIds,
                statusMessage = "تمت استعادة صورة المكان الافتراضية",
            )
        }
    }

    fun toggleBookmark(proposalId: String) {
        _uiState.update { state ->
            var nowBookmarked = false
            val updated = state.proposals.map { proposal ->
                if (proposal.id == proposalId) {
                    nowBookmarked = !proposal.isBookmarked
                    proposal.copy(isBookmarked = nowBookmarked)
                } else {
                    proposal
                }
            }
            state.copy(
                proposals = updated,
                statusMessage = if (nowBookmarked) "تم حفظ التصميم في مشاريعك" else "تمت إزالة التصميم من المحفوظات",
            )
        }
    }

    fun analyzeSpaceWithGemini(
        proposalId: String,
        alternativeLayout: Boolean = false,
    ) {
        analysisJob?.cancel()
        val currentState = _uiState.value
        val targetProposal = currentState.proposals.find { it.id == proposalId } ?: currentState.indoorProposal

        analysisJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    aiAnalysisState = AiUiState.Loading,
                    lastAnalyzedProposalId = proposalId,
                    lastAnalysisAlternative = alternativeLayout,
                )
            }
            try {
                val result = aiRepo.analyzeSpace(
                    proposal = targetProposal,
                    uploadedItems = _uiState.value.uploadedItems,
                    measurementUnit = _uiState.value.measurementUnit,
                    alternativeLayout = alternativeLayout,
                    onPartialProgress = { chunkCount ->
                        if (chunkCount > 0) {
                            _uiState.update { state ->
                                if (state.aiAnalysisState is AiUiState.Loading) {
                                    state.copy(
                                        aiAnalysisState = AiUiState.Streaming("جارٍ صياغة التوصيات والأبعاد الهندسية..."),
                                    )
                                } else {
                                    state
                                }
                            }
                        }
                    },
                )

                _uiState.update { state ->
                    val updatedProposals = state.proposals.map { proposal ->
                        if (proposal.id == proposalId) {
                            proposal.copy(
                                matchPercentage = result.matchPercentage,
                                zones = result.zones,
                                shortDescription = result.summary,
                            )
                        } else {
                            proposal
                        }
                    }
                    state.copy(
                        proposals = updatedProposals,
                        isAlternativeIndoorLayout = if (proposalId == "indoor_showcase") alternativeLayout else state.isAlternativeIndoorLayout,
                        previewAfterByProposalId = state.previewAfterByProposalId + (proposalId to true),
                        reportHeroTitle = result.heroTitle,
                        reportHeroDescription = result.summary,
                        reportAreaEstimate = result.areaEstimate,
                        reportEfficiencyPercentage = result.efficiencyPercentage,
                        reportMatchPercentage = result.matchPercentage,
                        implementationSteps = result.implementationSteps.ifEmpty { state.implementationSteps },
                        aiAnalysisState = AiUiState.Success(result.summary),
                        statusMessage = "تم تحديث التقرير والمناطق بتحليل Gemini",
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini space analysis timed out after fallback attempt", e)
                _uiState.update {
                    it.copy(
                        aiAnalysisState = AiUiState.Error(
                            "انتهت مهلة تحليل المساحة عبر Gemini. يرجى المحاولة مرة أخرى.",
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini space analysis failed", e)
                _uiState.update {
                    it.copy(
                        aiAnalysisState = AiUiState.Error(
                            e.localizedMessage ?: "تعذر إتمام تحليل المساحة عبر Gemini.",
                        ),
                    )
                }
            }
        }
    }

    fun retryLastAnalysis() {
        val state = _uiState.value
        analyzeSpaceWithGemini(
            proposalId = state.lastAnalyzedProposalId,
            alternativeLayout = state.lastAnalysisAlternative,
        )
    }

    fun dismissAiAnalysisBanner() {
        _uiState.update { it.copy(aiAnalysisState = AiUiState.Idle) }
    }

    fun openAdvisorSheet() {
        _uiState.update { it.copy(isAdvisorSheetVisible = true) }
    }

    fun closeAdvisorSheet() {
        _uiState.update { it.copy(isAdvisorSheetVisible = false) }
    }

    fun askSpaceAdvisor(rawQuestion: String) {
        val question = rawQuestion.trim()
        if (question.isEmpty()) return

        advisorJob?.cancel()
        val snapshot = _uiState.value
        val activeProposal = when (snapshot.selectedHomeSpaceTarget) {
            ProposalType.OUTDOOR_SHOWCASE -> snapshot.outdoorProposal
            ProposalType.HOME_OFFICE -> snapshot.homeOfficeProposal
            ProposalType.INDOOR_SHOWCASE -> snapshot.indoorProposal
        }
        val previousHistory = snapshot.advisorMessages
        val userMsg = AdvisorMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = question,
        )

        advisorJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    advisorMessages = previousHistory + userMsg,
                    advisorState = AiUiState.Loading,
                )
            }
            try {
                val fullReply = aiRepo.streamAdvisorReply(
                    userQuestion = question,
                    history = previousHistory,
                    activeProposal = activeProposal,
                    uploadedItems = _uiState.value.uploadedItems,
                    onStreamingText = { partialText ->
                        _uiState.update { state ->
                            state.copy(advisorState = AiUiState.Streaming(partialText))
                        }
                    },
                )
                val modelMsg = AdvisorMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = fullReply,
                )
                _uiState.update { state ->
                    state.copy(
                        advisorMessages = state.advisorMessages + modelMsg,
                        advisorState = AiUiState.Success(fullReply),
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini advisor streaming timed out after fallback attempt", e)
                _uiState.update {
                    it.copy(
                        advisorState = AiUiState.Error(
                            "انتهت مهلة الرد من مستشار مكاني. يرجى المحاولة مرة أخرى.",
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini advisor failed", e)
                _uiState.update {
                    it.copy(
                        advisorState = AiUiState.Error(
                            e.localizedMessage ?: "تعذر الاتصال بمستشار مكاني الذكي.",
                        ),
                    )
                }
            }
        }
    }

    fun regenerateAlternativeShowcase() {
        val nextAlt = !_uiState.value.isAlternativeIndoorLayout
        analyzeSpaceWithGemini(
            proposalId = "indoor_showcase",
            alternativeLayout = nextAlt,
        )
    }

    fun selectUploadTab(category: ItemCategory) {
        _uiState.update { it.copy(selectedUploadTab = category) }
    }

    fun addPickedImages(uris: List<Uri>, customNamePrefix: String? = null) {
        if (uris.isEmpty()) return
        _uiState.update { state ->
            val category = state.selectedUploadTab
            val newItems = uris.mapIndexed { index, uri ->
                val defaultTitle = when {
                    customNamePrefix != null -> customNamePrefix
                    category == ItemCategory.PRODUCTS -> "منتج مضاف ${state.uploadedItems.size + index + 1}"
                    else -> "قطعة أثاث ${state.uploadedItems.size + index + 1}"
                }
                UploadedItem(
                    id = UUID.randomUUID().toString(),
                    name = defaultTitle,
                    dimensions = if (category == ItemCategory.PRODUCTS) "45 × 35 سم" else "120 × 55 سم",
                    category = category,
                    localUriString = uri.toString(),
                    isRecent = true,
                )
            }
            state.copy(
                uploadedItems = newItems + state.uploadedItems,
                statusMessage = "تمت إضافة ${newItems.size} عنصر لقائمة الدمج",
            )
        }
    }

    fun removeUploadedItem(itemId: String) {
        _uiState.update { state ->
            state.copy(
                uploadedItems = state.uploadedItems.filterNot { it.id == itemId },
            )
        }
    }

    fun applyUploadedItemsToShowcase() {
        _uiState.update { state ->
            state.copy(
                previewAfterByProposalId = state.previewAfterByProposalId + ("indoor_showcase" to true),
            )
        }
        analyzeSpaceWithGemini(
            proposalId = "indoor_showcase",
            alternativeLayout = false,
        )
    }

    fun toggleStepCompleted(stepId: String) {
        _uiState.update { state ->
            state.copy(
                implementationSteps = state.implementationSteps.map { step ->
                    if (step.id == stepId) step.copy(isCompleted = !step.isCompleted) else step
                },
            )
        }
    }

    fun setProjectsSavedOnlyFilter(savedOnly: Boolean) {
        _uiState.update { it.copy(projectsSavedOnlyFilter = savedOnly) }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDarkTheme(enabled)
        }
    }

    fun setMeasurementUnit(unit: MeasurementUnit) {
        viewModelScope.launch {
            prefsRepo.setMeasurementUnit(unit)
        }
    }

    fun showStatusMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun buildShareReportText(): String {
        val state = _uiState.value
        val ranked = state.proposals.joinToString("\n") { "- ${it.title}: ${it.matchPercentage}%" }
        return """
            تقرير أفضل مقترح للمكان — مكاني
            التوصية الأعلى تقييماً: ${state.reportHeroTitle} (${state.reportMatchPercentage}%)
            المساحة: ${state.reportAreaEstimate} | كفاءة الاستغلال: ${state.reportEfficiencyPercentage}% | وحدات العرض: ${state.uploadedItems.size} قطع

            مقارنة المقترحات المتاحة:
            $ranked
        """.trimIndent()
    }
}
