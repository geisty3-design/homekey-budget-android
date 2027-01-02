package com.geist.homekey.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.geist.homekey.R
import com.geist.homekey.domain.CashTrendSparklineReport
import com.geist.homekey.domain.CleanPhotoDensityMode
import com.geist.homekey.domain.FlagshipV72Engine
import com.geist.homekey.domain.MonthlySpendPaceSparklineReport
import com.geist.homekey.domain.SparklinePoint
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.MintPositive
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.ui.theme.RoyalBlue
import com.geist.homekey.util.MlKitDocumentScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

// ============================================================================
// SUBTLE PIXEL 10 PRO XL LINEAR HAPTIC HELPERS
// ============================================================================

fun performPixelConfirmHaptic(view: View) {
    val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.CONFIRM
    } else {
        HapticFeedbackConstants.VIRTUAL_KEY
    }
    view.performHapticFeedback(code)
}

fun performPixelScrubTickHaptic(view: View) {
    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
}

// ============================================================================
// CLEAN EDITORIAL PHOTO RESOLVER & UNOBSTRUCTED SPLIT-FRAME PHOTO SURFACE
// ============================================================================

@DrawableRes
fun resolveEditorialPresetDrawable(spec: String): Int? {
    return when (spec.trim()) {
        "preset:modern_home" -> R.drawable.photo_hero_home
        "preset:colonial" -> R.drawable.photo_prop_colonial
        "preset:culdesac" -> R.drawable.photo_prop_modern
        "preset:living" -> R.drawable.photo_hero_living
        "preset:keys" -> R.drawable.photo_hero_keys
        "preset:desk" -> R.drawable.photo_hero_budget
        else -> null
    }
}

@Composable
fun EditorialPhotoSurface(
    photoSpec: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    highResolution: Boolean = true,
) {
    val presetRes = resolveEditorialPresetDrawable(photoSpec)
    if (presetRes != null) {
        Image(
            painter = painterResource(id = presetRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
        return
    }

    val context = LocalContext.current
    val maxTargetPx = if (highResolution) 1600 else 360
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = photoSpec, key2 = highResolution) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (photoSpec.isBlank() || photoSpec == FlagshipV72Engine.COVER_NONE) return@runCatching null
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                if (photoSpec.startsWith("content://") || photoSpec.startsWith("file://")) {
                    context.contentResolver.openInputStream(Uri.parse(photoSpec))?.use {
                        BitmapFactory.decodeStream(it, null, boundsOpts)
                    }
                } else {
                    val f = File(photoSpec)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath, boundsOpts)
                }
                val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
                var sample = 1
                while (maxSide > 0 && maxSide / (sample * 2) >= maxTargetPx) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = if (photoSpec.startsWith("content://") || photoSpec.startsWith("file://")) {
                    context.contentResolver.openInputStream(Uri.parse(photoSpec))?.use {
                        BitmapFactory.decodeStream(it, null, decodeOpts)
                    }
                } else {
                    val f = File(photoSpec)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath, decodeOpts) else null
                }
                bmp?.asImageBitmap()
            }.getOrNull()
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.photo_hero_home),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    }
}

/**
 * Airbnb / Zillow / Apple Wallet Split-Frame Photo Banking Card:
 * - Top: Crisp, unobstructed edge-to-edge photo (zero text paragraphs overlaid on dark scrims!).
 * - Bottom: Pure white / midnight-slate banking card body with clean typography & tabular figures.
 * - Automatically collapses to a clean numbers-only AiryBankingCard when Ultra-Minimal mode is active.
 */
@Composable
fun SplitFramePhotoBankingCard(
    photoSpec: String,
    showPhotoFrame: Boolean,
    photoHeight: Dp = 178.dp,
    onPhotoTap: (() -> Unit)? = null,
    topStartPill: (@Composable () -> Unit)? = null,
    topEndPill: (@Composable () -> Unit)? = null,
    bottomStartBadge: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    contentPadding: Dp = 20.dp,
    verticalSpacing: Dp = 14.dp,
    bodyContent: @Composable ColumnScope.() -> Unit,
) {
    val hasVisiblePhoto = showPhotoFrame &&
        photoSpec.isNotBlank() &&
        photoSpec != FlagshipV72Engine.COVER_NONE

    val shape = RoundedCornerShape(22.dp)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (hasVisiblePhoto) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(photoHeight)
                        .let { base ->
                            if (onPhotoTap != null) base.clickable(onClick = onPhotoTap) else base
                        },
                ) {
                    EditorialPhotoSurface(
                        photoSpec = photoSpec,
                        contentDescription = "Cover photo",
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (topStartPill != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                        ) {
                            topStartPill()
                        }
                    }
                    if (topEndPill != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                        ) {
                            topEndPill()
                        }
                    }
                    if (bottomStartBadge != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp),
                        ) {
                            bottomStartBadge()
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(verticalSpacing),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = bodyContent,
            )
        }
    }
}

@Composable
fun FloatingGlassPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        color = Color(0xFF0F172A).copy(alpha = 0.68f),
        shape = CircleShape,
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.24f)),
        modifier = if (onClick != null) {
            Modifier
                .clip(CircleShape)
                .clickable(onClick = onClick)
        } else {
            Modifier
        },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

// ============================================================================
// CUSTOM PIXEL GALLERY + ARCHITECTURAL PRESET COVER PHOTO PICKER SHEET
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CleanCoverPhotoPickerSheet(
    sheetTitle: String,
    currentPhotoSpec: String,
    allowHidePhoto: Boolean = true,
    onSelectPhotoSpec: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = MlKitDocumentScanner.persistMediaCopy(
                    context = context,
                    sourceUri = uri,
                    prefix = "cover",
                    maxDimensionPx = 1600,
                )
                if (!savedPath.isNullOrBlank()) {
                    performPixelConfirmHaptic(view)
                    onSelectPhotoSpec(savedPath)
                    onDismiss()
                }
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                text = sheetTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = "Pick your own dream house or inspiration photo from your Pixel gallery, or select a clean cover frame.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = { galleryLauncher.launch("image/*") },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Choose From Photos", fontWeight = FontWeight.Bold)
                }
                if (allowHidePhoto) {
                    FilledTonalButton(
                        onClick = {
                            performPixelConfirmHaptic(view)
                            onSelectPhotoSpec(FlagshipV72Engine.COVER_NONE)
                            onDismiss()
                        },
                    ) {
                        Icon(Icons.Outlined.HideImage, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Minimal")
                    }
                }
            }

            Text(
                text = "CLEAN ARCHITECTURAL COVERS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 2,
                modifier = Modifier.fillMaxWidth(),
            ) {
                FlagshipV72Engine.EDITORIAL_PRESETS.forEach { preset ->
                    val isSelected = currentPhotoSpec == preset.key
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) RoyalBlue else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                performPixelConfirmHaptic(view)
                                onSelectPhotoSpec(preset.key)
                                onDismiss()
                            },
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(88.dp),
                            ) {
                                EditorialPhotoSurface(
                                    photoSpec = preset.key,
                                    contentDescription = preset.title,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                if (isSelected) {
                                    Surface(
                                        color = RoyalBlue,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier
                                                .padding(3.dp)
                                                .size(14.dp),
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = preset.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}

// ============================================================================
// ZILLOW / AIRBNB SWIPEABLE SAVED PA LISTING PHOTO HEADER & CAROUSEL
// ============================================================================

@Composable
fun SwipeableListingPhotoCarousel(
    photoSpecs: List<String>,
    priceLabel: String,
    gradeBadgeText: String? = null,
    gradeBadgeColor: Color = MintPositive,
    height: Dp = 182.dp,
    onAddPhotoClick: (() -> Unit)? = null,
    onPhotoTap: ((String) -> Unit)? = null,
    topEndActions: (@Composable () -> Unit)? = null,
) {
    val effectivePhotos = remember(photoSpecs) {
        photoSpecs.ifEmpty { listOf("preset:colonial") }
    }
    val pagerState = rememberPagerState(pageCount = { effectivePhotos.size })

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val spec = effectivePhotos[page]
            EditorialPhotoSurface(
                photoSpec = spec,
                contentDescription = "Listing photo ${page + 1}",
                modifier = Modifier
                    .fillMaxSize()
                    .let { m ->
                        if (onPhotoTap != null) m.clickable { onPhotoTap(spec) } else m
                    },
            )
        }

        // Top-left grade + add-photo floating pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
        ) {
            if (!gradeBadgeText.isNullOrBlank()) {
                Surface(
                    color = gradeBadgeColor,
                    shape = CircleShape,
                ) {
                    Text(
                        text = gradeBadgeText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
            if (onAddPhotoClick != null) {
                FloatingGlassPill(
                    text = if (photoSpecs.isEmpty()) "+ Photo" else "${effectivePhotos.size} Photos · +",
                    icon = Icons.Outlined.AddAPhoto,
                    onClick = onAddPhotoClick,
                )
            }
        }

        // Top-right optional edit/delete buttons
        if (topEndActions != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
            ) {
                topEndActions()
            }
        }

        // Bottom-left crisp Zillow/Airbnb floating price badge (zero muddy text paragraph!)
        Surface(
            color = Color(0xFF0F172A).copy(alpha = 0.80f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.24f)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
        ) {
            Text(
                text = priceLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }

        // Bottom-right swipe indicator dots when 2+ photos exist
        if (effectivePhotos.size > 1) {
            Surface(
                color = Color(0xFF0F172A).copy(alpha = 0.64f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                ) {
                    repeat(effectivePhotos.size.coerceAtMost(7)) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .size(if (active) 7.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) Color.White else Color.White.copy(alpha = 0.45f)
                                ),
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// INLINE CHECKBOOK PHOTO THUMBNAIL & FULL-SCREEN PINCH-TO-ZOOM LIGHTBOX
// ============================================================================

@Composable
fun InlineCheckbookPhotoThumbnail(
    photoSpec: String,
    contentDescription: String,
    size: Dp = 44.dp,
    onClick: () -> Unit,
) {
    val view = LocalView.current
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable {
                performPixelConfirmHaptic(view)
                onClick()
            },
    ) {
        EditorialPhotoSurface(
            photoSpec = photoSpec,
            contentDescription = contentDescription,
            highResolution = false,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(2.dp)
                .size(15.dp)
                .clip(CircleShape)
                .background(Color(0xFF0F172A).copy(alpha = 0.72f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.ZoomIn,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(10.dp),
            )
        }
    }
}

@Composable
fun PinchToZoomPhotoLightboxDialog(
    photoSpec: String,
    title: String,
    subtitle: String = "",
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF060911).copy(alpha = 0.96f)),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(photoSpec) {
                        detectTapGestures(
                            onDoubleTap = {
                                performPixelConfirmHaptic(view)
                                if (scale > 1.25f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 2.4f
                                }
                            }
                        )
                    }
                    .pointerInput(photoSpec) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4.5f)
                            scale = newScale
                            if (newScale <= 1.02f) {
                                offsetX = 0f
                                offsetY = 0f
                            } else {
                                offsetX += pan.x
                                offsetY += pan.y
                            }
                        }
                    },
            ) {
                EditorialPhotoSurface(
                    photoSpec = photoSpec,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    highResolution = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offsetX
                            translationY = offsetY
                        },
                )
            }

            // Clean top bar with title, subtitle & close button
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 18.dp, vertical = 20.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = CircleShape,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                        )
                    }
                }
            }

            // Subtle bottom hint pill
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp),
            ) {
                FloatingGlassPill(
                    text = if (scale > 1.1f) "Double-tap to reset zoom" else "Pinch or double-tap to zoom",
                    onClick = {
                        scale = 1f
                        offsetX = 0f
                        offsetY = 0f
                    },
                )
            }
        }
    }
}

// ============================================================================
// SILKY 120HZ INTERACTIVE TOUCH SPARKLINES (OVERVIEW & BUDGET TABS)
// ============================================================================

@Composable
fun OverviewCashTrendSparklineSection(
    report: CashTrendSparklineReport,
    privacyBlur: Boolean,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    var scrubbedIndex by remember(report.points.size) { mutableStateOf<Int?>(null) }

    val activePoint: SparklinePoint? = scrubbedIndex?.let { report.points.getOrNull(it) }
    val lineColor = if (report.net30dChangeDollars >= -1.0) RoyalBlue else CoralWarn

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = if (activePoint != null) {
                    "${activePoint.shortLabel} · ${MoneyFormat.maskableWhole(activePoint.primaryDollars, privacyBlur)}"
                } else {
                    report.summaryLabel
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (activePoint != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (activePoint != null) FontWeight.Bold else FontWeight.Medium,
            )
            if (activePoint != null && kotlin.math.abs(activePoint.deltaDollars) >= 0.5) {
                val sign = if (activePoint.deltaDollars >= 0.0) "+" else "-"
                Text(
                    text = "$sign${MoneyFormat.maskableWhole(kotlin.math.abs(activePoint.deltaDollars), privacyBlur)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (activePoint.deltaDollars >= 0.0) MintPositive else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = "30d trend",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        InteractiveSmoothSparklineCanvas(
            points = report.points,
            activeCutoffIndex = report.points.lastIndex,
            scrubbedIndex = scrubbedIndex,
            lineColor = lineColor,
            showBenchmarkLine = false,
            height = 72.dp,
            onScrubIndexChanged = { newIdx ->
                if (newIdx != null && newIdx != scrubbedIndex) {
                    performPixelScrubTickHaptic(view)
                }
                scrubbedIndex = newIdx
            },
        )
    }
}

@Composable
fun BudgetSpendPaceSparklineSection(
    report: MonthlySpendPaceSparklineReport,
    privacyBlur: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    var scrubbedIndex by remember(report.monthKey, report.points.size) { mutableStateOf<Int?>(null) }

    val activeIdx = (report.activeDayOfMonth - 1).coerceIn(0, (report.points.size - 1).coerceAtLeast(0))
    val inspectedPoint = scrubbedIndex?.let { report.points.getOrNull(it) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            val leftText = if (inspectedPoint != null) {
                val spentTxt = MoneyFormat.maskableWhole(inspectedPoint.primaryDollars, privacyBlur)
                val bench = inspectedPoint.benchmarkDollars
                if (bench != null) {
                    "${inspectedPoint.shortLabel}: $spentTxt spent (pace ${MoneyFormat.maskableWhole(bench, privacyBlur)})"
                } else {
                    "${inspectedPoint.shortLabel}: $spentTxt spent"
                }
            } else {
                report.paceStatusLabel
            }
            Text(
                text = leftText,
                style = MaterialTheme.typography.labelMedium,
                color = if (inspectedPoint != null) {
                    MaterialTheme.colorScheme.primary
                } else if (report.isUnderOrOnPace) {
                    MintPositive
                } else {
                    CoralWarn
                },
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Touch to scrub",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        InteractiveSmoothSparklineCanvas(
            points = report.points,
            activeCutoffIndex = activeIdx,
            scrubbedIndex = scrubbedIndex,
            lineColor = accentColor,
            showBenchmarkLine = report.hasBudgetTarget,
            height = 78.dp,
            onScrubIndexChanged = { newIdx ->
                val clampedIdx = newIdx?.coerceIn(0, activeIdx)
                if (clampedIdx != null && clampedIdx != scrubbedIndex) {
                    performPixelScrubTickHaptic(view)
                }
                scrubbedIndex = clampedIdx
            },
        )
    }
}

@Composable
fun InteractiveSmoothSparklineCanvas(
    points: List<SparklinePoint>,
    activeCutoffIndex: Int,
    scrubbedIndex: Int?,
    lineColor: Color,
    showBenchmarkLine: Boolean,
    height: Dp = 74.dp,
    onScrubIndexChanged: (Int?) -> Unit,
) {
    if (points.size < 2) return

    val benchmarkColor = MaterialTheme.colorScheme.outline
    val dotSurfaceColor = MaterialTheme.colorScheme.surfaceContainerLow

    val revealProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "sparklineReveal",
    )

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(points.size, activeCutoffIndex) {
                detectTapGestures(
                    onPress = { pos ->
                        val frac = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val idx = (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                        onScrubIndexChanged(idx)
                        tryAwaitRelease()
                        onScrubIndexChanged(null)
                    }
                )
            }
            .pointerInput(points.size, activeCutoffIndex) {
                detectHorizontalDragGestures(
                    onDragStart = { pos ->
                        val frac = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val idx = (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                        onScrubIndexChanged(idx)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val idx = (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                        onScrubIndexChanged(idx)
                    },
                    onDragEnd = { onScrubIndexChanged(null) },
                    onDragCancel = { onScrubIndexChanged(null) },
                )
            },
    ) {
        val w = size.width
        val h = size.height
        val padTop = 8.dp.toPx()
        val padBottom = 6.dp.toPx()
        val usableH = (h - padTop - padBottom).coerceAtLeast(10f)

        val allValues = buildList {
            points.take(activeCutoffIndex + 1).forEach { add(it.primaryDollars) }
            if (showBenchmarkLine) {
                points.forEach { pt -> pt.benchmarkDollars?.let { add(it) } }
            }
        }
        val rawMin = allValues.minOrNull() ?: 0.0
        val rawMax = allValues.maxOrNull() ?: 1.0
        val span = (rawMax - rawMin).let { if (it < 1.0) 1.0 else it }

        fun xFor(idx: Int): Float =
            (idx.toFloat() / (points.size - 1).toFloat()) * w

        fun yFor(value: Double): Float {
            val norm = ((value - rawMin) / span).toFloat().coerceIn(0f, 1f)
            return padTop + usableH * (1f - norm * revealProgress)
        }

        // 1. Optional dashed linear target-pace guideline (Budget tab)
        if (showBenchmarkLine) {
            val firstBench = points.first().benchmarkDollars
            val lastBench = points.last().benchmarkDollars
            if (firstBench != null && lastBench != null) {
                drawLine(
                    color = benchmarkColor.copy(alpha = 0.55f),
                    start = Offset(xFor(0), yFor(firstBench)),
                    end = Offset(xFor(points.lastIndex), yFor(lastBench)),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                )
            }
        }

        // 2. Smooth cubic Bezier curve through real active points
        val lastActive = activeCutoffIndex.coerceIn(0, points.lastIndex)
        val coords = (0..lastActive).map { idx ->
            Offset(xFor(idx), yFor(points[idx].primaryDollars))
        }

        if (coords.size >= 2) {
            val strokePath = Path().apply {
                moveTo(coords[0].x, coords[0].y)
                for (i in 0 until coords.lastIndex) {
                    val p0 = coords[i]
                    val p1 = coords[i + 1]
                    val midX = (p0.x + p1.x) * 0.5f
                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
            }

            val fillPath = Path().apply {
                addPath(strokePath)
                lineTo(coords.last().x, h)
                lineTo(coords.first().x, h)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.22f),
                        lineColor.copy(alpha = 0.0f),
                    ),
                    startY = padTop,
                    endY = h,
                ),
            )

            drawPath(
                path = strokePath,
                color = lineColor,
                style = Stroke(
                    width = 2.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )

            // 3. Highlight active/scrubbed point indicator
            val markerIdx = (scrubbedIndex ?: lastActive).coerceIn(0, coords.lastIndex)
            val marker = coords[markerIdx]

            if (scrubbedIndex != null) {
                drawLine(
                    color = lineColor.copy(alpha = 0.40f),
                    start = Offset(marker.x, 0f),
                    end = Offset(marker.x, h),
                    strokeWidth = 1.2.dp.toPx(),
                )
            }

            drawCircle(
                color = lineColor,
                radius = 5.5.dp.toPx(),
                center = marker,
            )
            drawCircle(
                color = dotSurfaceColor,
                radius = 2.5.dp.toPx(),
                center = marker,
            )
        }
    }
}

// ============================================================================
// CLEAN PHOTO DENSITY TOGGLE CARD (FOR SETTINGS & OPTIONAL HEADER ACCESS)
// ============================================================================

@Composable
fun CleanPhotoDensitySettingCard(
    currentMode: CleanPhotoDensityMode,
    onSelectMode: (CleanPhotoDensityMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    AiryBankingCard(modifier = modifier, contentPadding = 16.dp, verticalSpacing = 10.dp) {
        Text(
            text = "Visual Style & Clean Photos",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Switch between clean split-frame photos (Dream Home, saved PA listings & major goals) and compact numbers-only cards.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CleanSegmentedBar(
            options = listOf(
                CleanPhotoDensityMode.PHOTO_ACCENTED.storageKey to "Clean Photos",
                CleanPhotoDensityMode.ULTRA_MINIMAL.storageKey to "Ultra-Minimal",
            ),
            selectedKey = currentMode.storageKey,
            onSelect = { key ->
                performPixelConfirmHaptic(view)
                val next = FlagshipV72Engine.parseDensityMode(key)
                onSelectMode(next)
            },
        )
    }
}
