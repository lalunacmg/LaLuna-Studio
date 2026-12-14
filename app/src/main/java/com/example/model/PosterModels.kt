package com.example.model

import androidx.annotation.StringRes
import com.example.R

enum class PosterArchetype(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val defaultCupMarking: Boolean,
    val promptGuidance: String,
    val layoutVariations: List<String>
) {
    SIGNATURE_BEVERAGE(
        id = "signature_beverage",
        titleRes = R.string.archetype_beverage_title,
        subtitleRes = R.string.archetype_beverage_sub,
        defaultCupMarking = true,
        promptGuidance = "Signature Beverage Feature: Hero cold drink standing on rich rustic wood or held naturally, paired with crisp circular white line-art feature icons and an angled casual handwritten note on the opposite side, warm golden halo arc and amber pendant bokeh lights behind.",
        layoutVariations = listOf(
            "Hero drink on left resting on rustic wood, bold script+serif typography and 3 circular feature icons stacked on the right",
            "Hero drink centered on rustic wood with subtle golden backlight halo, split headline flanking above, circular icons neatly aligned below",
            "Hero drink slightly right-of-center with glistening condensation, expressive typography column on the left with sip-by-sip highlight cues"
        )
    ),
    LOADED_COMBO(
        id = "loaded_combo",
        titleRes = R.string.archetype_combo_title,
        subtitleRes = R.string.archetype_combo_sub,
        defaultCupMarking = true,
        promptGuidance = "Loaded Combo / Signature Pairing: Plated appetizer, nachos, burger, or savory skillet in the crisp foreground paired with a branded LaLuna iced drink in the midground on rustic dark wood, master script + uppercase serif headline at the top, and circular white line-art feature icons along the side or bottom.",
        layoutVariations = listOf(
            "Foreground platter lower-left with branded iced drink midground-right, headline top-center beneath the locked logo",
            "Diagonal tabletop pairing with savory dish centered foreground and branded iced drink slightly behind-left, circular feature icons across lower-right",
            "Elevated 45-degree cafe table layout with bold top editorial banner and clean dark vignette behind headlines"
        )
    ),
    SIZZLING_SAVORY(
        id = "sizzling_savory",
        titleRes = R.string.archetype_sizzling_title,
        subtitleRes = R.string.archetype_sizzling_sub,
        defaultCupMarking = false,
        promptGuidance = "Sizzling Savory Dish: Steaming hot cast-iron skillet or sizzling grill platter on a rustic wooden base with realistic rising steam, appetizing caramelized gloss, warm golden ember rim lighting, and glowing bokeh lights behind dark charcoal vignette text areas.",
        layoutVariations = listOf(
            "Steaming sizzling platter hero lower-center with rising natural steam, bold script+serif headline upper-center below the locked logo, 3 circular flavor icons along right",
            "Hero sizzling plate anchored left-foreground on charred wood, dynamic editorial copy column on right with handwritten Taglish callout",
            "Dramatic close-up tabletop angle highlighting sizzling texture and steam, clean dark espresso upper vignette holding headline and micro-tagline"
        )
    ),
    COMFORT_DINING(
        id = "comfort_dining",
        titleRes = R.string.archetype_comfort_title,
        subtitleRes = R.string.archetype_comfort_sub,
        defaultCupMarking = false,
        promptGuidance = "Comfort Dining / Sunset View: Appetizing plated pasta or gourmet entree on a rustic warm wooden table with warm cafe pendant lights and hints of Camiguin coastal twilight ambiance in soft bokeh, preserving the master script + serif headline hierarchy and sleek dark footer.",
        layoutVariations = listOf(
            "Hero plated entree foreground-center with soft warm twilight bokeh and tropical foliage framing corners, elegant headline stacked above",
            "Asymmetric dining-table composition with dish lower-right and editorial white script + serif typography framed on the dark left vignette",
            "Intimate warm-lit candle/pendant cafe dining angle with subtle golden arc halo and neat 3-icon horizontal highlight strip"
        )
    ),
    EVENING_ATMOSPHERE(
        id = "evening_atmosphere",
        titleRes = R.string.archetype_evening_title,
        subtitleRes = R.string.archetype_evening_sub,
        defaultCupMarking = false,
        promptGuidance = "Evening Atmosphere / Spot Feature: Inviting editorial showcase of LaLuna Grill + Cafe's cozy tropical patio under glowing twilight string lights and lush palms, seamlessly integrating the locked logo, master typography system, handwritten invitation note, and contact footer.",
        layoutVariations = listOf(
            "Full-bleed twilight patio editorial overlay with deep charcoal vignette at top and bottom for razor-sharp typography",
            "Split atmospheric composition showcasing warm string-lit dining tables below and clean moody espresso typographic header above",
            "Framing tropical palm silhouettes with warm amber glow, centered script + serif invitation and 3 circular venue highlights"
        )
    );

    companion object {
        fun fromId(id: String): PosterArchetype =
            entries.firstOrNull { it.id == id } ?: SIGNATURE_BEVERAGE
    }
}

enum class PosterAspectRatio(
    val id: String,
    val label: String,
    val ratioLabel: String,
    val previewRatio: Float
) {
    FEED_3_4("3:4", "Feed", "3:4", 3f / 4f),
    PORTRAIT_4_5("4:5", "IG Feed", "4:5", 4f / 5f),
    STORY_9_16("9:16", "Story", "9:16", 9f / 16f),
    SQUARE_1_1("1:1", "Square", "1:1", 1f);

    companion object {
        fun fromId(id: String): PosterAspectRatio =
            entries.firstOrNull { it.id == id } ?: FEED_3_4
    }
}

enum class ImageQualityModel(
    val modelName: String,
    @StringRes val labelRes: Int
) {
    LITE("gemini-3.1-flash-lite-image", R.string.option_model_lite),
    FAST("gemini-nano-banana-2.1", R.string.option_model_fast),
    NANO_BANANA_3("gemini-nano-banana-3", R.string.option_model_nb3),
    PRO("gemini-3-pro-image", R.string.option_model_pro)
}

enum class BrandAssetType(
    val fileName: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val defaultDrawableRes: Int
) {
    OFFICIAL_LOGO(
        fileName = "custom_logo.png",
        titleRes = R.string.brand_asset_logo_title,
        descriptionRes = R.string.brand_asset_logo_desc,
        defaultDrawableRes = R.drawable.img_laluna_logo_1797192339285
    ),
    MASTER_THEME(
        fileName = "custom_reference_theme.png",
        titleRes = R.string.brand_asset_theme_title,
        descriptionRes = R.string.brand_asset_theme_desc,
        defaultDrawableRes = R.drawable.img_reference_theme_1797192340598
    ),
    CUP_MARKING(
        fileName = "custom_cup_marking.png",
        titleRes = R.string.brand_asset_cup_title,
        descriptionRes = R.string.brand_asset_cup_desc,
        defaultDrawableRes = R.drawable.img_cup_marking_1797192341166
    )
}

data class PosterCopyPlan(
    val scriptHeadline: String,
    val serifCategory: String,
    val microTaglineLeft: String,
    val microTaglineRight: String,
    val handwrittenNote: String,
    val featureHighlights: List<String>,
    val hasColdDrink: Boolean,
    val layoutVariation: String,
    val visualIntegrityNotes: String,
    val socialCaption: String
)

data class SavedPoster(
    val id: String,
    val imagePath: String,
    val createdAtMillis: Long,
    val prompt: String,
    val archetype: PosterArchetype,
    val aspectRatio: PosterAspectRatio,
    val scriptHeadline: String,
    val serifCategory: String,
    val handwrittenNote: String,
    val featureHighlights: List<String>,
    val socialCaption: String,
    val hasCupMarking: Boolean,
    val usedCustomPhoto: Boolean
)

data class PromptStarter(
    val label: String,
    val command: String,
    val archetype: PosterArchetype,
    val includeCupMarking: Boolean
)

val DefaultPromptStarters = listOf(
    PromptStarter(
        label = "Wintermelon Tea",
        command = "/poster Wintermelon Milk Tea with creamy foam swirl and chewy boba pearls",
        archetype = PosterArchetype.SIGNATURE_BEVERAGE,
        includeCupMarking = true
    ),
    PromptStarter(
        label = "Sizzling Sisig",
        command = "/poster Sizzling Pork Sisig topped with fresh egg, chili, and calamansi on a steaming skillet",
        archetype = PosterArchetype.SIZZLING_SAVORY,
        includeCupMarking = false
    ),
    PromptStarter(
        label = "Nachos + Latte",
        command = "/poster Loaded Beef Nachos skillet paired with Iced Caramel Macchiato combo special",
        archetype = PosterArchetype.LOADED_COMBO,
        includeCupMarking = true
    ),
    PromptStarter(
        label = "Creamy Pasta",
        command = "/poster Creamy Truffle Carbonara Pasta with toasted garlic bread for sunset dinner",
        archetype = PosterArchetype.COMFORT_DINING,
        includeCupMarking = false
    ),
    PromptStarter(
        label = "Night Hangout",
        command = "/poster Cozy weekend dinner & chill drinks under the warm lights at LaLuna patio",
        archetype = PosterArchetype.EVENING_ATMOSPHERE,
        includeCupMarking = true
    )
)

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data object AnalyzingCopy : GenerationUiState
    data class RenderingPoster(val plan: PosterCopyPlan) : GenerationUiState
    data class Success(val poster: SavedPoster, val plan: PosterCopyPlan) : GenerationUiState
    data class Error(
        val message: String,
        val detail: String? = null,
        val isQuotaOrBillingError: Boolean = false,
        val partialPlan: PosterCopyPlan? = null
    ) : GenerationUiState
}
