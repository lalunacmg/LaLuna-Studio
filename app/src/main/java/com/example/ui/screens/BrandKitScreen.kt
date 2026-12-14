package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.BrandAssetType
import com.example.ui.theme.LocalLaLunaBrandColors
import com.example.ui.theme.PlayfairDisplayFontFamily
import java.io.File

private data class PaletteSwatch(
    val name: String,
    val hex: String,
    val role: String,
    val color: Color
)

@Composable
fun BrandKitScreen(
    customAssetPaths: Map<BrandAssetType, String?>,
    assetRevision: Int,
    onReplaceAsset: (BrandAssetType, Uri) -> Unit,
    onResetAsset: (BrandAssetType) -> Unit,
    onCopyHex: (String) -> Unit,
    userDisplayName: String? = null,
    userEmail: String? = null,
    userPhotoUrl: String? = null,
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val brand = LocalLaLunaBrandColors.current
    var pendingAssetType by remember { mutableStateOf<BrandAssetType?>(null) }

    val assetPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = pendingAssetType
        pendingAssetType = null
        if (uri != null && target != null) {
            onReplaceAsset(target, uri)
        }
    }

    val swatches = remember(brand) {
        listOf(
            PaletteSwatch("Flame Orange", "#FF5500", "\"Luna\" & + dividers", brand.flameOrange),
            PaletteSwatch("Fresh Herb Green", "#005A36", "\"la\" & foliage", brand.herbGreen),
            PaletteSwatch("Warm Amber Gold", "#F5B041", "Neon crescent & bokeh", brand.amberGold),
            PaletteSwatch("Dark Espresso", "#141416", "Vignette contrast", brand.espressoDeep)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brand.espressoDeep),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.brand_kit_title),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = PlayfairDisplayFontFamily
                        ),
                        color = brand.warmIvory
                    )
                    Text(
                        text = stringResource(R.string.brand_kit_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = brand.latteMuted
                    )
                }
            }

            item(key = "google_account") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = brand.charredWood),
                    border = BorderStroke(1.dp, brand.amberGold.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(brand.charredWoodElevated)
                                .border(1.dp, brand.amberGold.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!userPhotoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = userPhotoUrl,
                                    contentDescription = userDisplayName ?: stringResource(R.string.auth_account_section),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = userDisplayName?.firstOrNull()?.uppercaseChar()?.toString() ?: "G",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = brand.amberSoft
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userDisplayName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.auth_account_section),
                                style = MaterialTheme.typography.titleSmall,
                                color = brand.warmIvory
                            )
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brand.latteMuted
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, brand.flameOrange.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("brand_kit_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                tint = brand.flameBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.auth_sign_out),
                                style = MaterialTheme.typography.labelMedium,
                                color = brand.flameBright
                            )
                        }
                    }
                }
            }

            item(key = "assets_header") {
                Text(
                    text = stringResource(R.string.brand_assets_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = brand.warmIvory
                )
            }

            items(BrandAssetType.entries.size, key = { BrandAssetType.entries[it].name }) { idx ->
                val assetType = BrandAssetType.entries[idx]
                val customPath = customAssetPaths[assetType]
                BrandAssetCard(
                    assetType = assetType,
                    customFilePath = customPath,
                    revision = assetRevision,
                    onReplace = {
                        pendingAssetType = assetType
                        assetPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onReset = { onResetAsset(assetType) }
                )
            }

            item(key = "palette") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.brand_palette_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = brand.warmIvory
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        swatches.take(2).forEach { swatch ->
                            PaletteSwatchCard(
                                swatch = swatch,
                                onClick = { onCopyHex(swatch.hex) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        swatches.drop(2).forEach { swatch ->
                            PaletteSwatchCard(
                                swatch = swatch,
                                onClick = { onCopyHex(swatch.hex) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item(key = "footer_standards") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.brand_footer_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = brand.warmIvory
                    )
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = brand.charredWood),
                        border = BorderStroke(1.dp, brand.amberGold.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Forum,
                                    contentDescription = null,
                                    tint = brand.flameBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.brand_footer_row1),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = brand.warmIvory
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    tint = brand.amberGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.brand_footer_row2),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = brand.warmIvory
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = brand.herbBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.brand_footer_extended),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brand.latteMuted
                                )
                            }
                        }
                    }
                }
            }

            item(key = "integrity_rules") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    ),
                    border = BorderStroke(1.dp, brand.herbVibrant.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = brand.herbBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.brand_integrity_section),
                                style = MaterialTheme.typography.titleSmall,
                                color = brand.herbBright
                            )
                        }
                        Text(
                            text = stringResource(R.string.brand_integrity_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.warmIvory.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BrandAssetCard(
    assetType: BrandAssetType,
    customFilePath: String?,
    revision: Int,
    onReplace: () -> Unit,
    onReset: () -> Unit
) {
    val brand = LocalLaLunaBrandColors.current
    val isCustom = customFilePath != null

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = brand.charredWood),
        border = BorderStroke(1.dp, brand.subtleOutline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(brand.espressoDeep)
            ) {
                if (customFilePath != null) {
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    val cacheKey = "${customFilePath}_$revision"
                    AsyncImage(
                        model = coil.request.ImageRequest.Builder(ctx)
                            .data(File(customFilePath))
                            .memoryCacheKey(cacheKey)
                            .diskCacheKey(cacheKey)
                            .build(),
                        contentDescription = stringResource(assetType.titleRes),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = assetType.defaultDrawableRes),
                        contentDescription = stringResource(assetType.titleRes),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(assetType.titleRes),
                        style = MaterialTheme.typography.titleSmall,
                        color = brand.warmIvory
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isCustom) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        }
                    ) {
                        Text(
                            text = stringResource(
                                if (isCustom) R.string.brand_asset_custom_badge else R.string.brand_asset_bundled_badge
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCustom) brand.amberSoft else brand.herbBright,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(assetType.descriptionRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = brand.latteMuted
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onReplace,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, brand.amberGold.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("replace_asset_${assetType.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Upload,
                            contentDescription = null,
                            tint = brand.amberSoft,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.brand_asset_replace),
                            style = MaterialTheme.typography.labelMedium,
                            color = brand.amberSoft
                        )
                    }
                    if (isCustom) {
                        TextButton(
                            onClick = onReset,
                            modifier = Modifier.testTag("reset_asset_${assetType.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = brand.latteMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.brand_asset_reset),
                                style = MaterialTheme.typography.labelMedium,
                                color = brand.latteMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaletteSwatchCard(
    swatch: PaletteSwatch,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brand = LocalLaLunaBrandColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = brand.charredWood),
        border = BorderStroke(1.dp, brand.subtleOutline),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("palette_swatch_${swatch.hex.removePrefix("#")}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(swatch.color)
                    .border(1.dp, brand.warmIvory.copy(alpha = 0.25f), CircleShape)
            )
            Column {
                Text(
                    text = swatch.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = brand.warmIvory
                )
                Text(
                    text = swatch.hex,
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.amberSoft
                )
                Text(
                    text = swatch.role,
                    style = MaterialTheme.typography.bodySmall,
                    color = brand.latteMuted
                )
            }
        }
    }
}
