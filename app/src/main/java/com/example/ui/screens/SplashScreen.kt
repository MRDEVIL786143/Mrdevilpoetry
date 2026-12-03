package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.MrMonogramLogo
import com.example.ui.theme.LiterarySerifFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SoftGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    onSplashComplete: () -> Unit
) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.84f) }
    val glowAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(1f, tween(durationMillis = 650, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(1f, tween(durationMillis = 750, easing = FastOutSlowInEasing))
        }
        launch {
            delay(150)
            glowAlpha.animateTo(1f, tween(durationMillis = 650, easing = FastOutSlowInEasing))
            glowAlpha.animateTo(0.45f, tween(durationMillis = 600, easing = FastOutSlowInEasing))
        }
        delay(550)
        launch {
            titleAlpha.animateTo(1f, tween(durationMillis = 550, easing = FastOutSlowInEasing))
        }
        delay(220)
        launch {
            taglineAlpha.animateTo(1f, tween(durationMillis = 500, easing = FastOutSlowInEasing))
        }
        delay(1250)
        onSplashComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            MrMonogramLogo(
                size = 118.dp,
                glowAlpha = glowAlpha.value,
                modifier = Modifier
                    .alpha(logoAlpha.value)
                    .scale(logoScale.value)
            )
            Spacer(modifier = Modifier.height(26.dp))
            Text(
                text = "MR DEVIL Poetry",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = LiterarySerifFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 30.sp,
                    letterSpacing = 1.2.sp
                ),
                color = Color(0xFFF5EFE6),
                modifier = Modifier.alpha(titleAlpha.value)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Words that stay.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = LiterarySerifFamily,
                    fontSize = 16.sp,
                    letterSpacing = 1.4.sp
                ),
                color = SoftGold,
                modifier = Modifier.alpha(taglineAlpha.value)
            )
        }
    }
}
