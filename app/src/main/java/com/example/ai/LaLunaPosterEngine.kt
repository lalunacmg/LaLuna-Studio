package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.ImageQualityModel
import com.example.model.PosterArchetype
import com.example.model.PosterAspectRatio
import com.example.model.PosterCopyPlan
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "LaLunaPosterEngine"
private const val PRIMARY_COPY_TIMEOUT_MS = 25_000L
private const val FALLBACK_COPY_TIMEOUT_MS = 35_000L
private const val IMAGE_GEN_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class LaLunaPosterEngine {

    private val copyPlanSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "scriptHeadline" to Schema.string(
                    description = "Flowing brush-script primary flavor or hook (1-3 words, e.g. 'Wintermelon', 'Sizzling', 'Caramel Cloud')."
                ),
                "serifCategory" to Schema.string(
                    description = "Bold classic uppercase serif category directly under the script (1-3 words, e.g. 'MILK TEA', 'PORK SISIG', 'ICED LATTE')."
                ),
                "microTaglineLeft" to Schema.string(
                    description = "Short tracked uppercase left half of tagline before the orange + divider (2-3 words, e.g. 'SIMPLE INGREDIENTS')."
                ),
                "microTaglineRight" to Schema.string(
                    description = "Short tracked uppercase right half of tagline after the orange + divider (2-3 words, e.g. 'EXTRAORDINARY TASTE')."
                ),
                "handwrittenNote" to Schema.string(
                    description = "Casual warm handwritten script callout with heart doodle (e.g. 'Rich, Creamy, Always a Good Idea ♡' or Taglish hook)."
                ),
                "featureHighlights" to Schema.array(
                    items = Schema.string(),
                    description = "Exactly 3 concise uppercase icon feature labels (2-3 words each, e.g. 'FRESH CALAMANSI', 'CRISPY PERFECT', 'MADE WITH LOVE')."
                ),
                "hasColdDrink" to Schema.boolean(
                    description = "True if the poster features any cold drink, iced coffee, milk tea, refresher, or clear cup."
                ),
                "layoutVariation" to Schema.string(
                    description = "Chosen layout arrangement tailored to this dish/drink."
                ),
                "visualIntegrityNotes" to Schema.string(
                    description = "Exact visual inventory of the uploaded dish/drink (ingredients, toppings, count, plating, cup contents) that must remain strictly unaltered, or detailed visual direction if text-only."
                ),
                "socialCaption" to Schema.string(
                    description = "Engaging ready-to-post Facebook and Instagram caption for LaLuna Grill + Cafe in Poblacion, Catarman, Camiguin, with local warmth, contact info (FB Messenger: laluna.cmg, 11:00 AM - 9:00 PM), and 5-7 relevant hashtags."
                )
            )
        )
    }

    private val copySystemInstruction by lazy {
        content {
            text(
                """
                You are the Senior Creative Director for LaLuna Grill + Cafe in Poblacion, Catarman, Camiguin, Philippines (Hours: 11:00 AM – 9:00 PM, FB Messenger: laluna.cmg).
                Your job is to analyze an uploaded food/drink photo (if provided) and/or a user's /poster promo request, then output a strict JSON copy & art direction plan for a ready-to-post promotional poster.

                Brand Rules:
                1. STRICT FOOD INTEGRITY: If a food/drink photo is provided, inventory the EXACT ingredients, toppings, garnishes, portion count, plating, sauces, and cup contents so the image generator preserves them 100% untouched. Never invent unshown side dishes or alter piece counts.
                2. TYPOGRAPHY HIERARCHY:
                   - scriptHeadline: Flowing expressive brush script (flavor or hook, never copy 'Wintermelon' unless the item is actually Wintermelon).
                   - serifCategory: Bold uppercase serif category directly below the script.
                   - microTaglineLeft + microTaglineRight: Clean wide-tracked uppercase sans-serif split around a flame-orange '+' divider.
                   - handwrittenNote: Warm casual script callout ending with '♡'.
                   - featureHighlights: Exactly 3 crisp uppercase labels (2-3 words each) for circular white line-art icons.
                3. NEVER copy Wintermelon Milk Tea text onto unrelated dishes.
                4. Always detect if any cold drink / clear cup is present (`hasColdDrink = true`) so the official vertical green 'la' + orange 'Luna' cup marking is applied.
                5. Write an appetizing, authentic Facebook/Instagram caption ready to copy-paste.
                """.trimIndent()
            )
        }
    }

    private fun createCopyModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = copySystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = copyPlanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryCopyModel: GenerativeModel by lazy {
        createCopyModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackCopyModel: GenerativeModel by lazy {
        createCopyModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    suspend fun planPosterCopy(
        userPrompt: String,
        archetype: PosterArchetype,
        userPhotoBitmap: Bitmap?,
        includeCupMarking: Boolean,
        includeTaglish: Boolean,
        extendedFooter: Boolean,
        variationIndex: Int
    ): PosterCopyPlan {
        val cleanPrompt = userPrompt.trim().removePrefix("/poster").trim()
        val chosenLayout = archetype.layoutVariations[variationIndex % archetype.layoutVariations.size]

        val requestContent = content {
            if (userPhotoBitmap != null) {
                image(userPhotoBitmap)
            }
            text(
                buildString {
                    appendLine("Create a LaLuna Grill + Cafe promotional poster creative plan.")
                    appendLine("Selected Archetype: ${archetype.name} — ${archetype.promptGuidance}")
                    appendLine("Preferred Layout Variation: $chosenLayout")
                    appendLine("User Request: ${cleanPrompt.ifBlank { "Feature the exact dish or drink shown in the uploaded photo as today's LaLuna special." }}")
                    appendLine("Cup Marking Requested: $includeCupMarking")
                    appendLine(
                        if (includeTaglish) {
                            "Tone: Warm Filipino/Taglish island hospitality (naturally weave local flavor phrases like 'Sarap', 'Kape muna', 'Tamang timpla', or 'Sulit' into the handwritten note and social caption)."
                        } else {
                            "Tone: Warm, crisp English island-cafe hospitality."
                        }
                    )
                    if (extendedFooter) {
                        appendLine("Include extended contact details in the social caption: Purok 1 Poblacion Catarman, Camiguin Philippines 9104 | Phone: 0975 406 0080 | FB: La Luna Grill & Cafe.")
                    }
                    if (userPhotoBitmap != null) {
                        appendLine("CRITICAL: Carefully inspect the attached photo and describe every real ingredient, topping, garnish, portion count, vessel/plate, and color in visualIntegrityNotes so nothing is changed, added, or removed during image synthesis.")
                    }
                }
            )
        }

        val jsonText = runCopyWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(requestContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty copy plan. Please try again.")
        }

        val json = JSONObject(jsonText)
        val featuresJson = json.optJSONArray("featureHighlights")
        val highlights = buildList {
            if (featuresJson != null) {
                for (i in 0 until featuresJson.length()) {
                    val value = featuresJson.optString(i).trim()
                    if (value.isNotEmpty()) add(value.uppercase())
                }
            }
        }.ifEmpty { listOf("FRESH INGREDIENTS", "CRAFTED DAILY", "MADE WITH LOVE") }.take(3)

        return PosterCopyPlan(
            scriptHeadline = json.optString("scriptHeadline", "Signature").trim(),
            serifCategory = json.optString("serifCategory", "SPECIAL").trim().uppercase(),
            microTaglineLeft = json.optString("microTaglineLeft", "SIMPLE INGREDIENTS").trim().uppercase(),
            microTaglineRight = json.optString("microTaglineRight", "EXTRAORDINARY TASTE").trim().uppercase(),
            handwrittenNote = json.optString("handwrittenNote", "Always a Good Idea ♡").trim(),
            featureHighlights = highlights,
            hasColdDrink = json.optBoolean("hasColdDrink", includeCupMarking) || includeCupMarking,
            layoutVariation = json.optString("layoutVariation", chosenLayout).trim(),
            visualIntegrityNotes = json.optString("visualIntegrityNotes", "").trim(),
            socialCaption = json.optString("socialCaption", "").trim()
        )
    }

    suspend fun synthesizePosterImage(
        plan: PosterCopyPlan,
        archetype: PosterArchetype,
        aspectRatio: PosterAspectRatio,
        qualityModel: ImageQualityModel,
        extendedFooter: Boolean,
        logoBitmap: Bitmap,
        themeBitmap: Bitmap,
        cupMarkingBitmap: Bitmap?,
        userPhotoBitmap: Bitmap?
    ): Bitmap {
        val shouldApplyCupMarking = plan.hasColdDrink && cupMarkingBitmap != null
        val posterPrompt = buildPosterSynthesisPrompt(
            plan = plan,
            archetype = archetype,
            extendedFooter = extendedFooter,
            hasUserPhoto = userPhotoBitmap != null,
            shouldApplyCupMarking = shouldApplyCupMarking
        )

        val multimodalRequest = content {
            text("REFERENCE 1 — OFFICIAL LOCKED LOGO (reproduce verbatim at top center seamlessly blended on dark background, zero box):")
            image(logoBitmap)
            text("REFERENCE 2 — MASTER POSTER THEME DNA (match typography style, golden halo, bokeh lighting, tropical foliage, rustic wood, circular icons, and dark footer bar ONLY; DO NOT copy the Wintermelon Milk Tea subject or Wintermelon text):")
            image(themeBitmap)
            if (shouldApplyCupMarking && cupMarkingBitmap != null) {
                text("REFERENCE 3 — OFFICIAL VERTICAL CUP MARKING (apply this exact vertical green 'la' over orange 'Luna' branding down the front face of every clear beverage cup):")
                image(cupMarkingBitmap)
            }
            if (userPhotoBitmap != null) {
                text("HERO SUBJECT PHOTO — REAL DISH/DRINK TO PRESERVE STRICTLY UNALTERED (keep exact ingredients, toppings, garnishes, portion count, sauces, plating/cup; only enhance studio lighting, appetizing gloss, subtle natural steam/condensation, and seamless rustic wood scene integration):")
                image(userPhotoBitmap)
            }
            text(posterPrompt)
        }

        // Fail over across supported Nano Banana image models on transient quota/429/503/timeout
        val candidateModels = when (qualityModel) {
            ImageQualityModel.NANO_BANANA_3 -> listOf(
                ImageQualityModel.NANO_BANANA_3.modelName,
                ImageQualityModel.FAST.modelName,
                ImageQualityModel.LITE.modelName
            )
            ImageQualityModel.PRO -> listOf(
                ImageQualityModel.PRO.modelName,
                ImageQualityModel.NANO_BANANA_3.modelName,
                ImageQualityModel.FAST.modelName,
                ImageQualityModel.LITE.modelName
            )
            ImageQualityModel.FAST -> listOf(
                ImageQualityModel.FAST.modelName,
                ImageQualityModel.LITE.modelName
            )
            ImageQualityModel.LITE -> listOf(
                ImageQualityModel.LITE.modelName,
                ImageQualityModel.FAST.modelName
            )
        }

        var lastError: Exception? = null
        for ((index, modelName) in candidateModels.withIndex()) {
            try {
                val imageModel = createImageModel(modelName, aspectRatio)
                val response = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
                    imageModel.generateContent(multimodalRequest)
                }
                val imagePart = response.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()

                val bitmap = imagePart?.image
                if (bitmap != null) {
                    return bitmap
                }
                lastError = IllegalStateException("No poster image was returned by $modelName.")
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                Log.w(TAG, "Image model $modelName timed out; trying fallback if available", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (!isTransientAiFailure(e)) {
                    throw e
                }
                Log.w(TAG, "Image model $modelName hit quota/transient failure; trying fallback if available", e)
                if (index < candidateModels.lastIndex) {
                    kotlinx.coroutines.delay(1_200L)
                }
            }
        }

        throw lastError
            ?: IllegalStateException("No poster image was returned by the model. Please try again.")
    }

    private fun createImageModel(
        modelName: String,
        aspectRatio: PosterAspectRatio
    ): GenerativeModel {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(aspectRatio.toSdkAspectRatio())
                .setImageSize(ImageSize.SIZE_1K)
                .build()
            if (modelName == ImageQualityModel.FAST.modelName ||
                modelName == ImageQualityModel.NANO_BANANA_3.modelName
            ) {
                // gemini-nano-banana-3 and gemini-nano-banana-2.1 support MINIMAL thinking for lower latency
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = config
        )
    }

    private fun buildPosterSynthesisPrompt(
        plan: PosterCopyPlan,
        archetype: PosterArchetype,
        extendedFooter: Boolean,
        hasUserPhoto: Boolean,
        shouldApplyCupMarking: Boolean
    ): String {
        val footerText = if (extendedFooter) {
            "Row 1: FB Messenger: laluna.cmg | Purok 1 Poblacion, Catarman, Camiguin 9104\n" +
                "Row 2: 11:00 AM – 9:00 PM | Phone: 0975 406 0080 | FB: La Luna Grill & Cafe"
        } else {
            "Row 1: FB Messenger: laluna.cmg | Poblacion, Catarman, Camiguin\n" +
                "Row 2: 11:00 AM – 9:00 PM"
        }

        val highlightsList = plan.featureHighlights.joinToString(separator = " | ")

        return buildString {
            appendLine("Design a completed, ready-to-post promotional marketing poster for LaLuna Grill + Cafe.")
            appendLine()
            appendLine("1. STRICT FOOD & DRINK VISUAL INTEGRITY:")
            if (hasUserPhoto) {
                appendLine("- Strictly preserve the EXACT real dish or drink from the HERO SUBJECT PHOTO: keep identical ingredients, toppings, garnishes, portion size/count, plating, sauces, and cup/glass contents.")
                appendLine("- NEVER swap ingredients, change piece counts, invent unshown side dishes, or replace the real item with a generic stock version.")
                appendLine("- Visual preservation checklist: ${plan.visualIntegrityNotes}")
                appendLine("- Enhance ONLY via warm studio food photography lighting, appetizing gloss/highlights, subtle realistic steam or condensation, and clean replacement of kitchen/counter clutter into LaLuna's rustic warm wooden tabletop and moody cafe rim lighting.")
            } else {
                appendLine("- Hero Subject: ${plan.visualIntegrityNotes}")
                appendLine("- Render crisp, ultra-appetizing editorial food photography with realistic studio lighting, rich texture detail, natural steam or condensation, anchored solidly on rustic warm dark wood.")
            }
            appendLine()
            appendLine("2. OFFICIAL LOCKED LOGO (TOP CENTER, SEAMLESSLY BLENDED, NO BOX):")
            appendLine("- Reproduce REFERENCE 1 prominently centered near the top of the poster, blended seamlessly onto the deep dark charcoal vignette with NO rectangular border or box.")
            appendLine("- Preserve EVERY detail faithfully: glowing golden neon double-line crescent moon facing right encasing an active yellow-orange flame with embers; chunky rounded geometric split-cut 'la' in fresh herb green (#2E7D32) and 'Luna' in warm flame orange (#FF5500); spaced uppercase orange 'GRILL + CAFE' flanked by thin green horizontal lines.")
            appendLine()
            appendLine("3. MASTER THEME, LIGHTING & COMPOSITION:")
            appendLine("- Archetype: ${archetype.promptGuidance}")
            appendLine("- Layout Arrangement: ${plan.layoutVariation}")
            appendLine("- Match REFERENCE 2's visual atmosphere ONLY: deep charcoal/espresso vignette shadows (#141416 to #1E1E24) behind all text for ultra-high mobile contrast, a radiant warm golden halo/arc glow, soft amber pendant bokeh lights in the blurred tropical cafe background, subtle lush dark green monstera/tropical foliage framing corners, and a rich rustic warm wooden tabletop.")
            appendLine("- CRITICAL: Do NOT copy the Wintermelon Milk Tea subject or Wintermelon text from REFERENCE 2.")
            appendLine()
            appendLine("4. EXACT TYPOGRAPHY & COPY TO RENDER CRISP & LEGIBLE:")
            appendLine("- Primary Accent Title (flowing expressive white handwritten brush script, optional subtle tiny green leaf flourish): \"${plan.scriptHeadline}\"")
            appendLine("- Secondary Category Title (bold classic high-contrast uppercase white serif directly below the script): \"${plan.serifCategory}\"")
            appendLine("- Micro-Tagline (clean wide-tracked uppercase white sans-serif with a flame-orange '+' divider): \"${plan.microTaglineLeft} + ${plan.microTaglineRight}\"")
            appendLine("- Handwritten Callout Note (slightly angled casual white script with subtle hand-drawn underline): \"${plan.handwrittenNote}\"")
            appendLine("- Icon Feature List: 3 clean minimalist white line-art icons inside thin circular outlines paired with neat small uppercase white sans-serif labels: $highlightsList")
            appendLine()
            if (shouldApplyCupMarking) {
                appendLine("5. MANDATORY OFFICIAL VERTICAL CUP MARKING:")
                appendLine("- Every cold drink, iced coffee, milk tea, or clear plastic cup MUST prominently display the official vertical cup decal from REFERENCE 3 running vertically down the front face of the cup: deep forest green (#005A36) 'l' and 'a' stacked at top, immediately followed by vibrant warm flame orange (#FF5500) 'L', 'u', 'n', 'a' stacked vertically below. Never leave any drink cup unbranded.")
                appendLine()
            }
            appendLine("6. STANDARDIZED DARK SEMI-TRANSPARENT FOOTER BAR (BOTTOM EDGE):")
            appendLine("- Sleek dark semi-transparent bar spanning the bottom with crisp white sans-serif text and subtle warm orange/white minimalist icons:")
            appendLine(footerText)
            appendLine()
            appendLine("Ensure razor-sharp spelling, balanced margins, zero clipped text, and vibrant, modern social-media-ready commercial polish.")
        }
    }

    private fun PosterAspectRatio.toSdkAspectRatio(): AspectRatio = when (this) {
        PosterAspectRatio.FEED_3_4 -> AspectRatio.PORTRAIT_3x4
        PosterAspectRatio.PORTRAIT_4_5 -> AspectRatio.PORTRAIT_4x5
        PosterAspectRatio.STORY_9_16 -> AspectRatio.PORTRAIT_9x16
        PosterAspectRatio.SQUARE_1_1 -> AspectRatio.SQUARE_1x1
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runCopyWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_COPY_TIMEOUT_MS) { block(primaryCopyModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary copy model timed out after ${PRIMARY_COPY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary copy model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_COPY_TIMEOUT_MS) { block(fallbackCopyModel) }
    }
}
