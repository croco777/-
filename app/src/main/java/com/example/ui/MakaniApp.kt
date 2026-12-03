package com.example.ui

import android.content.Intent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.model.ProposalType
import com.example.model.ShowcaseProposal
import com.example.ui.components.MakaniBottomNavBar
import com.example.ui.components.MakaniNavTab
import com.example.ui.components.MakaniNavigationRail
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OutdoorShowcaseScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.ShowcaseResultScreen
import com.example.ui.screens.SpaceReportScreen
import com.example.ui.screens.UploadItemsScreen
import com.example.ui.theme.MakaniTheme

object MakaniRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_PROJECTS = "projects"
    const val ROUTE_SPACE_REPORT = "space_report"
    const val ROUTE_ACCOUNT = "account"
    const val ROUTE_SHOWCASE_RESULT = "showcase_result/{proposalId}"
    const val ROUTE_OUTDOOR_SHOWCASE = "outdoor_showcase"
    const val ROUTE_UPLOAD_ITEMS = "upload_items"

    fun showcaseResult(proposalId: String): String = "showcase_result/$proposalId"
}

@Composable
fun MakaniApp(
    viewModel: MakaniViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearStatusMessage()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showShellNav = currentRoute != MakaniRoutes.ROUTE_UPLOAD_ITEMS
    val selectedTab = when (currentRoute) {
        MakaniRoutes.ROUTE_HOME -> MakaniNavTab.HOME
        MakaniRoutes.ROUTE_PROJECTS -> MakaniNavTab.PROJECTS
        MakaniRoutes.ROUTE_ACCOUNT -> MakaniNavTab.ACCOUNT
        else -> MakaniNavTab.RESULTS
    }

    fun navigateTopTab(tab: MakaniNavTab) {
        val targetRoute = when (tab) {
            MakaniNavTab.HOME -> MakaniRoutes.ROUTE_HOME
            MakaniNavTab.PROJECTS -> MakaniRoutes.ROUTE_PROJECTS
            MakaniNavTab.RESULTS -> MakaniRoutes.ROUTE_SPACE_REPORT
            MakaniNavTab.ACCOUNT -> MakaniRoutes.ROUTE_ACCOUNT
        }
        navController.navigate(targetRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openProposal(proposal: ShowcaseProposal) {
        when (proposal.type) {
            ProposalType.OUTDOOR_SHOWCASE -> navController.navigate(MakaniRoutes.ROUTE_OUTDOOR_SHOWCASE) {
                launchSingleTop = true
            }
            ProposalType.INDOOR_SHOWCASE,
            ProposalType.HOME_OFFICE,
            -> navController.navigate(MakaniRoutes.showcaseResult(proposal.id)) {
                launchSingleTop = true
            }
        }
    }

    fun shareReport() {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, viewModel.buildShareReportText())
        }
        context.startActivity(Intent.createChooser(shareIntent, "مشاركة تقرير مكاني"))
    }

    MakaniTheme(darkTheme = uiState.isDarkTheme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavigationRail && showShellNav) {
                    MakaniNavigationRail(
                        selectedTab = selectedTab,
                        onSelectTab = ::navigateTopTab,
                    )
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useNavigationRail && showShellNav) {
                            MakaniBottomNavBar(
                                selectedTab = selectedTab,
                                onSelectTab = ::navigateTopTab,
                            )
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = MakaniRoutes.ROUTE_HOME,
                            enterTransition = { fadeIn(animationSpec = tween(180)) },
                            exitTransition = { fadeOut(animationSpec = tween(140)) },
                            popEnterTransition = { EnterTransition.None },
                            popExitTransition = { ExitTransition.None },
                        ) {
                            composable(MakaniRoutes.ROUTE_HOME) {
                                HomeScreen(
                                    uiState = uiState,
                                    onOpenSpaceReport = { navigateTopTab(MakaniNavTab.RESULTS) },
                                    onOpenProposal = ::openProposal,
                                    onOpenUploadItems = {
                                        navController.navigate(MakaniRoutes.ROUTE_UPLOAD_ITEMS)
                                    },
                                    onSelectSpaceTarget = viewModel::selectHomeSpaceTarget,
                                    onUpdateSpacePhoto = { proposalId, uri ->
                                        viewModel.updateSpacePhoto(
                                            proposalId = proposalId,
                                            uri = uri,
                                            switchToBeforePreview = true,
                                        )
                                    },
                                    onResetSpacePhoto = viewModel::resetSpacePhoto,
                                    onAnalyzeSpace = { proposalId ->
                                        viewModel.analyzeSpaceWithGemini(proposalId, alternativeLayout = false)
                                    },
                                    onRetryAnalysis = viewModel::retryLastAnalysis,
                                    onDismissAiBanner = viewModel::dismissAiAnalysisBanner,
                                    onOpenAdvisor = viewModel::openAdvisorSheet,
                                    onPermissionDenied = viewModel::showStatusMessage,
                                )
                            }

                            composable(MakaniRoutes.ROUTE_PROJECTS) {
                                ProjectsScreen(
                                    uiState = uiState,
                                    onFilterChange = viewModel::setProjectsSavedOnlyFilter,
                                    onOpenProposal = ::openProposal,
                                    onToggleBookmark = viewModel::toggleBookmark,
                                )
                            }

                            composable(MakaniRoutes.ROUTE_SPACE_REPORT) {
                                SpaceReportScreen(
                                    uiState = uiState,
                                    onBackClick = { navigateTopTab(MakaniNavTab.HOME) },
                                    onShareClick = ::shareReport,
                                    onProposalClick = ::openProposal,
                                    onToggleStep = viewModel::toggleStepCompleted,
                                    onRefreshAnalysis = {
                                        viewModel.analyzeSpaceWithGemini("indoor_showcase", alternativeLayout = false)
                                    },
                                    onRetryAnalysis = viewModel::retryLastAnalysis,
                                    onDismissAiBanner = viewModel::dismissAiAnalysisBanner,
                                    onOpenAdvisor = viewModel::openAdvisorSheet,
                                )
                            }

                            composable(
                                route = MakaniRoutes.ROUTE_SHOWCASE_RESULT,
                                arguments = listOf(navArgument("proposalId") { type = NavType.StringType }),
                            ) { entry ->
                                val proposalId = entry.arguments?.getString("proposalId") ?: "indoor_showcase"
                                val proposal = uiState.proposals.find { it.id == proposalId }
                                    ?: uiState.indoorProposal
                                val isAfter = uiState.previewAfterByProposalId[proposal.id] ?: true

                                ShowcaseResultScreen(
                                    proposal = proposal,
                                    isAfterSelected = isAfter,
                                    isCustomSpacePhoto = uiState.customSpacePhotoByProposalId.containsKey(proposal.id),
                                    aiState = uiState.aiAnalysisState,
                                    onRetryAnalysis = viewModel::retryLastAnalysis,
                                    onDismissAiBanner = viewModel::dismissAiAnalysisBanner,
                                    onOpenAdvisor = viewModel::openAdvisorSheet,
                                    onBackClick = { navController.popBackStack() },
                                    onBookmarkClick = { viewModel.toggleBookmark(proposal.id) },
                                    onTogglePreviewMode = { showAfter ->
                                        viewModel.setPreviewAfter(proposal.id, showAfter)
                                    },
                                    onUpdateSpacePhoto = { uri ->
                                        viewModel.updateSpacePhoto(
                                            proposalId = proposal.id,
                                            uri = uri,
                                            switchToBeforePreview = true,
                                        )
                                    },
                                    onResetSpacePhoto = { viewModel.resetSpacePhoto(proposal.id) },
                                    onPermissionDenied = viewModel::showStatusMessage,
                                    onCustomizeItemsClick = {
                                        navController.navigate(MakaniRoutes.ROUTE_UPLOAD_ITEMS)
                                    },
                                    onSecondaryActionClick = {
                                        if (proposal.type == ProposalType.INDOOR_SHOWCASE) {
                                            viewModel.regenerateAlternativeShowcase()
                                        } else {
                                            navigateTopTab(MakaniNavTab.RESULTS)
                                        }
                                    },
                                )
                            }

                            composable(MakaniRoutes.ROUTE_OUTDOOR_SHOWCASE) {
                                val proposal = uiState.outdoorProposal
                                val isAfter = uiState.previewAfterByProposalId[proposal.id] ?: true

                                OutdoorShowcaseScreen(
                                    proposal = proposal,
                                    isAfterSelected = isAfter,
                                    isCustomSpacePhoto = uiState.customSpacePhotoByProposalId.containsKey(proposal.id),
                                    aiState = uiState.aiAnalysisState,
                                    onAnalyzeOutdoor = {
                                        viewModel.analyzeSpaceWithGemini(proposal.id, alternativeLayout = false)
                                    },
                                    onRetryAnalysis = viewModel::retryLastAnalysis,
                                    onDismissAiBanner = viewModel::dismissAiAnalysisBanner,
                                    onBackClick = { navController.popBackStack() },
                                    onBookmarkClick = { viewModel.toggleBookmark(proposal.id) },
                                    onTogglePreviewMode = { showAfter ->
                                        viewModel.setPreviewAfter(proposal.id, showAfter)
                                    },
                                    onUpdateSpacePhoto = { uri ->
                                        viewModel.updateSpacePhoto(
                                            proposalId = proposal.id,
                                            uri = uri,
                                            switchToBeforePreview = true,
                                        )
                                    },
                                    onResetSpacePhoto = { viewModel.resetSpacePhoto(proposal.id) },
                                    onPermissionDenied = viewModel::showStatusMessage,
                                    onViewReportClick = { navigateTopTab(MakaniNavTab.RESULTS) },
                                    onCustomizeItemsClick = {
                                        navController.navigate(MakaniRoutes.ROUTE_UPLOAD_ITEMS)
                                    },
                                )
                            }

                            composable(MakaniRoutes.ROUTE_UPLOAD_ITEMS) {
                                UploadItemsScreen(
                                    items = uiState.uploadedItems,
                                    selectedTab = uiState.selectedUploadTab,
                                    onBackClick = { navController.popBackStack() },
                                    onSelectTab = viewModel::selectUploadTab,
                                    onAddImages = { uris -> viewModel.addPickedImages(uris) },
                                    onRemoveItem = viewModel::removeUploadedItem,
                                    onGenerateClick = {
                                        viewModel.applyUploadedItemsToShowcase()
                                        navController.navigate(MakaniRoutes.showcaseResult("indoor_showcase")) {
                                            popUpTo(MakaniRoutes.ROUTE_UPLOAD_ITEMS) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    onPermissionDenied = { msg ->
                                        viewModel.showStatusMessage(msg)
                                    },
                                )
                            }

                            composable(MakaniRoutes.ROUTE_ACCOUNT) {
                                AccountScreen(
                                    uiState = uiState,
                                    onToggleDarkTheme = viewModel::setDarkTheme,
                                    onSelectMeasurementUnit = viewModel::setMeasurementUnit,
                                    onOpenReport = { navigateTopTab(MakaniNavTab.RESULTS) },
                                    onOpenUploadItems = {
                                        navController.navigate(MakaniRoutes.ROUTE_UPLOAD_ITEMS)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.isAdvisorSheetVisible) {
                com.example.ui.components.SpaceAdvisorBottomSheet(
                    messages = uiState.advisorMessages,
                    advisorState = uiState.advisorState,
                    onSendQuestion = viewModel::askSpaceAdvisor,
                    onDismiss = viewModel::closeAdvisorSheet,
                )
            }
        }
    }
}
