package com.safechrome.browser.presentation.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            item {
                ListItem(
                    headlineContent = { Text("Security") },
                    supportingContent = { Text("Configure security settings") },
                    leadingContent = {
                        Icon(Icons.Default.Security, "Security")
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }

            item {
                Divider()
            }

            item {
                ListItem(
                    headlineContent = { Text("Force HTTPS") },
                    supportingContent = { Text("Automatically upgrade HTTP to HTTPS") },
                    trailingContent = {
                        Switch(
                            checked = uiState.forceHttps,
                            onCheckedChange = { viewModel.setForceHttps(it) }
                        )
                    }
                )
            }

            item {
                ListItem(
                    headlineContent = { Text("Block Ads") },
                    supportingContent = { Text("Block common advertising networks") },
                    trailingContent = {
                        Switch(
                            checked = uiState.blockAds,
                            onCheckedChange = { viewModel.setBlockAds(it) }
                        )
                    }
                )
            }

            item {
                ListItem(
                    headlineContent = { Text("Block Trackers") },
                    supportingContent = { Text("Block tracking scripts") },
                    trailingContent = {
                        Switch(
                            checked = uiState.blockTrackers,
                            onCheckedChange = { viewModel.setBlockTrackers(it) }
                        )
                    }
                )
            }

            item {
                ListItem(
                    headlineContent = { Text("Block Malicious Sites") },
                    supportingContent = { Text("Protect against known malicious websites") },
                    trailingContent = {
                        Switch(
                            checked = uiState.blockMalicious,
                            onCheckedChange = { viewModel.setBlockMalicious(it) }
                        )
                    }
                )
            }

            item {
                Divider(modifier = Modifier.padding(vertical = 8.dp))
            }

            item {
                ListItem(
                    headlineContent = { Text("Privacy") },
                    supportingContent = { Text("Configure privacy settings") },
                    leadingContent = {
                        Icon(Icons.Default.PrivacyTip, "Privacy")
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }

            item {
                Divider()
            }

            item {
                ListItem(
                    headlineContent = { Text("Private Browsing") },
                    supportingContent = { Text("Don't save browsing history") },
                    trailingContent = {
                        Switch(
                            checked = uiState.privateBrowsing,
                            onCheckedChange = { viewModel.setPrivateBrowsing(it) }
                        )
                    }
                )
            }

            item {
                ListItem(
                    headlineContent = { Text("Clear Browsing Data") },
                    supportingContent = { Text("Clear history, cookies, and cache") },
                    leadingContent = {
                        Icon(Icons.Default.Delete, "Clear")
                    },
                    modifier = Modifier.clickable { viewModel.clearBrowsingData() }
                )
            }

            item {
                Divider(modifier = Modifier.padding(vertical = 8.dp))
            }

            item {
                ListItem(
                    headlineContent = { Text("Data Management") },
                    supportingContent = { Text("Manage saved data") },
                    leadingContent = {
                        Icon(Icons.Default.Storage, "Storage")
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }

            item {
                Divider()
            }

            item {
                ListItem(
                    headlineContent = { Text("Clear History") },
                    supportingContent = { Text("Remove all browsing history") },
                    leadingContent = {
                        Icon(Icons.Default.History, "History")
                    },
                    modifier = Modifier.clickable { viewModel.clearHistory() }
                )
            }

            item {
                ListItem(
                    headlineContent = { Text("Clear Bookmarks") },
                    supportingContent = { Text("Remove all saved bookmarks") },
                    leadingContent = {
                        Icon(Icons.Default.Bookmark, "Bookmarks")
                    },
                    modifier = Modifier.clickable { viewModel.clearBookmarks() }
                )
            }

            item {
                ListItem(
                    headlineContent = { Text("Clear Downloads") },
                    supportingContent = { Text("Remove download history") },
                    leadingContent = {
                        Icon(Icons.Default.Download, "Downloads")
                    },
                    modifier = Modifier.clickable { viewModel.clearDownloads() }
                )
            }

            item {
                Divider(modifier = Modifier.padding(vertical = 8.dp))
            }

            item {
                ListItem(
                    headlineContent = { Text("About") },
                    supportingContent = { Text("SafeBrowser v1.0.0") },
                    leadingContent = {
                        Icon(Icons.Default.Info, "About")
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}
