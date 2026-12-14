package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.SavedPoster
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.LocalLaLunaBrandColors
import com.example.ui.theme.PlayfairDisplayFontFamily
import java.io.File

@Composable
fun GalleryScreen(
    posters: List<SavedPoster>,
    onPosterClick: (SavedPoster) -> Unit,
    onCreateFirstClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brand = LocalLaLunaBrandColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(brand.espressoDeep)
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.gallery_title),
            style = MaterialTheme.typography.headlineLarge.copy(
                fontFamily = PlayfairDisplayFontFamily
            ),
            color = brand.warmIvory
        )
        Text(
            text = stringResource(R.string.gallery_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = brand.latteMuted
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (posters.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 360.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, brand.amberGold.copy(alpha = 0.4f)),
                        colors = CardDefaults.cardColors(containerColor = brand.charredWood)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_reference_theme_1797192340598),
                            contentDescription = stringResource(R.string.brand_asset_theme_title),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(180.dp)
                                .aspectRatio(3f / 4f)
                        )
                    }
                    Text(
                        text = stringResource(R.string.gallery_empty_title),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = PlayfairDisplayFontFamily
                        ),
                        color = brand.warmIvory
                    )
                    Text(
                        text = stringResource(R.string.gallery_empty_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = brand.latteMuted,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onCreateFirstClick,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = brand.flameOrange,
                            contentColor = brand.warmIvory
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("gallery_empty_cta_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.gallery_empty_cta),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(posters, key = { it.id }) { poster ->
                    GalleryPosterCard(
                        poster = poster,
                        onClick = { onPosterClick(poster) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GalleryPosterCard(
    poster: SavedPoster,
    onClick: () -> Unit
) {
    val brand = LocalLaLunaBrandColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = brand.charredWood),
        border = BorderStroke(1.dp, brand.subtleOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("gallery_poster_card_${poster.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
        ) {
            AsyncImage(
                model = File(poster.imagePath),
                contentDescription = "${poster.scriptHeadline} ${poster.serifCategory}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                brand.espressoDeep.copy(alpha = 0.92f)
                            )
                        )
                    )
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = brand.espressoDeep.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Text(
                    text = poster.aspectRatio.ratioLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.amberSoft,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = poster.scriptHeadline,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = CaveatFontFamily
                    ),
                    color = brand.warmIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = poster.serifCategory,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = PlayfairDisplayFontFamily
                    ),
                    color = brand.amberSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
