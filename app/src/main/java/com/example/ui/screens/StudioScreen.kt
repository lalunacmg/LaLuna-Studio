package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.DefaultPromptStarters
import com.example.model.GenerationUiState
import com.example.model.ImageQualityModel
import com.example.model.PosterArchetype
import com.example.model.PosterAspectRatio
import com.example.model.PosterCopyPlan
import com.example.model.PromptStarter
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.LocalLaLunaBrandColors
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.viewmodel.StudioUiState

@Composable
fun StudioScreen(
    uiState: StudioUiState,
    onPromptChanged: (String) -> Unit,
    onInsertSlashCommand: () -> Unit,
    onApplyStarter: (PromptStarter) -> Unit,
    onPhotoSelected: (android.net.Uri?) -> Unit,
    onArchetypeSelected: (PosterArchetype) -> Unit,
    onAspectRatioSelected: (PosterAspectRatio) -> Unit,
    onToggleCupMarking: () -> Unit,
    onToggleTaglish: () -> Unit,
    onToggleExtendedFooter: () -> Unit,
    onQualityModelSelected: (ImageQualityModel) -> Unit,
    onGenerateClick: () -> Unit,
    onDismissError: () -> Unit,
    onCopyCaption: (String) -> Unit,
    userPhotoUrl: String? = null,
    userDisplayName: String? = null,
    onAccountClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val brand = LocalLaLunaBrandColors.current
    val isGenerating = uiState.generationState is GenerationUiState.AnalyzingCopy ||
        uiState.generationState is GenerationUiState.RenderingPoster

    // Zero-permission Android Photo Picker (Google Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPhotoSelected(uri)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "hero_banner") {
                StudioHeroBanner(
                    userPhotoUrl = userPhotoUrl,
                    userDisplayName = userDisplayName,
                    onAccountClick = onAccountClick
                )
            }

            item(key = "generation_status") {
                AnimatedVisibility(
                    visible = isGenerating || uiState.generationState is GenerationUiState.Error,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    when (val state = uiState.generationState) {
                        is GenerationUiState.AnalyzingCopy -> {
                            GeneratingProgressCard(
                                stageLabel = stringResource(R.string.stage_analyzing),
                                plan = null,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                        is GenerationUiState.RenderingPoster -> {
                            GeneratingProgressCard(
                                stageLabel = stringResource(R.string.stage_rendering),
                                plan = state.plan,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                        is GenerationUiState.Error -> {
                            GenerationErrorCard(
                                error = state,
                                onRetry = onGenerateClick,
                                onDismiss = onDismissError,
                                onCopyCaption = onCopyCaption,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                        else -> Unit
                    }
                }
            }

            item(key = "photo_upload") {
                PhotoInputSection(
                    selectedPhotoUri = uiState.selectedPhotoUri,
                    enabled = !isGenerating,
                    onPickPhoto = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRemovePhoto = { onPhotoSelected(null) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            item(key = "prompt_section") {
                PromptInputSection(
                    promptText = uiState.promptText,
                    slashPromptHintVisible = uiState.slashPromptHintVisible,
                    enabled = !isGenerating,
                    onPromptChanged = onPromptChanged,
                    onInsertSlash = onInsertSlashCommand,
                    onApplyStarter = onApplyStarter,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            item(key = "archetype_section") {
                ArchetypeSelectorSection(
                    selected = uiState.selectedArchetype,
                    enabled = !isGenerating,
                    onSelected = onArchetypeSelected
                )
            }

            item(key = "format_options") {
                FormatAndOptionsSection(
                    selectedAspectRatio = uiState.selectedAspectRatio,
                    includeCupMarking = uiState.includeCupMarking,
                    includeTaglish = uiState.includeTaglish,
                    extendedFooter = uiState.extendedFooter,
                    qualityModel = uiState.qualityModel,
                    enabled = !isGenerating,
                    onAspectRatioSelected = onAspectRatioSelected,
                    onToggleCupMarking = onToggleCupMarking,
                    onToggleTaglish = onToggleTaglish,
                    onToggleExtendedFooter = onToggleExtendedFooter,
                    onQualityModelSelected = onQualityModelSelected,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            item(key = "generate_cta") {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Button(
                        onClick = onGenerateClick,
                        enabled = !isGenerating,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = brand.flameOrange,
                            contentColor = brand.warmIvory,
                            disabledContainerColor = brand.charredWoodElevated,
                            disabledContentColor = brand.latteMuted
                        ),
                        contentPadding = PaddingValues(vertical = 16.dp, horizontal = 24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("generate_poster_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = brand.amberGold,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.action_generating),
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.action_generate_poster),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioHeroBanner(
    userPhotoUrl: String?,
    userDisplayName: String?,
    onAccountClick: () -> Unit
) {
    val brand = LocalLaLunaBrandColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(242.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_studio_hero_1797192343048),
            contentDescription = stringResource(R.string.studio_hero_title),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Rich dark espresso scrim & warm golden rim glow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            brand.espressoDeep.copy(alpha = 0.58f),
                            brand.espressoDeep.copy(alpha = 0.72f),
                            brand.espressoDeep
                        )
                    )
                )
        )
        // Subtle golden crescent light arc accent
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        brand.amberGold.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.2f),
                    radius = size.width * 0.45f
                )
            )
        }
        // Signed-in Google Account avatar trigger in top-right safe area
        IconButton(
            onClick = onAccountClick,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 38.dp, end = 14.dp)
                .minimumInteractiveComponentSize()
                .testTag("studio_account_button")
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(brand.charredWoodElevated)
                    .border(1.5.dp, brand.amberGold.copy(alpha = 0.75f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (!userPhotoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = userPhotoUrl,
                        contentDescription = stringResource(R.string.auth_account_menu_cd),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val initial = userDisplayName?.firstOrNull()?.uppercaseChar()?.toString() ?: "L"
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.labelLarge,
                        color = brand.amberSoft
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(top = 32.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = brand.herbGreen.copy(alpha = 0.88f)
                ) {
                    Text(
                        text = "la",
                        style = MaterialTheme.typography.labelMedium,
                        color = brand.warmIvory,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "Luna",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = brand.flameBright
                )
                Text(
                    text = stringResource(R.string.studio_brand_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.amberSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.studio_hero_script),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = CaveatFontFamily
                ),
                color = brand.warmIvory
            )
            Text(
                text = stringResource(R.string.studio_hero_title),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = PlayfairDisplayFontFamily
                ),
                color = brand.warmIvory
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.studio_hero_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = brand.latteMuted
            )
        }
    }
}

@Composable
private fun PhotoInputSection(
    selectedPhotoUri: android.net.Uri?,
    enabled: Boolean,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brand = LocalLaLunaBrandColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.photo_section_title),
                style = MaterialTheme.typography.titleMedium,
                color = brand.warmIvory
            )
            Text(
                text = stringResource(R.string.photo_section_optional),
                style = MaterialTheme.typography.labelSmall,
                color = brand.herbBright
            )
        }

        if (selectedPhotoUri == null) {
            val dashColor = brand.amberGold.copy(alpha = 0.45f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(brand.charredWood)
                    .drawBehind {
                        drawRoundRect(
                            color = dashColor,
                            cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                            style = Stroke(
                                width = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                            )
                        )
                    }
                    .clickable(enabled = enabled, onClick = onPickPhoto)
                    .padding(horizontal = 20.dp, vertical = 22.dp)
                    .testTag("pick_dish_photo_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(brand.flameOrange.copy(alpha = 0.16f))
                            .border(1.dp, brand.flameOrange.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = stringResource(R.string.photo_pick_cta),
                            tint = brand.flameBright,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.photo_pick_cta),
                            style = MaterialTheme.typography.titleMedium,
                            color = brand.warmIvory
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = stringResource(R.string.photo_pick_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.latteMuted
                        )
                    }
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = brand.charredWood),
                border = BorderStroke(1.dp, brand.herbVibrant.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AsyncImage(
                        model = selectedPhotoUri,
                        contentDescription = stringResource(R.string.photo_section_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = brand.herbBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.photo_integrity_badge),
                                style = MaterialTheme.typography.labelMedium,
                                color = brand.herbBright
                            )
                        }
                        Text(
                            text = stringResource(R.string.photo_integrity_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.latteMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onPickPhoto,
                                enabled = enabled,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, brand.amberGold.copy(alpha = 0.5f)),
                                modifier = Modifier.testTag("change_dish_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = brand.amberSoft
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.photo_change_cta),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = brand.amberSoft
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onRemovePhoto,
                        enabled = enabled,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("remove_dish_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.photo_remove_cd),
                            tint = brand.latteMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PromptInputSection(
    promptText: String,
    slashPromptHintVisible: Boolean,
    enabled: Boolean,
    onPromptChanged: (String) -> Unit,
    onInsertSlash: () -> Unit,
    onApplyStarter: (PromptStarter) -> Unit,
    modifier: Modifier = Modifier
) {
    val brand = LocalLaLunaBrandColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.prompt_section_title),
                style = MaterialTheme.typography.titleMedium,
                color = brand.warmIvory
            )
            Surface(
                onClick = onInsertSlash,
                enabled = enabled,
                shape = RoundedCornerShape(50),
                color = brand.flameOrange.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, brand.flameOrange.copy(alpha = 0.45f)),
                modifier = Modifier.testTag("insert_slash_poster_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = null,
                        tint = brand.flameBright,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "/poster",
                        style = MaterialTheme.typography.labelMedium,
                        color = brand.flameBright
                    )
                }
            }
        }

        OutlinedTextField(
            value = promptText,
            onValueChange = onPromptChanged,
            enabled = enabled,
            placeholder = {
                Text(
                    text = stringResource(R.string.prompt_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = brand.latteMuted.copy(alpha = 0.65f)
                )
            },
            minLines = 3,
            maxLines = 5,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = brand.charredWood,
                unfocusedContainerColor = brand.charredWood,
                disabledContainerColor = brand.charredWood.copy(alpha = 0.6f),
                focusedBorderColor = brand.flameOrange,
                unfocusedBorderColor = brand.subtleOutline,
                focusedTextColor = brand.warmIvory,
                unfocusedTextColor = brand.warmIvory,
                cursorColor = brand.amberGold
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("poster_prompt_input")
        )

        if (slashPromptHintVisible) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, brand.amberGold.copy(alpha = 0.55f))
            ) {
                Text(
                    text = stringResource(R.string.prompt_empty_slash_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = brand.amberSoft,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        } else {
            Text(
                text = stringResource(R.string.prompt_helper_slash),
                style = MaterialTheme.typography.bodySmall,
                color = brand.latteMuted
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DefaultPromptStarters, key = { it.label }) { starter ->
                Surface(
                    onClick = { onApplyStarter(starter) },
                    enabled = enabled,
                    shape = RoundedCornerShape(50),
                    color = brand.charredWoodElevated,
                    border = BorderStroke(1.dp, brand.subtleOutline),
                    modifier = Modifier.testTag("starter_chip_${starter.label.lowercase().replace(" ", "_")}")
                ) {
                    Text(
                        text = starter.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = brand.warmIvory,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchetypeSelectorSection(
    selected: PosterArchetype,
    enabled: Boolean,
    onSelected: (PosterArchetype) -> Unit
) {
    val brand = LocalLaLunaBrandColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.archetype_section_title),
            style = MaterialTheme.typography.titleMedium,
            color = brand.warmIvory,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(PosterArchetype.entries, key = { it.id }) { archetype ->
                val isSelected = archetype == selected
                val borderColor = if (isSelected) brand.flameOrange else brand.subtleOutline
                val bgColor = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    brand.charredWood
                }
                Card(
                    onClick = { if (enabled) onSelected(archetype) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = bgColor),
                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .width(172.dp)
                        .testTag("archetype_card_${archetype.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) brand.flameOrange else brand.charredWoodElevated
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = archetype.icon(),
                                    contentDescription = null,
                                    tint = if (isSelected) brand.warmIvory else brand.amberGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (archetype.defaultCupMarking) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = brand.herbGreen.copy(alpha = 0.85f)
                                ) {
                                    Text(
                                        text = "CUP LOGO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = brand.warmIvory,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(archetype.titleRes),
                            style = MaterialTheme.typography.titleSmall,
                            color = brand.warmIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(archetype.subtitleRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.latteMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatAndOptionsSection(
    selectedAspectRatio: PosterAspectRatio,
    includeCupMarking: Boolean,
    includeTaglish: Boolean,
    extendedFooter: Boolean,
    qualityModel: ImageQualityModel,
    enabled: Boolean,
    onAspectRatioSelected: (PosterAspectRatio) -> Unit,
    onToggleCupMarking: () -> Unit,
    onToggleTaglish: () -> Unit,
    onToggleExtendedFooter: () -> Unit,
    onQualityModelSelected: (ImageQualityModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val brand = LocalLaLunaBrandColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.format_section_title),
            style = MaterialTheme.typography.titleMedium,
            color = brand.warmIvory
        )

        // Aspect Ratio row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PosterAspectRatio.entries.forEach { ratio ->
                val selected = ratio == selectedAspectRatio
                Surface(
                    onClick = { onAspectRatioSelected(ratio) },
                    enabled = enabled,
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) brand.amberGold.copy(alpha = 0.18f) else brand.charredWood,
                    border = BorderStroke(
                        1.dp,
                        if (selected) brand.amberGold else brand.subtleOutline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ratio_option_${ratio.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = ratio.ratioLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) brand.amberSoft else brand.warmIvory
                        )
                        Text(
                            text = ratio.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.latteMuted
                        )
                    }
                }
            }
        }

        // Brand toggle chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = includeCupMarking,
                    onClick = onToggleCupMarking,
                    enabled = enabled,
                    label = { Text(stringResource(R.string.option_cup_marking)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedLabelColor = brand.herbBright,
                        containerColor = brand.charredWood,
                        labelColor = brand.latteMuted
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = enabled,
                        selected = includeCupMarking,
                        borderColor = brand.subtleOutline,
                        selectedBorderColor = brand.herbVibrant
                    ),
                    modifier = Modifier.testTag("toggle_cup_marking_chip")
                )
            }
            item {
                FilterChip(
                    selected = includeTaglish,
                    onClick = onToggleTaglish,
                    enabled = enabled,
                    label = { Text(stringResource(R.string.option_taglish)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = brand.flameBright,
                        containerColor = brand.charredWood,
                        labelColor = brand.latteMuted
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = enabled,
                        selected = includeTaglish,
                        borderColor = brand.subtleOutline,
                        selectedBorderColor = brand.flameOrange
                    ),
                    modifier = Modifier.testTag("toggle_taglish_chip")
                )
            }
            item {
                FilterChip(
                    selected = extendedFooter,
                    onClick = onToggleExtendedFooter,
                    enabled = enabled,
                    label = { Text(stringResource(R.string.option_extended_footer)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = brand.amberSoft,
                        containerColor = brand.charredWood,
                        labelColor = brand.latteMuted
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = enabled,
                        selected = extendedFooter,
                        borderColor = brand.subtleOutline,
                        selectedBorderColor = brand.amberGold
                    ),
                    modifier = Modifier.testTag("toggle_extended_footer_chip")
                )
            }
        }

        // Model selector toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(brand.charredWood)
                .border(1.dp, brand.subtleOutline, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ImageQualityModel.entries.forEach { model ->
                val isSelected = model == qualityModel
                Surface(
                    onClick = { onQualityModelSelected(model) },
                    enabled = enabled,
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) brand.charredWoodElevated else Color.Transparent,
                    border = if (isSelected) BorderStroke(1.dp, brand.flameOrange.copy(alpha = 0.6f)) else null,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quality_model_${model.name.lowercase()}")
                ) {
                    Text(
                        text = stringResource(model.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) brand.warmIvory else brand.latteMuted,
                        modifier = Modifier
                            .padding(vertical = 10.dp)
                            .fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun GeneratingProgressCard(
    stageLabel: String,
    plan: PosterCopyPlan?,
    modifier: Modifier = Modifier
) {
    val brand = LocalLaLunaBrandColors.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shimmerOffset by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_offset"
    )

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = brand.charredWood),
        border = BorderStroke(
            1.5.dp,
            Brush.horizontalGradient(
                colors = listOf(
                    brand.flameOrange.copy(alpha = 0.4f + 0.5f * shimmerOffset),
                    brand.amberGold.copy(alpha = 0.9f - 0.4f * shimmerOffset),
                    brand.herbVibrant.copy(alpha = 0.5f + 0.4f * shimmerOffset)
                )
            )
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = brand.flameOrange,
                    trackColor = brand.charredWoodElevated,
                    strokeWidth = 3.dp
                )
                Text(
                    text = stageLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = brand.amberSoft
                )
            }

            if (plan != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(brand.espressoDeep.copy(alpha = 0.85f))
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = plan.scriptHeadline,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = CaveatFontFamily
                            ),
                            color = brand.warmIvory
                        )
                        Text(
                            text = plan.serifCategory,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = PlayfairDisplayFontFamily
                            ),
                            color = brand.warmIvory
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = plan.microTaglineLeft,
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.latteMuted
                            )
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.flameOrange
                            )
                            Text(
                                text = plan.microTaglineRight,
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.latteMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = plan.handwrittenNote,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = CaveatFontFamily
                            ),
                            color = brand.amberSoft
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GenerationErrorCard(
    error: GenerationUiState.Error,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onCopyCaption: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val brand = LocalLaLunaBrandColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (error.isQuotaOrBillingError) {
                                stringResource(R.string.error_quota_blaze_title)
                            } else {
                                error.message
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        if (error.isQuotaOrBillingError) {
                            Text(
                                text = stringResource(R.string.error_quota_blaze_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.88f)
                            )
                        }
                        if (!error.detail.isNullOrBlank()) {
                            Text(
                                text = error.detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.72f),
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dismiss_error_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_dismiss),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.testTag("retry_generate_button")
                    ) {
                        Text(text = stringResource(R.string.action_retry))
                    }
                }
            }
        }

        val partialPlan = error.partialPlan
        if (partialPlan != null) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = brand.charredWood),
                border = BorderStroke(1.dp, brand.amberGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.partial_plan_ready_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.amberSoft
                        )
                        if (partialPlan.socialCaption.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onCopyCaption(partialPlan.socialCaption) },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, brand.flameOrange.copy(alpha = 0.6f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("copy_partial_caption_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_copy_caption),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = brand.flameBright
                                )
                            }
                        }
                    }
                    Text(
                        text = "${partialPlan.scriptHeadline} — ${partialPlan.serifCategory}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = PlayfairDisplayFontFamily
                        ),
                        color = brand.warmIvory
                    )
                    if (partialPlan.socialCaption.isNotBlank()) {
                        Text(
                            text = partialPlan.socialCaption,
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.latteMuted
                        )
                    }
                }
            }
        }
    }
}

private fun PosterArchetype.icon(): ImageVector = when (this) {
    PosterArchetype.SIGNATURE_BEVERAGE -> Icons.Filled.LocalCafe
    PosterArchetype.LOADED_COMBO -> Icons.Filled.LunchDining
    PosterArchetype.SIZZLING_SAVORY -> Icons.Filled.LocalFireDepartment
    PosterArchetype.COMFORT_DINING -> Icons.Filled.Restaurant
    PosterArchetype.EVENING_ATMOSPHERE -> Icons.Filled.NightsStay
}
