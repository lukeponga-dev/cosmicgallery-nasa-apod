package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.CosmosViewModel

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Apod : Screen("apod", "APOD", Icons.Default.Star)
    object Gallery : Screen("gallery", "Gallery", Icons.Default.PhotoLibrary)
    object AiGuide : Screen("ai", "AI Guide", Icons.Default.AutoAwesome)
    object Favorites : Screen("favorites", "Favorites", Icons.Default.Favorite)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: CosmosViewModel) {
    val items = listOf(
        Screen.Apod,
        Screen.Gallery,
        Screen.AiGuide,
        Screen.Favorites
    )
    var selectedScreen by remember { mutableStateOf<Screen>(Screen.Apod) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Cosmic Explorer",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("privacy_policy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "Privacy Policy",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                items.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = { Text(screen.title) },
                        selected = selectedScreen == screen,
                        onClick = { selectedScreen = screen }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedScreen) {
                Screen.Apod -> ApodTab(viewModel, onNavigateAi = { selectedScreen = Screen.AiGuide })
                Screen.Gallery -> GalleryTab(viewModel)
                Screen.AiGuide -> AiCosmosTab(viewModel)
                Screen.Favorites -> FavoritesTab(
                    viewModel = viewModel,
                    onNavigateGallery = { selectedScreen = Screen.Gallery },
                    onOpenPrivacyPolicy = { showPrivacyDialog = true }
                )
            }
        }
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(
            onDismissRequest = { showPrivacyDialog = false }
        )
    }
}

