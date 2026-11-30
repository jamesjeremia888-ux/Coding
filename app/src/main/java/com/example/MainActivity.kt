package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.Intention
import com.example.data.RitualRepository
import com.example.data.UiState
import com.example.data.attemptAutoSignIn
import com.example.data.signOut
import com.example.ui.RitualViewModel
import com.example.ui.dialogs.IntentionEditorSheet
import com.example.ui.screens.ArchiveScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.RitualScreen
import com.example.ui.screens.VortexScreen
import com.example.ui.theme.Code369Theme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_RITUAL = "ritual"
const val ROUTE_VORTEX = "vortex"
const val ROUTE_ARCHIVE = "archive"

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Code369Theme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: user.email?.substringBefore("@") ?: "Seeker"
        key(uid) {
            SanctuaryShell(
                currentUserId = uid,
                displayName = displayName,
                userEmail = user.email,
                onSignOut = {
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}

@Composable
fun SanctuaryShell(
    currentUserId: String,
    displayName: String,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    val viewModel: RitualViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                RitualViewModel(
                    repository = RitualRepository(db),
                    currentUserId = currentUserId,
                    displayName = displayName
                )
            }
        }
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val selectedPhase by viewModel.selectedPhase.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val cycleCompletedBanner by viewModel.cycleCompletedBanner.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }

    var showEditorSheet by remember { mutableStateOf(false) }
    var editingIntention by remember { mutableStateOf<Intention?>(null) }
    var prefillIntentionTitle by remember { mutableStateOf("") }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val destinations = remember {
        listOf(
            NavDestinationItem(
                route = ROUTE_RITUAL,
                labelRes = R.string.nav_ritual,
                selectedIcon = Icons.Rounded.AutoAwesome,
                unselectedIcon = Icons.Outlined.AutoAwesome,
                testTag = "nav_ritual"
            ),
            NavDestinationItem(
                route = ROUTE_VORTEX,
                labelRes = R.string.nav_vortex,
                selectedIcon = Icons.Rounded.Hub,
                unselectedIcon = Icons.Outlined.Hub,
                testTag = "nav_vortex"
            ),
            NavDestinationItem(
                route = ROUTE_ARCHIVE,
                labelRes = R.string.nav_archive,
                selectedIcon = Icons.Rounded.History,
                unselectedIcon = Icons.Outlined.History,
                testTag = "nav_archive"
            )
        )
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        destinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val state = dashboardState) {
                        is UiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(40.dp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.widthIn(max = 420.dp)
                                ) {
                                    Text(
                                        text = "Unable to sync your sanctuary",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
                                    )
                                    Button(onClick = onSignOut) {
                                        Text("Switch Account")
                                    }
                                }
                            }
                        }

                        is UiState.Success -> {
                            val dashboard = state.data
                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_RITUAL,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(ROUTE_RITUAL) {
                                    RitualScreen(
                                        dashboard = dashboard,
                                        selectedPhase = selectedPhase,
                                        isMutating = isMutating,
                                        cycleCompletedBanner = cycleCompletedBanner,
                                        onDismissCycleBanner = viewModel::dismissCycleBanner,
                                        onSelectPhase = viewModel::selectPhase,
                                        onRecordRepetition = viewModel::recordRepetition,
                                        onSaveReflection = viewModel::saveReflectionNote,
                                        onActivateIntention = viewModel::activateIntention,
                                        onOpenNewIntention = {
                                            editingIntention = null
                                            prefillIntentionTitle = ""
                                            showEditorSheet = true
                                        },
                                        onOpenEditIntention = { intention ->
                                            editingIntention = intention
                                            prefillIntentionTitle = ""
                                            showEditorSheet = true
                                        },
                                        onQuickCreateTemplate = { title, category, days ->
                                            viewModel.createIntention(title, category, days, makeActive = true)
                                        }
                                    )
                                }

                                composable(ROUTE_VORTEX) {
                                    VortexScreen(
                                        onAnchorPhraseAsIntention = { phrase ->
                                            editingIntention = null
                                            prefillIntentionTitle = phrase
                                            showEditorSheet = true
                                        }
                                    )
                                }

                                composable(ROUTE_ARCHIVE) {
                                    ArchiveScreen(
                                        dashboard = dashboard,
                                        userEmail = userEmail,
                                        onToggleStrictTyping = viewModel::toggleStrictTypingMode,
                                        onActivateIntention = { id ->
                                            viewModel.activateIntention(id)
                                            navigateToTab(ROUTE_RITUAL)
                                        },
                                        onEditIntention = { intention ->
                                            editingIntention = intention
                                            prefillIntentionTitle = ""
                                            showEditorSheet = true
                                        },
                                        onArchiveIntention = viewModel::archiveIntention,
                                        onDeleteIntention = viewModel::deleteIntention,
                                        onSignOut = onSignOut
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        IntentionEditorSheet(
            editingIntention = editingIntention,
            prefillTitle = prefillIntentionTitle,
            isSaving = isMutating,
            onDismiss = { showEditorSheet = false },
            onSave = { title, category, targetDays ->
                val target = editingIntention
                if (target == null) {
                    viewModel.createIntention(
                        title = title,
                        category = category,
                        targetDays = targetDays,
                        makeActive = true,
                        onCreated = {
                            showEditorSheet = false
                            navigateToTab(ROUTE_RITUAL)
                        }
                    )
                } else {
                    viewModel.updateIntention(
                        intentionId = target.id,
                        title = title,
                        category = category,
                        targetDays = targetDays,
                        onUpdated = { showEditorSheet = false }
                    )
                }
            }
        )
    }
}
