package br.com.fpagency.fptube.ui.morphic.update

import android.content.Intent
import androidx.core.net.toUri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fpagency.fptube.core.ui.R as UiR
import br.com.fpagency.fptube.engine.AppUpdateChecker
import br.com.fpagency.fptube.morphic.haptics.MorphicHapticKind
import br.com.fpagency.fptube.morphic.interaction.morphicTouch
import br.com.fpagency.fptube.morphic.theme.MorphicTheme
import br.com.fpagency.fptube.morphic.tokens.MorphicBrandPalette

@Composable
fun MorphicForceUpdateScreen(
    updateUrl: String,
    onExitApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = MorphicTheme.colors
    val motion = MorphicTheme.motion
    val haptics = MorphicTheme.haptics

    BackHandler(enabled = true, onBack = onExitApp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        if (!palette.isHighContrast) {
            val warmGlowAlpha = if (palette.isDark) 0.14f else 0.16f
            val coolGlowAlpha = if (palette.isDark) 0.22f else 0.24f
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.42f)
                    .align(Alignment.TopCenter)
                    .drawWithCache {
                        val warmBrush = Brush.radialGradient(
                            colors = listOf(
                                MorphicBrandPalette.BrandSolarStart.copy(alpha = warmGlowAlpha),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.12f, size.height * 0.18f),
                            radius = size.width * 0.85f
                        )
                        val coolBrush = Brush.radialGradient(
                            colors = listOf(
                                MorphicBrandPalette.SecondaryCyan.copy(alpha = coolGlowAlpha),
                                palette.primary.copy(alpha = coolGlowAlpha * 0.45f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.90f, size.height * 0.12f),
                            radius = size.width * 0.92f
                        )
                        onDrawBehind {
                            drawRect(brush = warmBrush)
                            drawRect(brush = coolBrush)
                        }
                    }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 420.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(palette.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SystemUpdate,
                            contentDescription = stringResource(UiR.string.force_update_icon_desc),
                            tint = if (palette.isDark) palette.onPrimaryContainer else palette.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(26.dp))

                    Text(
                        text = stringResource(UiR.string.force_update_title),
                        style = MorphicTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = stringResource(UiR.string.force_update_message),
                        style = MorphicTheme.typography.bodyLarge,
                        color = palette.onSurfaceMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = {
                        haptics?.perform(MorphicHapticKind.CONFIRM)
                        val safeUrl = AppUpdateChecker.sanitizeUpdateUrl(updateUrl)
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, safeUrl.toUri()).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp
                    ),
                    modifier = Modifier
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .morphicTouch(
                            enabled = true,
                            pressScale = MorphicTheme.interaction.pressScale,
                            illuminationColor = Color.White,
                            reduceMotion = motion.effectiveReduceMotion
                        )
                ) {
                    Text(
                        text = stringResource(UiR.string.force_update_action),
                        style = MorphicTheme.typography.labelLarge.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
