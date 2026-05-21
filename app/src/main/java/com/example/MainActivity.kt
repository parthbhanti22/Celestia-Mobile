package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.codex.TheoryCodexScreen
import com.example.physics.GravitySandboxScreen
import com.example.physics.SandboxViewModel
import com.example.relativity.RelativityScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ParchmentPaper
import com.example.ui.theme.SpaceAbyss
import com.example.ui.theme.SpaceObsidian
import com.example.ui.theme.StarBlue
import com.example.ui.theme.StarCyan
import com.example.ui.theme.StarGold
import com.example.ui.theme.GlassBorderSoft

enum class CelestiaScreen {
    SANDBOX,
    RELATIVITY,
    CODEX
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Set edge-to-edge layout mode for complete fullscreen visual simulations
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                var currentScreen by remember { mutableStateOf(CelestiaScreen.SANDBOX) }
                val sandboxViewModel: SandboxViewModel = viewModel()

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        CelestiaBottomNavigation(
                            currentScreen = currentScreen,
                            onScreenSelected = { currentScreen = it }
                        )
                    }
                ) { innerPadding ->
                    // High-performance smooth screen switching transitions
                    Crossfade(
                        targetState = currentScreen,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        label = "screen_crossfade"
                    ) { screen ->
                        when (screen) {
                            CelestiaScreen.SANDBOX -> {
                                GravitySandboxScreen(
                                    viewModel = sandboxViewModel,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            CelestiaScreen.RELATIVITY -> {
                                RelativityScreen(
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            CelestiaScreen.CODEX -> {
                                TheoryCodexScreen(
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CelestiaBottomNavigation(
    currentScreen: CelestiaScreen,
    onScreenSelected: (CelestiaScreen) -> Unit
) {
    // Adapt color scheme depending on the active screen: Codex is vintage parchment; others are deep space
    val isCodexActive = currentScreen == CelestiaScreen.CODEX
    val navBackground = if (isCodexActive) Color(0xFFEFECE3) else SpaceAbyss.copy(alpha = 0.85f)
    val dividerColor = if (isCodexActive) Color(0xFFC4C0B5) else GlassBorderSoft
    
    val selectedIconColor = if (isCodexActive) Color(0xFF8B1E1E) else StarCyan
    val selectedLabelColor = if (isCodexActive) Color(0xFF8B1E1E) else Color.White
    val unselectedIconColor = if (isCodexActive) Color(0x991E1C18) else Color.Gray
    val unselectedLabelColor = if (isCodexActive) Color(0x991E1C18) else Color.Gray

    NavigationBar(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawLine(
                    color = dividerColor,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .testTag("celestia_bottom_nav"),
        containerColor = navBackground,
        tonalElevation = 8.dp
    ) {
        // Tab 1: Gravity Sandbox
        NavigationBarItem(
            selected = currentScreen == CelestiaScreen.SANDBOX,
            onClick = { onScreenSelected(CelestiaScreen.SANDBOX) },
            icon = {
                Icon(
                    imageVector = Icons.Default.TrackChanges,
                    contentDescription = "Sandbox"
                )
            },
            label = {
                Text(
                    text = "Sandbox",
                    fontWeight = if (currentScreen == CelestiaScreen.SANDBOX) FontWeight.Bold else FontWeight.Normal,
                    fontFamily = if (isCodexActive) FontFamily.Serif else FontFamily.SansSerif
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = selectedIconColor,
                selectedTextColor = selectedLabelColor,
                unselectedIconColor = unselectedIconColor,
                unselectedTextColor = unselectedLabelColor,
                indicatorColor = if (isCodexActive) Color(0xFFF7F4EB) else SpaceObsidian
            ),
            modifier = Modifier.testTag("nav_sandbox_tab")
        )

        // Tab 2: Relativistic Dilation Clock
        NavigationBarItem(
            selected = currentScreen == CelestiaScreen.RELATIVITY,
            onClick = { onScreenSelected(CelestiaScreen.RELATIVITY) },
            icon = {
                Icon(
                    imageVector = Icons.Default.HourglassEmpty,
                    contentDescription = "Relativity"
                )
            },
            label = {
                Text(
                    text = "Relativity",
                    fontWeight = if (currentScreen == CelestiaScreen.RELATIVITY) FontWeight.Bold else FontWeight.Normal,
                    fontFamily = if (isCodexActive) FontFamily.Serif else FontFamily.SansSerif
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = selectedIconColor,
                selectedTextColor = selectedLabelColor,
                unselectedIconColor = unselectedIconColor,
                unselectedTextColor = unselectedLabelColor,
                indicatorColor = if (isCodexActive) Color(0xFFF7F4EB) else SpaceObsidian
            ),
            modifier = Modifier.testTag("nav_relativity_tab")
        )

        // Tab 3: The Theory Codex
        NavigationBarItem(
            selected = currentScreen == CelestiaScreen.CODEX,
            onClick = { onScreenSelected(CelestiaScreen.CODEX) },
            icon = {
                Icon(
                    imageVector = Icons.Default.AutoStories,
                    contentDescription = "Codex"
                )
            },
            label = {
                Text(
                    text = "Codex",
                    fontWeight = if (currentScreen == CelestiaScreen.CODEX) FontWeight.Bold else FontWeight.Normal,
                    fontFamily = if (isCodexActive) FontFamily.Serif else FontFamily.SansSerif
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = selectedIconColor,
                selectedTextColor = selectedLabelColor,
                unselectedIconColor = unselectedIconColor,
                unselectedTextColor = unselectedLabelColor,
                indicatorColor = if (isCodexActive) Color(0xFFF7F4EB) else SpaceObsidian
            ),
            modifier = Modifier.testTag("nav_codex_tab")
        )
    }
}
