package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.SavedPoster
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.LocalLaLunaBrandColors
import com.example.ui.theme.PlayfairDisplayFontFamily
import java.io.File

@Composable
fun PosterDetailScreen(
    poster: SavedPoster,
    onClose: () -> Unit,
    onCopyCaption: (String) -> Unit,
    onSaveToPhotos: (SavedPoster) -> Unit,
    onSharePoster: (SavedPoster) -> Unit,
    onRemixLayout: () -> Unit,
    onDeletePoster: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val brand = LocalLaLunaBrandColors.current
    var isFullScreenZoom by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    BackHandler {
        if (isFullScreenZoom) {
            isFullScreenZoom = false
        } else {
            onClose()
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = brand.charredWoodElevated,
            title = {
                Text(
                    text = stringResource(R.string.action_delete_poster),
                    color = brand.warmIvory
                )
            },
            text = {
                Text(
                    text = "Remove this poster from your La Luna Studio gallery?",
                    color = brand.latteMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePoster(poster.id)
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete_poster),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(
                        text = stringResource(R.string.action_dismiss),
                        color = brand.warmIvory
                    )
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brand.espressoDeep)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("poster_detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_close_cd),
                        tint = brand.warmIvory
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.dp, brand.herbVibrant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            tint = brand.herbBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.result_ready_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.herbBright
                        )
                    }
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_poster_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete_poster),
                        tint = brand.latteMuted
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Poster Artwork Showcase
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(brand.charredWood)
                        .clickable { isFullScreenZoom = true }
                        .testTag("poster_artwork_preview")
                ) {
                    AsyncImage(
                        model = File(poster.imagePath),
                        contentDescription = "${poster.scriptHeadline} ${poster.serifCategory}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(poster.aspectRatio.previewRatio.coerceIn(0.56f, 1.1f))
                    )
                    Surface(
                        shape = CircleShape,
                        color = brand.espressoDeep.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fullscreen,
                            contentDescription = stringResource(R.string.action_zoom_cd),
                            tint = brand.warmIvory,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                }

                // Action Row: Save, Share, Remix
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onSaveToPhotos(poster) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = brand.flameOrange,
                            contentColor = brand.warmIvory
                        ),
                        contentPadding = PaddingValues(vertical = 13.dp, horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("save_to_photos_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_save_photos),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    OutlinedButton(
                        onClick = { onSharePoster(poster) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, brand.amberGold.copy(alpha = 0.7f)),
                        contentPadding = PaddingValues(vertical = 13.dp, horizontal = 12.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("share_poster_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            tint = brand.amberSoft,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_share_poster),
                            style = MaterialTheme.typography.labelMedium,
                            color = brand.amberSoft
                        )
                    }

                    OutlinedButton(
                        onClick = onRemixLayout,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, brand.subtleOutline),
                        contentPadding = PaddingValues(vertical = 13.dp, horizontal = 12.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("remix_layout_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = brand.warmIvory,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.action_remix_layout),
                            style = MaterialTheme.typography.labelMedium,
                            color = brand.warmIvory
                        )
                    }
                }

                // Ready-to-Paste FB & IG Social Caption Card
                if (poster.socialCaption.isNotBlank()) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = brand.charredWood),
                        border = BorderStroke(1.dp, brand.subtleOutline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.result_caption_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = brand.amberSoft
                                )
                                Surface(
                                    onClick = { onCopyCaption(poster.socialCaption) },
                                    shape = RoundedCornerShape(50),
                                    color = brand.flameOrange.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, brand.flameOrange.copy(alpha = 0.5f)),
                                    modifier = Modifier.testTag("copy_caption_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = null,
                                            tint = brand.flameBright,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.action_copy_caption),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = brand.flameBright
                                        )
                                    }
                                }
                            }
                            Text(
                                text = poster.socialCaption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = brand.warmIvory
                            )
                        }
                    }
                }

                // Typography & Brand Badges Summary Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = brand.charredWood),
                    border = BorderStroke(1.dp, brand.subtleOutline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = poster.scriptHeadline,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = CaveatFontFamily
                            ),
                            color = brand.warmIvory
                        )
                        Text(
                            text = poster.serifCategory,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = PlayfairDisplayFontFamily
                            ),
                            color = brand.amberSoft
                        )
                        if (poster.handwrittenNote.isNotBlank()) {
                            Text(
                                text = poster.handwrittenNote,
                                style = MaterialTheme.typography.bodyMedium,
                                color = brand.latteMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MetadataPill(text = poster.aspectRatio.ratioLabel)
                            MetadataPill(text = stringResource(poster.archetype.titleRes))
                            if (poster.hasCupMarking) {
                                MetadataPill(text = "Cup Logo", accentGreen = true)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Full-Screen Zoom Lightbox Overlay
        if (isFullScreenZoom) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(brand.espressoDeep.copy(alpha = 0.96f))
                    .clickable { isFullScreenZoom = false }
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = File(poster.imagePath),
                    contentDescription = "${poster.scriptHeadline} ${poster.serifCategory}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { isFullScreenZoom = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .clip(CircleShape)
                        .background(brand.charredWoodElevated)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_close_cd),
                        tint = brand.warmIvory
                    )
                }
            }
        }
    }
}

@Composable
private fun MetadataPill(
    text: String,
    accentGreen: Boolean = false
) {
    val brand = LocalLaLunaBrandColors.current
    Surface(
        shape = RoundedCornerShape(50),
        color = if (accentGreen) MaterialTheme.colorScheme.tertiaryContainer else brand.charredWoodElevated
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (accentGreen) brand.herbBright else brand.latteMuted,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
