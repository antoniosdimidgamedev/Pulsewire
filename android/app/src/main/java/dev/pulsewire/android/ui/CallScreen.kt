package dev.pulsewire.android.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.pulsewire.android.PulsewireUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallScreen(
    state: PulsewireUiState,
    onBack: () -> Unit,
    onEndCall: () -> Unit,
) {
    val conversation = state.activeConversation

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = remember { SnackbarHostState() },
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            TopAppBar(
                title = {
                    androidx.compose.material3.Text(
                        text = if (state.callType == "video") "Video Call" else "Voice Call",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onEndCall) {
                        Icon(Icons.filled.CallEnd, contentDescription = "End call")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalAlignment = Alignment.Center,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(24.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    InitialsAvatar(
                        name = state.callPeer ?: conversation?.name ?: "Unknown",
                        size = 120,
                    )
                }

                Text(
                    text = state.callPeer ?: conversation?.name ?: "Unknown",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                )

                Text(
                    text = if (state.callType == "video") "Video call" else "Voice call",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(48.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp),
                ) {
                    Button(
                        onClick = { /* toggle mute */ },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.filled.Mic, contentDescription = "Mute")
                    }
                    Button(
                        onClick = { /* toggle camera */ },
                        enabled = state.callType == "video",
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.filled.Videocam, contentDescription = "Camera")
                    }
                    Button(
                        onClick = { onEndCall() },
                        modifier = Modifier.weight(1f),
                    ) {
                        androidx.compose.material3.Text(
                            text = "End call",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}
