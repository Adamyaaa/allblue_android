package com.allbluehealth.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allbluehealth.app.data.AppCopy
import com.allbluehealth.app.model.AppLanguage
import com.allbluehealth.app.ui.components.AllblueLogoMark
import com.allbluehealth.app.ui.motion.AllblueEaseOut
import com.allbluehealth.app.ui.motion.BreathingHalo
import com.allbluehealth.app.ui.motion.softIn
import com.allbluehealth.app.ui.theme.AllblueDisplayFamily
import com.allbluehealth.app.ui.theme.AllblueGround
import com.allbluehealth.app.ui.theme.AllblueInk
import com.allbluehealth.app.ui.theme.AllblueMuted
import com.allbluehealth.app.ui.theme.AllbluePastel
import com.allbluehealth.app.ui.theme.AllblueTheme
import com.allbluehealth.app.ui.theme.AllblueWash
import kotlinx.coroutines.delay

@Composable
fun AllblueSplashScreen(
    language: AppLanguage,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val copy = AppCopy.forLanguage(language)
    val scale = remember { Animatable(0.86f) }
    val rotation = remember { Animatable(-14f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(360, easing = AllblueEaseOut))
    }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, animationSpec = tween(560, easing = AllblueEaseOut))
    }
    LaunchedEffect(Unit) {
        rotation.animateTo(0f, animationSpec = tween(680, easing = AllblueEaseOut))
    }
    LaunchedEffect(Unit) {
        delay(1150L)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(AllblueWash, AllblueGround, AllblueGround)
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                BreathingHalo(color = AllbluePastel, size = 148.dp)
                Box(
                    modifier = Modifier.graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        rotationZ = rotation.value
                        this.alpha = alpha.value
                    }
                ) {
                    AllblueLogoMark(size = 112.dp)
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "allblue",
                fontFamily = AllblueDisplayFamily,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = AllblueInk,
                modifier = Modifier.softIn(index = 1, durationMillis = 460)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = copy.tagline,
                fontSize = 15.sp,
                color = AllblueMuted,
                modifier = Modifier.softIn(index = 2, durationMillis = 480)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AllblueSplashScreenPreview() {
    AllblueTheme {
        AllblueSplashScreen(
            language = AppLanguage.EN,
            onFinished = {}
        )
    }
}
