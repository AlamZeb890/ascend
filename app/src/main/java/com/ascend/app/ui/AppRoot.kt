package com.ascend.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.app.ui.components.AscendLogo
import com.ascend.app.ui.components.AuroraBackground
import com.ascend.app.ui.components.GradientText
import com.ascend.app.ui.components.NeonButton
import com.ascend.app.ui.components.NeonField
import com.ascend.app.ui.components.pressable
import com.ascend.app.ui.screens.GrowthScreen
import com.ascend.app.ui.screens.HabitsScreen
import com.ascend.app.ui.screens.HealthScreen
import com.ascend.app.ui.screens.LearnScreen
import com.ascend.app.ui.screens.TodayScreen
import com.ascend.app.ui.theme.Neo

enum class Tab(val label: String, val icon: ImageVector, val color: Color) {
    TODAY("Today", Icons.Filled.Home, Neo.Cyan),
    LEARN("Learn", Icons.Filled.Create, Neo.Violet),
    HEALTH("Health", Icons.Filled.Favorite, Neo.Magenta),
    HABITS("Habits", Icons.Filled.CheckCircle, Neo.Lime),
    GROWTH("Ascend", Icons.Filled.Star, Neo.Amber),
}

@Composable
fun AppRoot(vm: AppViewModel) {
    val data by vm.data.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }

    AuroraBackground {
        AnimatedContent(
            targetState = data.onboarded,
            transitionSpec = { fadeIn(tween(700)) togetherWith fadeOut(tween(300)) },
            label = "onboarding",
        ) { onboarded ->
            if (!onboarded) {
                IntroScreen { name, why ->
                    vm.update { d -> d.copy(userName = name, why = why.ifBlank { d.why }, onboarded = true) }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f)) {
                        AnimatedContent(
                            targetState = tab,
                            transitionSpec = {
                                (fadeIn(tween(380)) +
                                    slideInVertically(tween(380)) { it / 14 } +
                                    scaleIn(tween(380), initialScale = 0.97f)) togetherWith fadeOut(tween(160))
                            },
                            label = "tabs",
                        ) { t ->
                            when (t) {
                                Tab.TODAY -> TodayScreen(vm) { tab = it }
                                Tab.LEARN -> LearnScreen(vm)
                                Tab.HEALTH -> HealthScreen(vm)
                                Tab.HABITS -> HabitsScreen(vm)
                                Tab.GROWTH -> GrowthScreen(vm)
                            }
                        }
                    }
                    BottomBar(tab) { tab = it }
                }
            }
        }
    }
}

@Composable
private fun BottomBar(current: Tab, onSelect: (Tab) -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        Modifier
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xE60B0F24))
            .border(1.dp, Brush.horizontalGradient(listOf(Neo.Cyan.copy(alpha = 0.35f), Neo.Magenta.copy(alpha = 0.35f))), shape)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Tab.entries.forEach { t ->
            val sel = t == current
            val tint by animateColorAsState(if (sel) t.color else Neo.Dim, label = "tint")
            val sc by animateFloatAsState(if (sel) 1.18f else 1f, spring(dampingRatio = 0.4f, stiffness = 500f), label = "scale")
            val glow by animateFloatAsState(if (sel) 1f else 0f, tween(400), label = "glow")
            Column(
                Modifier.weight(1f).pressable { onSelect(t) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .drawBehind {
                            drawCircle(
                                Brush.radialGradient(listOf(t.color.copy(alpha = 0.4f * glow), Color.Transparent)),
                                radius = size.minDimension / 1.3f,
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        t.icon, t.label, tint = tint,
                        modifier = Modifier.size(22.dp).graphicsLayer { scaleX = sc; scaleY = sc },
                    )
                }
                Text(t.label, color = tint, fontSize = 10.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun IntroScreen(onDone: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var why by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(Modifier.height(48.dp))
        AnimatedVisibility(visible, enter = fadeIn(tween(1000)) + scaleIn(tween(1000), initialScale = 0.5f)) {
            AscendLogo(diameter = 150.dp)
        }
        Spacer(Modifier.height(20.dp))
        AnimatedVisibility(visible, enter = fadeIn(tween(900, delayMillis = 300))) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                GradientText("ASCEND", 46.sp, spacing = 10.sp)
                Text("Your life, leveled up.", color = Neo.Dim, fontSize = 15.sp, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(40.dp))
        AnimatedVisibility(
            visible,
            enter = fadeIn(tween(900, delayMillis = 700)) + slideInVertically(tween(900, delayMillis = 700)) { it / 3 },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                NeonField(name, { name = it }, "What should I call you?")
                NeonField(why, { why = it }, "Your why — e.g. Become the strongest version of me", singleLine = false)
                Spacer(Modifier.height(6.dp))
                NeonButton("LAUNCH  ➜", Modifier.fillMaxWidth(), enabled = name.isNotBlank()) {
                    onDone(name.trim(), why.trim())
                }
            }
        }
    }
}
