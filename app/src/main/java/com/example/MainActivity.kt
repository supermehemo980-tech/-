package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.ai.FirebaseTeacherAiRepository
import com.example.data.local.MoallemiDatabase
import com.example.data.local.PdfProcessor
import com.example.data.remote.FirestoreMoallemiRepository
import com.example.firebase.configureAppCheck
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomizeStudioScreen
import com.example.ui.screens.LearningLoopScreen
import com.example.ui.screens.LessonHubScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RewardsLeaderboardScreen
import com.example.ui.theme.MoallemiTheme
import com.example.ui.viewmodel.MoallemiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private object AppRoutes {
    const val LIBRARY = "library"
    const val REWARDS = "rewards"
    const val STUDIO = "studio"
    const val BOOK_LESSONS = "book_lessons/{bookId}"
    const val LEARNING_LOOP = "learning_loop/{lessonId}"

    fun bookLessons(bookId: Long) = "book_lessons/$bookId"
    fun learningLoop(lessonId: Long) = "learning_loop/$lessonId"
}

private enum class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    LIBRARY(AppRoutes.LIBRARY, "Books", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    REWARDS(AppRoutes.REWARDS, "Rewards", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    STUDIO(AppRoutes.STUDIO, "Studio", Icons.Filled.Palette, Icons.Outlined.Palette)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent BEFORE setContent, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            AppAuthGate()
        }
    }
}

@Composable
private fun AppAuthGate() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        MoallemiTheme {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: MoallemiViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = MoallemiDatabase.getInstance(app)
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val firestore = FirebaseFirestore.getInstance(databaseId)
                        MoallemiViewModel(
                            currentUserId = uid,
                            dao = db.dao(),
                            pdfProcessor = PdfProcessor(app),
                            aiRepository = FirebaseTeacherAiRepository(),
                            firestoreRepo = FirestoreMoallemiRepository(firestore)
                        )
                    }
                }
            )
            MoallemiApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun MoallemiApp(viewModel: MoallemiViewModel) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val books by viewModel.books.collectAsStateWithLifecycle()
    val completedCount by viewModel.completedLessonsCount.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboard.collectAsStateWithLifecycle()
    val isImportingPdf by viewModel.isImportingPdf.collectAsStateWithLifecycle()
    val importError by viewModel.importError.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val toastBanner by viewModel.toastBanner.collectAsStateWithLifecycle()

    MoallemiTheme(
        themeMode = profile.resolvedThemeMode,
        accentStyle = profile.resolvedAccentStyle,
        buttonShapeStyle = profile.resolvedButtonShape,
        fontScaleOption = profile.resolvedFontScale
    ) {
        if (!profile.onboardingCompleted) {
            OnboardingScreen(
                onComplete = { name, age, grade, hobbies, challenges, persona ->
                    viewModel.completeOnboarding(name, age, grade, hobbies, challenges, persona)
                }
            )
        } else {
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route
            val showTopLevelNav = currentRoute in TopLevelTab.entries.map { it.route }
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(toastBanner) {
                val msg = toastBanner
                if (!msg.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearBanner()
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 680.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (showTopLevelNav && !useNavRail) {
                            NavigationBar {
                                TopLevelTab.entries.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(AppRoutes.LIBRARY) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("nav_tab_${tab.route}")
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
                        if (showTopLevelNav && useNavRail) {
                            NavigationRail {
                                TopLevelTab.entries.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(AppRoutes.LIBRARY) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("rail_tab_${tab.route}")
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.LIBRARY,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(AppRoutes.LIBRARY) {
                                LibraryScreen(
                                    profile = profile,
                                    books = books,
                                    isImportingPdf = isImportingPdf,
                                    importError = importError,
                                    onImportPdfUri = { uri ->
                                        viewModel.importPdf(uri) { bookId ->
                                            navController.navigate(AppRoutes.bookLessons(bookId))
                                        }
                                    },
                                    onLoadStarterPdf = {
                                        viewModel.loadStarterPdf { bookId ->
                                            navController.navigate(AppRoutes.bookLessons(bookId))
                                        }
                                    },
                                    onOpenBook = { bookId ->
                                        navController.navigate(AppRoutes.bookLessons(bookId))
                                    },
                                    onDeleteBook = { bookId ->
                                        viewModel.deleteBook(bookId)
                                    },
                                    onClearError = { viewModel.clearImportError() }
                                )
                            }

                            composable(AppRoutes.REWARDS) {
                                RewardsLeaderboardScreen(
                                    profile = profile,
                                    completedLessonsCount = completedCount,
                                    leaderboard = leaderboard
                                )
                            }

                            composable(AppRoutes.STUDIO) {
                                CustomizeStudioScreen(
                                    profile = profile,
                                    onUpdateSettings = { theme, accent, shape, font, sound, persona, hobbies, challenges ->
                                        viewModel.updateVisualSettings(
                                            themeMode = theme,
                                            accentStyle = accent,
                                            buttonShapeStyle = shape,
                                            fontScaleOption = font,
                                            soundEnabled = sound,
                                            teacherPersona = persona,
                                            hobbies = hobbies,
                                            challenges = challenges
                                        )
                                    }
                                )
                            }

                            composable(
                                route = AppRoutes.BOOK_LESSONS,
                                arguments = listOf(navArgument("bookId") { type = NavType.LongType })
                            ) { backStackEntry ->
                                val bookId = backStackEntry.arguments?.getLong("bookId") ?: 0L
                                val book by viewModel.observeBook(bookId).collectAsStateWithLifecycle(initialValue = null)
                                val lessons by viewModel.observeLessons(bookId).collectAsStateWithLifecycle(initialValue = emptyList())
                                LessonHubScreen(
                                    book = book,
                                    lessons = lessons,
                                    onBack = { navController.popBackStack() },
                                    onStartLesson = { lessonId ->
                                        viewModel.startLessonSession(lessonId)
                                        navController.navigate(AppRoutes.learningLoop(lessonId))
                                    },
                                    loadPdfPage = { path, page -> viewModel.loadPdfPageBitmap(path, page) }
                                )
                            }

                            composable(
                                route = AppRoutes.LEARNING_LOOP,
                                arguments = listOf(navArgument("lessonId") { type = NavType.LongType })
                            ) { backStackEntry ->
                                val lessonId = backStackEntry.arguments?.getLong("lessonId") ?: 0L
                                LaunchedEffect(lessonId) {
                                    if (session.lessonId != lessonId) {
                                        viewModel.startLessonSession(lessonId)
                                    }
                                }
                                LearningLoopScreen(
                                    profile = profile,
                                    session = session,
                                    onBack = { navController.popBackStack() },
                                    onBackToExplanation = { viewModel.backToExplanation() },
                                    onRequestAnotherAnalogy = { viewModel.requestAnotherHobbyAnalogy() },
                                    onProceedToUnderstanding = { viewModel.proceedToUnderstandingCheck() },
                                    onExplanationInputChange = { viewModel.updateStudentExplanationInput(it) },
                                    onSubmitUnderstanding = { viewModel.submitUnderstandingCheck() },
                                    onStartQuiz = { viewModel.startFinalQuiz() },
                                    onSelectQuizOption = { viewModel.selectQuizOption(it) },
                                    onSubmitQuizAnswer = { viewModel.submitQuizAnswer() },
                                    onNextQuizQuestion = { viewModel.advanceQuizOrFinish() },
                                    onFinishLesson = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
