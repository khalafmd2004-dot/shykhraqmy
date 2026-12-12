package com.example.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.DiwanRepository
import com.example.data.ResolvedAuthIdentity
import com.example.data.authStateFlow
import com.example.data.resolveVerifiedAuthIdentity
import com.example.data.signOutUser
import com.example.model.UiState
import com.example.model.UserStatus
import com.example.ui.components.AlSheikhMotion
import com.example.ui.components.AppUpdatePromptDialog
import com.example.ui.components.ConfirmSensitiveDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonTone
import com.example.ui.components.GlassNavDestination
import com.example.ui.components.GlassNavigationBar
import com.example.ui.components.GlassToolbar
import com.example.ui.components.GlobalSearchSheet
import com.example.ui.components.LiquidGlassAmbientBackground
import com.example.ui.components.SkeletonLoadingList
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.screens.AccessPendingScreen
import com.example.ui.screens.AppReleaseAdminScreen
import com.example.ui.screens.AuditLogScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CaseDetailScreen
import com.example.ui.screens.CasesScreen
import com.example.ui.screens.ClanScreen
import com.example.ui.screens.ClanTabMode
import com.example.ui.screens.CreateCaseScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DirectoryScreen
import com.example.ui.screens.MemberProfileScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.PlatformSheikhsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsBackupScreen
import com.example.ui.screens.TeamManagementScreen
import com.example.ui.theme.MutedGold
import com.example.ui.theme.StatusUnpaidBg
import com.example.ui.theme.StatusUnpaidText
import com.example.update.ApkInstaller
import com.example.update.AppReleaseRepository
import com.example.viewmodel.AppUpdateUiState
import com.example.viewmodel.AppUpdateViewModel
import com.example.viewmodel.DiwanViewModel
import com.example.viewmodel.DiwanWorkspaceData
import com.example.viewmodel.UserEvent
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

object DiwanRoutes {
  const val DASHBOARD = "dashboard"
  const val CLAN = "clan"
  const val CASES = "cases"
  const val MORE = "more"

  const val REPORTS = "reports"
  const val DIRECTORY = "directory"
  const val MEMBER_DETAIL = "member_detail"
  const val CASE_DETAIL = "case_detail"
  const val CREATE_CASE = "create_case"
  const val AUDIT_LOGS = "audit_logs"
  const val TEAM = "team"
  const val PLATFORM_SHEIKHS = "platform_sheikhs"
  const val APP_UPDATES = "app_updates"
  const val SETTINGS = "settings"
}

private val topNavItems = listOf(
  GlassNavDestination(DiwanRoutes.DASHBOARD, "الرئيسية", Icons.Filled.Home, Icons.Outlined.Home, "nav_dashboard"),
  GlassNavDestination(DiwanRoutes.CLAN, "العشيرة", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_clan"),
  GlassNavDestination(DiwanRoutes.CASES, "الديات", Icons.Filled.Gavel, Icons.Outlined.Gavel, "nav_cases"),
  GlassNavDestination(DiwanRoutes.MORE, "المزيد", Icons.Filled.Tune, Icons.Outlined.Tune, "nav_more"),
)

@Composable
fun AppNavigation() {
  val currentUser by Firebase.auth.authStateFlow()
    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

  if (currentUser == null) {
    AuthScreen(onAuthSuccess = {})
  } else {
    val user = currentUser!!
    var identity by remember(user.uid) { mutableStateOf<ResolvedAuthIdentity?>(null) }

    LaunchedEffect(user.uid) {
      identity = resolveVerifiedAuthIdentity(user)
    }

    val resolved = identity
    if (resolved == null) {
      LiquidGlassAmbientBackground {
        Scaffold(
          containerColor = Color.Transparent,
          contentWindowInsets = WindowInsets.safeDrawing,
        ) { innerPadding ->
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding),
          ) {
            Spacer(Modifier.height(18.dp))
            Text(
              text = "جاري التحقق من هوية حساب Google...",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 16.dp),
            )
            SkeletonLoadingList(count = 4)
          }
        }
      }
    } else {
      key(resolved.uid, resolved.email) {
        AuthenticatedDiwanHost(
          uid = resolved.uid,
          email = resolved.email,
          emailVerified = resolved.emailVerified,
          displayName = resolved.displayName,
        )
      }
    }
  }
}

@Composable
private fun AuthenticatedDiwanHost(
  uid: String,
  email: String,
  emailVerified: Boolean,
  displayName: String,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val viewModel: DiwanViewModel = viewModel(
    key = uid,
    factory = viewModelFactory {
      initializer {
        DiwanViewModel(
          repository = DiwanRepository(context.applicationContext),
          currentUserId = uid,
          currentUserEmail = email,
          currentUserName = displayName.ifBlank { email.substringBefore("@") },
        )
      }
    },
  )

  val appUpdateViewModel: AppUpdateViewModel = viewModel(
    key = "update_$uid",
    factory = viewModelFactory {
      initializer {
        AppUpdateViewModel(
          releaseRepository = AppReleaseRepository(context.applicationContext),
          currentUserId = uid,
          currentUserEmail = email,
          currentUserName = displayName.ifBlank { email.substringBefore("@") },
        )
      }
    },
  )

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner, appUpdateViewModel, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        appUpdateViewModel.onResumeCheckPendingInstall(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val workspaceState by viewModel.workspaceState.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val bootstrapError by viewModel.bootstrapError.collectAsStateWithLifecycle()
  val updateState by appUpdateViewModel.updateState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  var currentSnackbarIsError by remember { mutableStateOf(false) }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { ev ->
      when (ev) {
        is UserEvent.Message -> {
          currentSnackbarIsError = ev.isError
          snackbarHostState.showSnackbar(ev.text)
        }
      }
    }
  }

  val handleSignOut: () -> Unit = {
    signOutUser(credentialManager = credentialManager, scope = scope)
  }

  when (val state = workspaceState) {
    is UiState.Loading -> {
      LiquidGlassAmbientBackground {
        Scaffold(
          containerColor = Color.Transparent,
          contentWindowInsets = WindowInsets.safeDrawing,
        ) { innerPadding ->
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding),
          ) {
            Spacer(Modifier.height(18.dp))
            Text(
              text = "جاري تحميل بيانات الديوان...",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 16.dp),
            )
            SkeletonLoadingList(count = 5)
          }
        }
      }
    }

    is UiState.Error -> {
      LiquidGlassAmbientBackground {
        Scaffold(
          containerColor = Color.Transparent,
          contentWindowInsets = WindowInsets.safeDrawing,
        ) { innerPadding ->
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding)
              .padding(20.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              modifier = Modifier.widthIn(max = 460.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              EmptyStateView(
                icon = Icons.Outlined.WarningAmber,
                title = "تعذر تحميل بيانات الديوان",
                subtitle = state.message,
                actionLabel = "إعادة المحاولة",
                onAction = { viewModel.retryBootstrapSheikh() },
              )
              GlassButton(
                onClick = handleSignOut,
                tone = GlassButtonTone.OUTLINED,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("error_sign_out"),
              ) {
                Text("تسجيل الخروج")
              }
            }
          }
        }
      }
    }

    is UiState.Success -> {
      val data = state.data
      val profile = data.profile

      if (profile == null) {
        AccessPendingScreen(
          uid = uid,
          email = email,
          displayName = displayName,
          emailVerified = emailVerified,
          isBootstrappedSheikh = email.trim().lowercase(java.util.Locale.ROOT) == DiwanRepository.BOOTSTRAPPED_SHEIKH_EMAIL,
          pendingInvites = data.pendingInvites,
          isBusy = isBusy,
          bootstrapError = bootstrapError,
          onRetrySheikhSetup = { viewModel.retryBootstrapSheikh() },
          onAcceptInvite = { invite -> viewModel.claimInvite(invite) },
          onSignOut = handleSignOut,
        )
      } else if (profile.statusEnum == UserStatus.SUSPENDED) {
        LiquidGlassAmbientBackground {
          Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
          ) { innerPadding ->
            Box(
              modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                modifier = Modifier.widthIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                EmptyStateView(
                  icon = Icons.Outlined.Lock,
                  title = "الحساب موقوف مؤقتاً",
                  subtitle = "تم إيقاف صلاحيات الدخول لهذا الحساب من قبل الشيخ. تواصل مع الإدارة لمزيد من التفاصيل.",
                )
                GlassButton(
                  onClick = handleSignOut,
                  tone = GlassButtonTone.PRIMARY,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("تسجيل الخروج")
                }
              }
            }
          }
        }
      } else {
        LaunchedEffect(data.tribe?.staffUids, data.teamProfiles) {
          viewModel.checkAndAutoSyncTeam(data)
        }
        AuthenticatedShell(
          data = data,
          viewModel = viewModel,
          appUpdateViewModel = appUpdateViewModel,
          isBusy = isBusy,
          snackbarHostState = snackbarHostState,
          currentSnackbarIsError = currentSnackbarIsError,
          onResetSnackbarStyle = { currentSnackbarIsError = false },
          onSignOut = handleSignOut,
        )
      }
    }
  }

  val activePrompt = updateState as? AppUpdateUiState.Prompt
  if (activePrompt != null) {
    AppUpdatePromptDialog(
      state = activePrompt,
      onUpdateNow = { appUpdateViewModel.startDownloadAndInstall(context) },
      onDismissLater = { appUpdateViewModel.dismissOptionalUpdate() },
      onOpenInstallPermissionSettings = {
        runCatching {
          context.startActivity(ApkInstaller.buildUnknownSourcesSettingsIntent(context.packageName))
        }.onFailure {
          scope.launch {
            snackbarHostState.showSnackbar("افتح إعدادات الهاتف وفعّل تثبيت التطبيقات غير المعروفة لتطبيق الشيخ.")
          }
        }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AuthenticatedShell(
  data: DiwanWorkspaceData,
  viewModel: DiwanViewModel,
  appUpdateViewModel: AppUpdateViewModel,
  isBusy: Boolean,
  snackbarHostState: SnackbarHostState,
  currentSnackbarIsError: Boolean,
  onResetSnackbarStyle: () -> Unit,
  onSignOut: () -> Unit,
) {
  val latestRemoteRelease by appUpdateViewModel.latestRemoteRelease.collectAsStateWithLifecycle()
  val releaseHistory by appUpdateViewModel.releaseHistory.collectAsStateWithLifecycle()
  val isCheckingUpdates by appUpdateViewModel.isChecking.collectAsStateWithLifecycle()
  val isPublishingRelease by appUpdateViewModel.isPublishing.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route
  val scope = rememberCoroutineScope()

  var showGlobalSearch by remember { mutableStateOf(false) }
  var showSignOutConfirm by remember { mutableStateOf(false) }
  var clanFilterBranchId by remember { mutableStateOf<String?>(null) }
  var clanFilterFamilyId by remember { mutableStateOf<String?>(null) }
  var clanInitialTab by remember { mutableStateOf(ClanTabMode.MEMBERS) }
  var openAddMemberOnLaunch by remember { mutableStateOf(false) }

  val topRoutes = remember { topNavItems.map { it.route }.toSet() }
  val isTopLevel = currentRoute in topRoutes

  fun navigateTop(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  val glass = LocalLiquidGlassPalette.current

  LiquidGlassAmbientBackground {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useRail = maxWidth >= 600.dp

      Row(modifier = Modifier.fillMaxSize()) {
        if (useRail && isTopLevel) {
          NavigationRail(
            containerColor = glass.glassElevated,
            modifier = Modifier
              .fillMaxHeight()
              .testTag("nav_rail"),
          ) {
            Spacer(Modifier.height(16.dp))
            Surface(
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, MutedGold.copy(alpha = 0.5f)),
              modifier = Modifier.size(42.dp),
            ) {
              Image(
                painter = painterResource(R.drawable.alsheikh_emblem_v2),
                contentDescription = "شعار الشيخ",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            }
            Spacer(Modifier.height(18.dp))
            topNavItems.forEach { item ->
              val selected = currentRoute == item.route
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTop(item.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                  )
                },
                label = { Text(item.label, maxLines = 1, softWrap = false) },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = glass.accentTint,
                  selectedTextColor = MaterialTheme.colorScheme.onSurface,
                  indicatorColor = glass.accentSoftBg,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
          VerticalDivider(
            thickness = 0.75.dp,
            color = glass.specularBottomRim,
          )
        }

        Scaffold(
          modifier = Modifier.weight(1f),
          containerColor = Color.Transparent,
          contentWindowInsets = WindowInsets.safeDrawing,
          snackbarHost = {
            SnackbarHost(snackbarHostState) { snackbarData ->
              Snackbar(
                shape = RoundedCornerShape(16.dp),
                containerColor = if (currentSnackbarIsError) {
                  StatusUnpaidBg
                } else {
                  MaterialTheme.colorScheme.primary
                },
                contentColor = if (currentSnackbarIsError) {
                  StatusUnpaidText
                } else {
                  MaterialTheme.colorScheme.onPrimary
                },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = if (currentSnackbarIsError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = if (currentSnackbarIsError) StatusUnpaidText else Color(0xFFA7E3BD),
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(10.dp))
                  Text(
                    text = snackbarData.visuals.message,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                  )
                }
              }
            }
          },
          topBar = {
            if (isTopLevel) {
              GlassToolbar(
                title = when (currentRoute) {
                  DiwanRoutes.DASHBOARD -> "الشيخ"
                  DiwanRoutes.CLAN -> "العشيرة والأفراد"
                  DiwanRoutes.CASES -> "الديات"
                  DiwanRoutes.MORE -> "المزيد والإدارة"
                  else -> "الشيخ"
                },
                subtitle = data.tribe?.name ?: "الديوان العشائري الرقمي",
                leadingContent = if (!useRail) {
                  {
                    Surface(
                      shape = RoundedCornerShape(11.dp),
                      border = BorderStroke(0.85.dp, MutedGold.copy(alpha = 0.55f)),
                      modifier = Modifier.size(34.dp),
                    ) {
                      Image(
                        painter = painterResource(R.drawable.alsheikh_emblem_v2),
                        contentDescription = "شعار الشيخ",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                      )
                    }
                    Spacer(Modifier.width(10.dp))
                  }
                } else null,
                actions = {
                  if (data.isPlatformOwner) {
                    Surface(
                      onClick = { navController.navigate(DiwanRoutes.PLATFORM_SHEIKHS) },
                      shape = RoundedCornerShape(999.dp),
                      color = glass.accentSoftBg,
                      border = BorderStroke(0.8.dp, glass.specularTopRim),
                      modifier = Modifier
                        .padding(end = 4.dp)
                        .testTag("topbar_platform_sheikhs_button"),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Icon(
                          Icons.Outlined.WorkspacePremium,
                          contentDescription = "إدارة الشيوخ والعشائر",
                          tint = glass.accentTint,
                          modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                          text = "الشيوخ",
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.Bold,
                          color = glass.accentTint,
                        )
                      }
                    }
                  }
                  Surface(
                    onClick = { showGlobalSearch = true },
                    shape = CircleShape,
                    color = glass.glassSubtle,
                    border = BorderStroke(0.8.dp, glass.specularTopRim),
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .size(40.dp)
                      .testTag("topbar_search_button"),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        Icons.Outlined.Search,
                        contentDescription = "البحث الشامل",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(19.dp),
                      )
                    }
                  }
                },
              )
            }
          },
          bottomBar = {
            if (!useRail && isTopLevel) {
              GlassNavigationBar(
                items = topNavItems,
                selectedRoute = currentRoute,
                onSelect = { item -> navigateTop(item.route) },
              )
            }
          },
        ) { innerPadding ->
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            ) {
              if (isBusy) {
                LinearProgressIndicator(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                  color = MutedGold,
                  trackColor = glass.glassSubtle,
                )
              }

              NavHost(
                navController = navController,
                startDestination = DiwanRoutes.DASHBOARD,
                modifier = Modifier.weight(1f),
                enterTransition = {
                  val targetIsTop = targetState.destination.route in topRoutes
                  val initialIsTop = initialState.destination.route in topRoutes
                  if (targetIsTop && initialIsTop) {
                    fadeIn(tween(AlSheikhMotion.FAST_MS, easing = FastOutSlowInEasing))
                  } else {
                    slideIntoContainer(
                      towards = AnimatedContentTransitionScope.SlideDirection.Start,
                      animationSpec = AlSheikhMotion.fluidIntOffsetSpring,
                    ) + fadeIn(tween(AlSheikhMotion.FAST_MS))
                  }
                },
                exitTransition = {
                  val targetIsTop = targetState.destination.route in topRoutes
                  val initialIsTop = initialState.destination.route in topRoutes
                  if (targetIsTop && initialIsTop) {
                    fadeOut(tween(140))
                  } else {
                    fadeOut(tween(160))
                  }
                },
                popEnterTransition = {
                  fadeIn(tween(AlSheikhMotion.FAST_MS))
                },
                popExitTransition = {
                  slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = AlSheikhMotion.fluidIntOffsetSpring,
                  ) + fadeOut(tween(160))
                },
              ) {
              composable(DiwanRoutes.DASHBOARD) {
                DashboardScreen(
                  data = data,
                  onOpenGlobalSearch = { showGlobalSearch = true },
                  onOpenAddMember = {
                    clanFilterBranchId = null
                    clanFilterFamilyId = null
                    clanInitialTab = ClanTabMode.MEMBERS
                    openAddMemberOnLaunch = true
                    navigateTop(DiwanRoutes.CLAN)
                  },
                  onOpenCreateCase = { navController.navigate(DiwanRoutes.CREATE_CASE) },
                  onSeedDemoData = { viewModel.seedDemoData(data) },
                  onOpenBranchesTab = {
                    clanFilterBranchId = null
                    clanFilterFamilyId = null
                    clanInitialTab = ClanTabMode.BRANCHES
                    navigateTop(DiwanRoutes.CLAN)
                  },
                  onOpenFamiliesTab = {
                    clanFilterBranchId = null
                    clanFilterFamilyId = null
                    clanInitialTab = ClanTabMode.FAMILIES
                    navigateTop(DiwanRoutes.CLAN)
                  },
                  onOpenMembersTab = {
                    clanFilterBranchId = null
                    clanFilterFamilyId = null
                    clanInitialTab = ClanTabMode.MEMBERS
                    navigateTop(DiwanRoutes.CLAN)
                  },
                  onOpenCasesTab = { navigateTop(DiwanRoutes.CASES) },
                  onOpenAuditLogs = { navController.navigate(DiwanRoutes.AUDIT_LOGS) },
                )
              }

              composable(DiwanRoutes.CLAN) {
                ClanScreen(
                  data = data,
                  viewModel = viewModel,
                  isBusy = isBusy,
                  initialBranchFilterId = clanFilterBranchId,
                  initialFamilyFilterId = clanFilterFamilyId,
                  initialTab = clanInitialTab,
                  lockedStructureOnly = false,
                  lockedMembersOnly = false,
                  openAddMemberOnLaunch = openAddMemberOnLaunch,
                  onConsumedLaunchAction = { openAddMemberOnLaunch = false },
                  onOpenMemberDetail = { memberId ->
                    navController.navigate("${DiwanRoutes.MEMBER_DETAIL}/$memberId")
                  },
                )
              }

              composable(DiwanRoutes.CASES) {
                CasesScreen(
                  data = data,
                  onOpenCreateCase = { navController.navigate(DiwanRoutes.CREATE_CASE) },
                  onOpenCaseDetail = { caseId ->
                    navController.navigate("${DiwanRoutes.CASE_DETAIL}/$caseId")
                  },
                )
              }

              composable(DiwanRoutes.MORE) {
                MoreScreen(
                  data = data,
                  showTopBar = false,
                  onBack = { navigateTop(DiwanRoutes.DASHBOARD) },
                  onOpenDirectory = { navController.navigate(DiwanRoutes.DIRECTORY) },
                  onOpenReports = { navController.navigate(DiwanRoutes.REPORTS) },
                  onOpenAuditLogs = { navController.navigate(DiwanRoutes.AUDIT_LOGS) },
                  onOpenTeamManagement = { navController.navigate(DiwanRoutes.TEAM) },
                  onOpenPlatformSheikhs = { navController.navigate(DiwanRoutes.PLATFORM_SHEIKHS) },
                  onOpenAppUpdates = { navController.navigate(DiwanRoutes.APP_UPDATES) },
                  onOpenSettingsBackup = { navController.navigate(DiwanRoutes.SETTINGS) },
                  onSignOut = onSignOut,
                )
              }

              composable(DiwanRoutes.REPORTS) {
                ReportsScreen(
                  data = data,
                  showTopBar = true,
                  onBack = { navController.popBackStack() },
                  onShowMessage = { msg ->
                    onResetSnackbarStyle()
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                  },
                )
              }

              composable(DiwanRoutes.DIRECTORY) {
                DirectoryScreen(
                  data = data,
                  onBack = { navController.popBackStack() },
                  onOpenMemberDetail = { memberId ->
                    navController.navigate("${DiwanRoutes.MEMBER_DETAIL}/$memberId")
                  },
                  onShowCopied = { msg ->
                    onResetSnackbarStyle()
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                  },
                )
              }

              composable(
                route = "${DiwanRoutes.MEMBER_DETAIL}/{memberId}",
                arguments = listOf(navArgument("memberId") { type = NavType.StringType }),
              ) { entry ->
                val memberId = entry.arguments?.getString("memberId").orEmpty()
                MemberProfileScreen(
                  memberId = memberId,
                  data = data,
                  viewModel = viewModel,
                  isBusy = isBusy,
                  onBack = { navController.popBackStack() },
                  onOpenCaseDetail = { caseId ->
                    navController.navigate("${DiwanRoutes.CASE_DETAIL}/$caseId")
                  },
                )
              }

              composable(
                route = "${DiwanRoutes.CASE_DETAIL}/{caseId}",
                arguments = listOf(navArgument("caseId") { type = NavType.StringType }),
              ) { entry ->
                val caseId = entry.arguments?.getString("caseId").orEmpty()
                CaseDetailScreen(
                  caseId = caseId,
                  data = data,
                  viewModel = viewModel,
                  isBusy = isBusy,
                  onBack = { navController.popBackStack() },
                  onOpenMemberDetail = { memberId ->
                    navController.navigate("${DiwanRoutes.MEMBER_DETAIL}/$memberId")
                  },
                  onShowMessage = { msg ->
                    onResetSnackbarStyle()
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                  },
                )
              }

              composable(DiwanRoutes.CREATE_CASE) {
                CreateCaseScreen(
                  data = data,
                  viewModel = viewModel,
                  isBusy = isBusy,
                  onBack = { navController.popBackStack() },
                  onCaseCreated = { newCaseId ->
                    navController.popBackStack()
                    navController.navigate("${DiwanRoutes.CASE_DETAIL}/$newCaseId")
                  },
                )
              }

              composable(DiwanRoutes.AUDIT_LOGS) {
                AuditLogScreen(
                  data = data,
                  onBack = { navController.popBackStack() },
                )
              }

              composable(DiwanRoutes.TEAM) {
                TeamManagementScreen(
                  data = data,
                  viewModel = viewModel,
                  isBusy = isBusy,
                  onBack = { navController.popBackStack() },
                )
              }

              composable(DiwanRoutes.PLATFORM_SHEIKHS) {
                PlatformSheikhsScreen(
                  data = data,
                  isBusy = isBusy,
                  onCreateSheikhInvite = { email, sheikhName, tribeName ->
                    viewModel.createSheikhInvite(data, email, sheikhName, tribeName)
                  },
                  onRevokeInvite = { inv ->
                    viewModel.revokeInvite(data, inv)
                  },
                  onToggleSheikhStatus = { target, active ->
                    viewModel.updateSheikhStatus(data, target, active)
                  },
                  onOpenAppUpdates = if (data.isPlatformOwner) {
                    { navController.navigate(DiwanRoutes.APP_UPDATES) }
                  } else {
                    null
                  },
                  onBack = { navController.popBackStack() },
                )
              }

              composable(DiwanRoutes.APP_UPDATES) {
                AppReleaseAdminScreen(
                  data = data,
                  latestRemoteRelease = latestRemoteRelease,
                  releaseHistory = releaseHistory,
                  isPublishing = isPublishingRelease,
                  isChecking = isCheckingUpdates,
                  onPublishRelease = { vCode, vName, minSup, url, sha, signSha, sizeBytes, notes, isMand, onDone ->
                    appUpdateViewModel.publishRelease(
                      ownerTribe = data.tribe,
                      latestVersionCode = vCode,
                      latestVersionName = vName,
                      minSupportedVersionCode = minSup,
                      apkUrl = url,
                      sha256 = sha,
                      expectedSigningSha256 = signSha,
                      fileSizeBytes = sizeBytes,
                      releaseNotes = notes,
                      mandatory = isMand,
                      onDone = onDone,
                    )
                  },
                  onCheckNow = {
                    appUpdateViewModel.checkManually { msg ->
                      onResetSnackbarStyle()
                      scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                  },
                  onBack = { navController.popBackStack() },
                  onShowMessage = { msg ->
                    onResetSnackbarStyle()
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                  },
                )
              }

              composable(DiwanRoutes.SETTINGS) {
                SettingsBackupScreen(
                  data = data,
                  viewModel = viewModel,
                  isBusy = isBusy,
                  latestRemoteRelease = latestRemoteRelease,
                  isCheckingUpdates = isCheckingUpdates,
                  onCheckForUpdates = {
                    appUpdateViewModel.checkManually { msg ->
                      onResetSnackbarStyle()
                      scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                  },
                  onBack = { navController.popBackStack() },
                  onShowMessage = { msg ->
                    onResetSnackbarStyle()
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                  },
                )
              }
            }
          }
        }
      }
    }
  }
  }

  if (showGlobalSearch) {
    GlobalSearchSheet(
      data = data,
      onDismiss = { showGlobalSearch = false },
      onOpenMember = { memberId ->
        navController.navigate("${DiwanRoutes.MEMBER_DETAIL}/$memberId")
      },
      onOpenBranch = { branchId ->
        clanFilterBranchId = branchId
        clanFilterFamilyId = null
        clanInitialTab = ClanTabMode.FAMILIES
        navigateTop(DiwanRoutes.CLAN)
      },
      onOpenFamily = { familyId ->
        val fam = data.familiesById[familyId]
        clanFilterBranchId = fam?.branchId
        clanFilterFamilyId = familyId
        clanInitialTab = ClanTabMode.MEMBERS
        navigateTop(DiwanRoutes.CLAN)
      },
      onOpenCase = { caseId ->
        navController.navigate("${DiwanRoutes.CASE_DETAIL}/$caseId")
      },
    )
  }

  if (showSignOutConfirm) {
    ConfirmSensitiveDialog(
      title = "تسجيل الخروج",
      message = "هل تريد تسجيل الخروج من تطبيق الشيخ؟",
      confirmLabel = "خروج",
      isDestructive = true,
      onConfirm = onSignOut,
      onDismiss = { showSignOutConfirm = false },
    )
  }
}
