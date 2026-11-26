package dev.pulsewire.android

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.pulsewire.android.ui.AboutScreen
import dev.pulsewire.android.ui.AuthScreen
import dev.pulsewire.android.ui.CallScreen
import dev.pulsewire.android.ui.ChatScreen
import dev.pulsewire.android.ui.ConversationsScreen
import dev.pulsewire.android.ui.LocationPickerScreen
import dev.pulsewire.android.ui.MembersScreen
import dev.pulsewire.android.ui.NewConversationKind
import dev.pulsewire.android.ui.NewConversationScreen
import dev.pulsewire.android.ui.ProfileScreen
import dev.pulsewire.android.ui.PulsewireTheme
import dev.pulsewire.android.ui.SearchScreen
import dev.pulsewire.android.ui.SettingsScreen

class MainActivity : ComponentActivity() {

    private val imagePicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { vm.handleSelectedMedia(uri, "image") }
    }

    private val videoPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { vm.handleSelectedMedia(uri, "video") }
    }

    private val locationPicker = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result: ActivityResult ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val data = result.data ?: return
            val latitude = data.getDoubleExtra("latitude", 0.0)
            val longitude = data.getDoubleExtra("longitude", 0.0)
            val locationName = data.getStringExtra("location_name")
            val conversationId = (vm.state.activeConversation?.id) ?: return
            vm.sendLocation(conversationId, latitude, longitude, locationName)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PulsewireTheme {
                PulsewireApp(
                    imagePickerLauncher = imagePicker,
                    videoPickerLauncher = videoPicker,
                    locationPickerLauncher = locationPicker,
                )
            }
        }
    }
}

@Composable
fun PulsewireApp(
    vm: PulsewireViewModel = viewModel(),
    imagePickerLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    videoPickerLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    locationPickerLauncher: androidx.activity.result.ActivityResultLauncher<ActivityResultContracts.StartActivityForResult.IntentRequest>,
) {
    val state = vm.state
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.notice) {
        val notice = state.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(notice)
        vm.consumeNotice()
    }

    BackHandler(enabled = vm.authenticated && vm.screen !is Screen.Conversations) {
        vm.goBack()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (!vm.authenticated) {
                AuthScreen(
                    state = state,
                    savedHandles = vm.savedHandles,
                    onSignIn = vm::signIn,
                    onRegister = vm::register,
                    onHandleSelected = { handle -> },
                    onRemoveSavedHandle = vm::removeSavedHandle,
                )
            } else {
                when (val screen = vm.screen) {
                    Screen.Conversations -> ConversationsScreen(
                        state = state,
                        onOpenConversation = vm::openConversation,
                        onNewConversation = { vm.navigate(Screen.NewConversation(NewConversationKind.Direct)) },
                        onNewGroup = { vm.navigate(Screen.NewConversation(NewConversationKind.Group)) },
                        onSearch = { vm.navigate(Screen.Search) },
                        onProfile = vm::openProfile,
                        onRefresh = vm::refreshConversations,
                        onSettings = vm::openSettings,
                    )
                    is Screen.Chat -> ChatScreen(
                        state = state,
                        onBack = vm::goBack,
                        onMembers = { vm.openMembers(screen.conversationId) },
                        onLoadOlder = vm::loadOlderMessages,
                        onSend = vm::sendMessage,
                        onEdit = vm::editMessage,
                        onDelete = vm::deleteMessage,
                        onSendMedia = { type ->
                            if (type == "image") {
                                imagePickerLauncher.launch("image/*")
                            } else {
                                videoPickerLauncher.launch("video/*")
                            }
                        },
                        onSendLocation = {
                            locationPickerLauncher.launch(
                                ActivityResultContracts.StartActivityForResult.IntentRequest(
                                    Intent(Intent.ACTION_PICK, android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI),
                                    null
                                )
                            )
                        },
                        onStartCall = { isVideo -> vm.startCall(screen.conversationId, isVideo) },
                    )
                    Screen.NewConversation -> NewConversationScreen(
                        state = state,
                        onBack = vm::goBack,
                        onSearchUsers = vm::searchUsers,
                        onCreate = vm::createConversation,
                        initialKind = screen.initialKind,
                    )
                    Screen.Members -> MembersScreen(
                        state = state,
                        conversationId = screen.conversationId,
                        onBack = vm::goBack,
                        onAddMember = { vm.addMember(screen.conversationId, it) },
                        onRemoveMember = { vm.removeMember(screen.conversationId, it) },
                        onLeave = { vm.leaveConversation(screen.conversationId) },
                    )
                    Screen.Profile -> ProfileScreen(
                        state = state,
                        onBack = vm::goBack,
                        onSave = vm::updateProfile,
                        onSignOut = vm::signOut,
                    )
                    Screen.Search -> SearchScreen(
                        state = state,
                        onBack = vm::goBack,
                        onSearch = vm::search,
                        onOpenConversation = vm::openConversation,
                    )
                    Screen.Settings -> SettingsScreen(
                        state = state,
                        onBack = vm::goBack,
                        onSaveServerUrl = vm::saveServerUrl,
                        onSignOut = vm::signOut,
                        onAbout = vm::openAbout,
                    )
                    Screen.About -> AboutScreen(
                        state = state,
                        onBack = vm::goBack,
                    )
                    is Screen.Call -> CallScreen(
                        state = state,
                        onBack = vm::goBack,
                        onEndCall = vm::endCall,
                    )
                }
            }
        }
    }
}
