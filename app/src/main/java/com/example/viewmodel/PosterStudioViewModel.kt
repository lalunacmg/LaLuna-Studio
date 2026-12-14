package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.LaLunaPosterEngine
import com.example.data.PosterStorageRepository
import com.example.model.BrandAssetType
import com.example.model.GenerationUiState
import com.example.model.ImageQualityModel
import com.example.model.PosterArchetype
import com.example.model.PosterAspectRatio
import com.example.model.PromptStarter
import com.example.model.SavedPoster
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "PosterStudioVM"

enum class AppTab {
    STUDIO,
    GALLERY,
    BRAND_KIT
}

data class StudioUiState(
    val selectedTab: AppTab = AppTab.STUDIO,
    val promptText: String = "",
    val selectedPhotoUri: Uri? = null,
    val selectedArchetype: PosterArchetype = PosterArchetype.SIGNATURE_BEVERAGE,
    val selectedAspectRatio: PosterAspectRatio = PosterAspectRatio.FEED_3_4,
    val includeCupMarking: Boolean = true,
    val includeTaglish: Boolean = true,
    val extendedFooter: Boolean = false,
    val qualityModel: ImageQualityModel = ImageQualityModel.FAST,
    val hasVerifiedGeminiClaim: Boolean = false,
    val slashPromptHintVisible: Boolean = false,
    val variationCounter: Int = 0,
    val generationState: GenerationUiState = GenerationUiState.Idle,
    val savedPosters: List<SavedPoster> = emptyList(),
    val activeDetailPoster: SavedPoster? = null,
    val customBrandAssetPaths: Map<BrandAssetType, String?> = emptyMap(),
    val brandAssetRevision: Int = 0
)

class PosterStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val storageRepository = PosterStorageRepository(application.applicationContext)
    private val posterEngine = LaLunaPosterEngine()

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    init {
        refreshGallery()
        refreshBrandAssets()
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onPromptChanged(text: String) {
        _uiState.update {
            it.copy(
                promptText = text,
                slashPromptHintVisible = false
            )
        }
    }

    fun applyPromptStarter(starter: PromptStarter) {
        _uiState.update {
            it.copy(
                promptText = starter.command,
                selectedArchetype = starter.archetype,
                includeCupMarking = starter.includeCupMarking,
                slashPromptHintVisible = false
            )
        }
    }

    fun insertSlashPosterCommand() {
        _uiState.update { current ->
            val trimmed = current.promptText.trimStart()
            val updated = if (trimmed.startsWith("/poster")) current.promptText else "/poster $trimmed"
            current.copy(promptText = updated, slashPromptHintVisible = false)
        }
    }

    fun onPhotoSelected(uri: Uri?) {
        _uiState.update {
            it.copy(
                selectedPhotoUri = uri,
                slashPromptHintVisible = false
            )
        }
    }

    fun onArchetypeSelected(archetype: PosterArchetype) {
        _uiState.update {
            it.copy(
                selectedArchetype = archetype,
                includeCupMarking = archetype.defaultCupMarking
            )
        }
    }

    fun onAspectRatioSelected(aspectRatio: PosterAspectRatio) {
        _uiState.update { it.copy(selectedAspectRatio = aspectRatio) }
    }

    fun onToggleCupMarking() {
        _uiState.update { it.copy(includeCupMarking = !it.includeCupMarking) }
    }

    fun onToggleTaglish() {
        _uiState.update { it.copy(includeTaglish = !it.includeTaglish) }
    }

    fun onToggleExtendedFooter() {
        _uiState.update { it.copy(extendedFooter = !it.extendedFooter) }
    }

    fun onQualityModelSelected(model: ImageQualityModel) {
        _uiState.update { it.copy(qualityModel = model) }
    }

    fun refreshAuthEntitlement(user: com.google.firebase.auth.FirebaseUser) {
        viewModelScope.launch {
            val verified = com.example.auth.checkVerifiedSubscriptionClaim(user)
            _uiState.update { current ->
                current.copy(
                    hasVerifiedGeminiClaim = verified,
                    qualityModel = if (verified) ImageQualityModel.NANO_BANANA_3 else current.qualityModel
                )
            }
        }
    }

    fun openPosterDetail(poster: SavedPoster) {
        _uiState.update { it.copy(activeDetailPoster = poster) }
    }

    fun closePosterDetail() {
        _uiState.update { it.copy(activeDetailPoster = null) }
    }

    fun dismissGenerationError() {
        _uiState.update { it.copy(generationState = GenerationUiState.Idle) }
    }

    fun generatePoster(forceNextLayoutVariation: Boolean = false) {
        val current = _uiState.value
        val cleanedPrompt = current.promptText.trim().removePrefix("/poster").trim()
        val hasPhoto = current.selectedPhotoUri != null

        // Spec: /poster alone with no image or text asks the user for a photo or description
        if (!hasPhoto && cleanedPrompt.isBlank()) {
            _uiState.update { it.copy(slashPromptHintVisible = true) }
            return
        }

        val nextVariation = if (forceNextLayoutVariation) current.variationCounter + 1 else current.variationCounter
        _uiState.update {
            it.copy(
                slashPromptHintVisible = false,
                variationCounter = nextVariation,
                generationState = GenerationUiState.AnalyzingCopy
            )
        }

        viewModelScope.launch {
            var completedCopyPlan: com.example.model.PosterCopyPlan? = null
            try {
                // Token-efficient resolution cuts input token load while preserving full dish detail
                val analysisPhotoBitmap = current.selectedPhotoUri?.let { uri ->
                    storageRepository.decodeScaledBitmapFromUri(uri, maxDimension = 768)
                }

                // Stage 1: Analyze real dish photo & craft LaLuna typography + caption
                val copyPlan = posterEngine.planPosterCopy(
                    userPrompt = current.promptText,
                    archetype = current.selectedArchetype,
                    userPhotoBitmap = analysisPhotoBitmap,
                    includeCupMarking = current.includeCupMarking,
                    includeTaglish = current.includeTaglish,
                    extendedFooter = current.extendedFooter,
                    variationIndex = nextVariation
                )
                completedCopyPlan = copyPlan

                _uiState.update {
                    it.copy(generationState = GenerationUiState.RenderingPoster(copyPlan))
                }

                // Load locked official brand reference assets at compact 512px to stay well within TPM limits
                val logoBitmap = storageRepository.loadBrandAssetBitmap(
                    BrandAssetType.OFFICIAL_LOGO,
                    maxDimension = 512
                )
                val themeBitmap = storageRepository.loadBrandAssetBitmap(
                    BrandAssetType.MASTER_THEME,
                    maxDimension = 512
                )
                val needsCupMarking = current.includeCupMarking || copyPlan.hasColdDrink
                val cupBitmap = if (needsCupMarking) {
                    storageRepository.loadBrandAssetBitmap(
                        BrandAssetType.CUP_MARKING,
                        maxDimension = 512
                    )
                } else {
                    null
                }
                val synthesisPhotoBitmap = current.selectedPhotoUri?.let { uri ->
                    storageRepository.decodeScaledBitmapFromUri(uri, maxDimension = 1024)
                }

                // Stage 2: Synthesize branded ready-to-post poster (with automatic model failover)
                val generatedBitmap = posterEngine.synthesizePosterImage(
                    plan = copyPlan,
                    archetype = current.selectedArchetype,
                    aspectRatio = current.selectedAspectRatio,
                    qualityModel = current.qualityModel,
                    extendedFooter = current.extendedFooter,
                    logoBitmap = logoBitmap,
                    themeBitmap = themeBitmap,
                    cupMarkingBitmap = cupBitmap,
                    userPhotoBitmap = synthesisPhotoBitmap
                )

                val savedPoster = storageRepository.saveGeneratedPoster(
                    bitmap = generatedBitmap,
                    posterId = UUID.randomUUID().toString(),
                    prompt = current.promptText.ifBlank { "${copyPlan.scriptHeadline} ${copyPlan.serifCategory}" },
                    archetype = current.selectedArchetype,
                    aspectRatio = current.selectedAspectRatio,
                    scriptHeadline = copyPlan.scriptHeadline,
                    serifCategory = copyPlan.serifCategory,
                    handwrittenNote = copyPlan.handwrittenNote,
                    featureHighlights = copyPlan.featureHighlights,
                    socialCaption = copyPlan.socialCaption,
                    hasCupMarking = needsCupMarking,
                    usedCustomPhoto = synthesisPhotoBitmap != null
                )

                val allPosters = storageRepository.loadSavedPosters()
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Success(savedPoster, copyPlan),
                        savedPosters = allPosters,
                        activeDetailPoster = savedPoster,
                        variationCounter = nextVariation + 1
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Poster generation timed out", e)
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Error(
                            message = "Poster synthesis timed out after 60 seconds. Please check your connection and try again.",
                            partialPlan = completedCopyPlan
                        )
                    )
                }
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "AI quota exceeded", e)
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Error(
                            message = "Gemini image generation quota was exceeded.",
                            detail = e.localizedMessage,
                            isQuotaOrBillingError = true,
                            partialPlan = completedCopyPlan
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Poster generation failed", e)
                val rawMessage = e.localizedMessage.orEmpty()
                val looksLikeQuota = rawMessage.contains("quota", ignoreCase = true) ||
                    rawMessage.contains("429") ||
                    rawMessage.contains("resource_exhausted", ignoreCase = true) ||
                    rawMessage.contains("billing", ignoreCase = true)
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Error(
                            message = if (looksLikeQuota) {
                                "Gemini image generation quota was exceeded."
                            } else {
                                rawMessage.ifBlank { "Poster generation failed. Please try again." }
                            },
                            detail = rawMessage.takeIf { it.isNotBlank() && looksLikeQuota },
                            isQuotaOrBillingError = looksLikeQuota,
                            partialPlan = completedCopyPlan
                        )
                    )
                }
            }
        }
    }

    fun deletePoster(posterId: String) {
        viewModelScope.launch {
            val updated = storageRepository.deletePoster(posterId)
            _uiState.update { current ->
                current.copy(
                    savedPosters = updated,
                    activeDetailPoster = if (current.activeDetailPoster?.id == posterId) null else current.activeDetailPoster
                )
            }
        }
    }

    fun exportPosterToPhotos(poster: SavedPoster, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = storageRepository.exportPosterToGallery(poster)
            onResult(ok)
        }
    }

    fun buildShareIntent(poster: SavedPoster): Intent? =
        storageRepository.buildSharePosterIntent(poster)

    fun replaceBrandAsset(type: BrandAssetType, uri: Uri, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val saved = storageRepository.saveCustomBrandAsset(type, uri)
            refreshBrandAssets()
            onComplete(saved)
        }
    }

    fun resetBrandAsset(type: BrandAssetType, onComplete: () -> Unit) {
        viewModelScope.launch {
            storageRepository.resetBrandAsset(type)
            refreshBrandAssets()
            onComplete()
        }
    }

    private fun refreshGallery() {
        viewModelScope.launch {
            val posters = storageRepository.loadSavedPosters()
            _uiState.update { it.copy(savedPosters = posters) }
        }
    }

    private fun refreshBrandAssets() {
        val map = BrandAssetType.entries.associateWith { type ->
            storageRepository.getCustomBrandAssetFile(type)?.absolutePath
        }
        _uiState.update {
            it.copy(
                customBrandAssetPaths = map,
                brandAssetRevision = it.brandAssetRevision + 1
            )
        }
    }
}
