package com.hfremovalsadelaide.invoices.ui

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hfremovalsadelaide.invoices.BuildConfig
import com.hfremovalsadelaide.invoices.R
import com.hfremovalsadelaide.invoices.auth.AuthRepository
import com.hfremovalsadelaide.invoices.jobs.CalendarView
import com.hfremovalsadelaide.invoices.jobs.JobsApi
import com.hfremovalsadelaide.invoices.jobs.JobsBackground
import com.hfremovalsadelaide.invoices.jobs.JobsViewModel
import com.hfremovalsadelaide.invoices.network.NetworkMonitor
import com.hfremovalsadelaide.invoices.offline.EncryptedStore
import com.hfremovalsadelaide.invoices.offline.OfflineSyncQueue
import com.hfremovalsadelaide.invoices.data.InvoiceApiRepository
import com.hfremovalsadelaide.invoices.data.PreviewDemoRepository
import com.hfremovalsadelaide.invoices.data.QuoteDraftStore
import com.hfremovalsadelaide.invoices.data.SwitchableInvoiceRepository
import com.hfremovalsadelaide.invoices.data.SwitchableJobsGateway
import com.hfremovalsadelaide.invoices.pdf.DownloadedDocument
import com.hfremovalsadelaide.invoices.pdf.PdfActions
import com.hfremovalsadelaide.invoices.security.TrustedOriginPolicy
import com.hfremovalsadelaide.invoices.settings.AppSettings
import com.hfremovalsadelaide.invoices.ui.auth.BrandedSignInScreen
import com.hfremovalsadelaide.invoices.ui.auth.SignInModalSheet
import com.hfremovalsadelaide.invoices.ui.components.DownloadProgressBanner
import com.hfremovalsadelaide.invoices.ui.components.PreviewDemoModeBanner
import com.hfremovalsadelaide.invoices.ui.components.WorkspaceDocumentSheets
import com.hfremovalsadelaide.invoices.ui.components.SettingsSheet
import com.hfremovalsadelaide.invoices.ui.customers.CrmLaunchIntent
import com.hfremovalsadelaide.invoices.ui.customers.CustomersScreen
import com.hfremovalsadelaide.invoices.ui.dashboard.DashboardScreen
import com.hfremovalsadelaide.invoices.ui.invoices.CreateInvoiceScreen
import com.hfremovalsadelaide.invoices.ui.invoices.InvoiceListScreen
import com.hfremovalsadelaide.invoices.ui.invoices.InvoicesEvent
import com.hfremovalsadelaide.invoices.ui.invoices.InvoicesLoadState
import com.hfremovalsadelaide.invoices.ui.invoices.InvoicesViewModel
import com.hfremovalsadelaide.invoices.ui.invoices.PendingPaymentRequests
import com.hfremovalsadelaide.invoices.ui.invoices.QuickInvoiceForm
import com.hfremovalsadelaide.invoices.ui.jobs.JobsTab
import com.hfremovalsadelaide.invoices.ui.jobs.clearCameraCaptures
import com.hfremovalsadelaide.invoices.ui.more.MoreRouterScreen
import com.hfremovalsadelaide.invoices.ui.theme.ForestCanopy
import com.hfremovalsadelaide.invoices.ui.theme.ForestGreen
import com.hfremovalsadelaide.invoices.ui.theme.GoldAccent
import com.hfremovalsadelaide.invoices.ui.theme.PureWhite
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.launch

enum class AppDestination(
    val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD(R.string.tab_dashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_tab_dashboard"),
    JOBS(R.string.tab_jobs, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_tab_jobs"),
    INVOICES(R.string.tab_invoices, Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "nav_tab_invoices"),
    CUSTOMERS(R.string.tab_customers, Icons.Filled.People, Icons.Outlined.People, "nav_tab_customers"),
    MORE(R.string.tab_more, Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz, "nav_tab_more")
}

private const val NAV_LABEL_MAX_FONT_SCALE = 1.15f
private const val NAV_LABEL_START_SP = 11f
private const val NAV_LABEL_MIN_SP = 9f

/** Single-line navigation label. Font scale is capped so large accessibility sizes never wrap or clip the bar. */
@Composable
private fun NavLabel(text: String) {
    val density = LocalDensity.current
    // Shrink to fit (down to a readable floor) rather than ellipsising names like "Dashboard" and "Customers".
    var size by remember(text) { mutableStateOf(NAV_LABEL_START_SP.sp) }
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, fontScale = minOf(density.fontScale, NAV_LABEL_MAX_FONT_SCALE))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontSize = size,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            onTextLayout = { layout ->
                if (layout.hasVisualOverflow && size.value > NAV_LABEL_MIN_SP) size = (size.value * 0.92f).sp
            }
        )
    }
}

@Composable
fun MainAppShell(
    workspaceViewModel: WorkspaceViewModel = viewModel(),
    invoicesViewModel: InvoicesViewModel? = null,
    initialJobId: String? = null,
    onJobIntentConsumed: () -> Unit = {}
) {
    val resources = LocalResources.current
    val context = LocalContext.current
    val appContext = context.applicationContext
    val appSettings = remember { AppSettings.get(appContext) }
    val networkMonitor = remember { NetworkMonitor(appContext) }
    val encryptedStore = remember { EncryptedStore(appContext) }
    val syncQueue = remember { OfflineSyncQueue.forApplication(appContext) }

    val demoActiveRef = remember { AtomicBoolean(false) }
    val demoJobsGateway = remember {
        if (PreviewDemoRepository.isAvailable) PreviewDemoRepository.createDemoJobsGateway() else null
    }
    val demoInvoiceRepo = remember {
        if (PreviewDemoRepository.isAvailable) PreviewDemoRepository.createDemoInvoiceRepository() else null
    }

    val invoiceVm: InvoicesViewModel = invoicesViewModel ?: viewModel(
        factory = viewModelFactory {
            initializer {
                val repo = if (demoInvoiceRepo != null) {
                    SwitchableInvoiceRepository(InvoiceApiRepository(), demoInvoiceRepo) { demoActiveRef.get() }
                } else {
                    InvoiceApiRepository()
                }
                InvoicesViewModel(
                    repository = repo,
                    pendingPayments = PendingPaymentRequests(encryptedStore) {
                        if (demoActiveRef.get()) null else AuthRepository.readCachedUser(encryptedStore)?.id
                    },
                    isDemoMode = { demoActiveRef.get() }
                )
            }
        }
    )

    val jobsViewModel: JobsViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val gateway = if (demoJobsGateway != null) {
                    SwitchableJobsGateway(JobsApi, demoJobsGateway) { demoActiveRef.get() }
                } else {
                    JobsApi
                }
                JobsViewModel(
                    gateway = gateway,
                    onSnapshot = { if (!demoActiveRef.get()) JobsBackground.onSnapshot(appContext, it) },
                    onAuthorizedSnapshot = { snapshot ->
                        if (!demoActiveRef.get()) {
                            val account = AuthRepository.readCachedUser(encryptedStore)
                            if (account != null && account.role.isWorkerOnly) {
                                val authorizedJobIds = snapshot.jobs.filter { job ->
                                    job.assignmentDetails.orEmpty().any {
                                        it.staffId == account.id && it.confirmationStatus == "confirmed"
                                    }
                                }.map { it.id }.toSet()
                                workspaceViewModel.purgeRevokedJobDocuments(account.id, authorizedJobIds)
                            }
                        }
                    },
                    onPreferences = { if (!demoActiveRef.get()) JobsBackground.saveEnabled(appContext, it) },
                    syncQueue = syncQueue.takeUnless { PreviewDemoRepository.isAvailable },
                    cacheRead = {
                        if (demoActiveRef.get()) null else AuthRepository.readCachedUser(encryptedStore)?.id?.let {
                            encryptedStore.readText(AuthRepository.snapshotKey(it))
                        }
                    },
                    cacheWrite = { snapshot ->
                        if (!demoActiveRef.get()) {
                            AuthRepository.readCachedUser(encryptedStore)?.id?.let {
                                encryptedStore.writeText(AuthRepository.snapshotKey(it), snapshot)
                            }
                        }
                    },
                    isNetworkAvailable = { demoActiveRef.get() || networkMonitor.refreshNow() },
                    scheduleOfflineSync = { if (!demoActiveRef.get()) OfflineSyncQueue.scheduleSync(appContext) },
                    previewCacheRead = { jobId ->
                        if (demoActiveRef.get()) null else AuthRepository.readCachedUser(encryptedStore)?.id?.let {
                            encryptedStore.readText("completion_preview_${it}_$jobId")
                        }
                    },
                    previewCacheWrite = { jobId, raw ->
                        if (!demoActiveRef.get()) {
                            AuthRepository.readCachedUser(encryptedStore)?.id?.let {
                                encryptedStore.writeText("completion_preview_${it}_$jobId", raw)
                            }
                        }
                    }
                )
            }
        }
    )

    val authRepository = remember {
        AuthRepository(encryptedStore, syncQueue) { departingAccount ->
            jobsViewModel.resetAccountState()
            invoiceVm.resetAccountState()
            workspaceViewModel.resetAccountState(departingAccount)
            clearCameraCaptures(appContext)
            OfflineSyncQueue.cancelSync(appContext)
            JobsBackground.clearAccountState(appContext)
            onJobIntentConsumed()
        }
    }
    val platformViewModel: PlatformViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                PlatformViewModel(
                    authRepository = authRepository,
                    syncQueue = syncQueue,
                    scheduleBackgroundSync = { OfflineSyncQueue.scheduleSync(appContext) },
                    quoteDraftStore = if (PreviewDemoRepository.isAvailable) null else QuoteDraftStore(encryptedStore)
                )
            }
        }
    )

    val platformState by platformViewModel.state.collectAsStateWithLifecycle()
    val jobsState by jobsViewModel.state.collectAsStateWithLifecycle()
    val workspaceState by workspaceViewModel.uiState.collectAsStateWithLifecycle()
    val invoicesState by invoiceVm.uiState.collectAsStateWithLifecycle()
    val privacyModeEnabled by appSettings.privacyMode.collectAsStateWithLifecycle()
    val themeMode by appSettings.themeMode.collectAsStateWithLifecycle()
    val isConnected by networkMonitor.isConnected.collectAsStateWithLifecycle()

    DisposableEffect(networkMonitor) {
        networkMonitor.start()
        onDispose { networkMonitor.stop() }
    }

    LaunchedEffect(platformState.demoMode) {
        demoActiveRef.set(platformState.demoMode)
    }

    LaunchedEffect(isConnected, platformState.demoMode) {
        platformViewModel.setOfflineStatus(!isConnected && !platformState.demoMode)
    }

    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.DASHBOARD) }
    var activeMoreSection by rememberSaveable { mutableStateOf(MoreSection.HUB) }
    var showCreateInvoice by rememberSaveable { mutableStateOf(false) }
    var showQuickInvoice by rememberSaveable { mutableStateOf(false) }
    var crmLaunchIntent by remember { mutableStateOf<CrmLaunchIntent?>(null) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var bypassToWebAuth by rememberSaveable { mutableStateOf(false) }
    var webReloadSignal by remember { mutableIntStateOf(0) }
    val shellSnackbarHostState = remember { SnackbarHostState() }

    val scope = rememberCoroutineScope()
    fun showDocumentMessage(messageId: Int) {
        scope.launch {
            shellSnackbarHostState.showSnackbar(resources.getString(messageId), duration = SnackbarDuration.Short)
        }
    }
    fun requestDocumentDownload(url: String, mimeType: String, openPrintImmediately: Boolean = false) {
        if (platformState.demoMode) {
            scope.launch {
                shellSnackbarHostState.showSnackbar(
                    message = "Interactive Preview — sample PDF/CSV export is disabled offline.",
                    duration = SnackbarDuration.Short
                )
            }
            return
        }
        workspaceViewModel.downloadAuthenticatedDocument(
            url = url,
            expectedMimeType = mimeType,
            openPrintImmediately = openPrintImmediately
        )
    }
    fun printDocument(document: DownloadedDocument) {
        val activity = context as? Activity
        if (activity == null || !PdfActions.printPdf(activity, document)) {
            showDocumentMessage(R.string.download_failed_generic)
        }
    }
    LaunchedEffect(workspaceViewModel) {
        workspaceViewModel.events.collect { event ->
            if (demoActiveRef.get()) return@collect
            when (event) {
                is WorkspaceEvent.ShowMessage -> showDocumentMessage(event.messageResId)
                is WorkspaceEvent.PrintDocument -> printDocument(event.document)
                is WorkspaceEvent.OpenExternalUri -> {
                    showDocumentMessage(
                        if (PdfActions.openExternalUri(context, event.uri)) R.string.external_link_opened
                        else R.string.error_no_browser
                    )
                }
                WorkspaceEvent.SessionExpired -> {
                    platformViewModel.refreshSession()
                    scope.launch {
                        if (shellSnackbarHostState.showSnackbar(
                                message = resources.getString(R.string.download_failed_auth),
                                actionLabel = resources.getString(R.string.session_expired_action),
                                duration = SnackbarDuration.Long
                            ) == SnackbarResult.ActionPerformed
                        ) platformViewModel.openSignInSheet()
                    }
                }
            }
        }
    }

    val visibleTabs = remember(platformState.user) { RoleUiPolicy.visibleDestinations(platformState.user) }
    LaunchedEffect(visibleTabs) {
        if (currentDestination !in visibleTabs) {
            currentDestination = visibleTabs.firstOrNull() ?: AppDestination.DASHBOARD
        }
    }

    // Load jobs & invoices when dashboard/jobs/invoices open
    LaunchedEffect(currentDestination, platformState.user, platformState.checkingSession) {
        if (platformState.checkingSession) return@LaunchedEffect
        val user = platformState.user ?: return@LaunchedEffect
        when (currentDestination) {
            AppDestination.DASHBOARD -> {
                jobsViewModel.load()
                if (user.can("reports.read")) platformViewModel.loadAnalytics()
                if (user.can("invoices.read") && invoicesState.loadState !is InvoicesLoadState.Loaded) {
                    invoiceVm.loadInvoices(isPullRefresh = false)
                }
                if (user.can("crm.read")) platformViewModel.loadEnquiries()
                if (user.can("fleet.read")) platformViewModel.loadFleet()
                platformViewModel.loadNotifications()
            }
            AppDestination.JOBS -> {
                jobsViewModel.load()
                jobsViewModel.loadPreferences()
                if (user.can("jobs.read")) platformViewModel.loadDispatchBoard()
                if (user.can("staff.manage") || user.can("jobs.assign")) platformViewModel.loadStaff()
                if (user.can("fleet.read")) platformViewModel.loadFleet()
            }
            AppDestination.INVOICES -> {
                if (user.can("invoices.read")) invoiceVm.loadInvoices(isPullRefresh = false)
            }
            AppDestination.CUSTOMERS -> {
                if (user.can("crm.read")) platformViewModel.loadCrm()
            }
            AppDestination.MORE -> Unit
        }
    }

    val jobsReady = jobsState.snapshot != null && !jobsState.authRequired
    // Rate cards let a crew change in the charge review pick the approved rate for the new crew size.
    LaunchedEffect(jobsState.chargeReview != null) {
        if (jobsState.chargeReview != null && invoicesState.rateCards.isEmpty()) invoiceVm.loadRateCards()
    }

    LaunchedEffect(jobsState.authRequired) {
        if (jobsState.authRequired) platformViewModel.refreshSession()
    }
    LaunchedEffect(initialJobId, platformState.user != null, jobsReady) {
        if (initialJobId == null || platformState.user == null) return@LaunchedEffect
        currentDestination = AppDestination.JOBS
        showCreateInvoice = false
        showQuickInvoice = false
        if (jobsReady) {
            jobsViewModel.openJob(initialJobId)
            onJobIntentConsumed()
        }
    }

    LaunchedEffect(jobsState.message) {
        jobsState.message?.let {
            jobsViewModel.messageShown()
            shellSnackbarHostState.showSnackbar(message = it, duration = SnackbarDuration.Short)
        }
    }

    LaunchedEffect(platformState.feedbackMessage) {
        platformState.feedbackMessage?.let {
            platformViewModel.consumeFeedback()
            shellSnackbarHostState.showSnackbar(message = it, duration = SnackbarDuration.Short)
        }
    }

    LaunchedEffect(invoicesState.actionMessage) {
        invoicesState.actionMessage?.let {
            invoiceVm.consumeActionMessage()
            shellSnackbarHostState.showSnackbar(message = it, duration = SnackbarDuration.Short)
        }
    }

    LaunchedEffect(Unit) {
        invoiceVm.events.collect { event ->
            when (event) {
                is InvoicesEvent.InvoiceSaved -> {
                    webReloadSignal++
                    showCreateInvoice = false
                    showQuickInvoice = false
                    currentDestination = AppDestination.INVOICES
                    val msgId = if (event.wasIssued) R.string.create_invoice_success_issued else R.string.create_invoice_success_draft
                    shellSnackbarHostState.showSnackbar(resources.getString(msgId), duration = SnackbarDuration.Short)
                }
                InvoicesEvent.RequireSignIn -> platformViewModel.openSignInSheet()
            }
        }
    }

    val triggerEnterDemo: (() -> Unit)? = if (PreviewDemoRepository.isAvailable && platformState.user == null && !platformState.authBusy) {
        {
            jobsViewModel.resetAccountState()
            invoiceVm.resetAccountState()
            workspaceViewModel.cancelDownload()
            workspaceViewModel.dismissActiveDocument()
            workspaceViewModel.dismissSavedDocumentsSheet()
            demoActiveRef.set(true)
            bypassToWebAuth = false
            showCreateInvoice = false
            showQuickInvoice = false
            currentDestination = AppDestination.DASHBOARD
            activeMoreSection = MoreSection.HUB
            platformViewModel.enterDemoMode {
                jobsViewModel.load()
                invoiceVm.loadInvoices(isPullRefresh = false)
            }
        }
    } else null

    val triggerExitDemo: () -> Unit = {
        demoActiveRef.set(false)
        showCreateInvoice = false
        showQuickInvoice = false
        showSettingsSheet = false
        bypassToWebAuth = false
        jobsViewModel.resetAccountState()
        invoiceVm.resetAccountState()
        platformViewModel.exitDemoMode()
    }

    // Native gated login when completely signed out (unless opening Classic Web Workspace for admin web sign-in)
    if (platformState.checkingSession && platformState.user != null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    if (platformState.user == null && !bypassToWebAuth && (platformState.authRequired || platformState.checkingSession)) {
        BrandedSignInScreen(
            busy = platformState.authBusy,
            error = platformState.authError,
            checkingSession = platformState.checkingSession,
            onEnterDemoMode = triggerEnterDemo,
            onLoginStaff = { email, pwd ->
                platformViewModel.loginStaff(email, pwd) {
                    jobsViewModel.load()
                    if (RoleUiPolicy.canWriteInvoices(platformViewModel.state.value.user)) invoiceVm.loadInvoices()
                }
            },
            onLoginAdmin = { pwd ->
                platformViewModel.loginAdmin(pwd) {
                    jobsViewModel.load()
                    invoiceVm.loadInvoices()
                }
            },
            onAcceptInvite = { tok, pwd ->
                platformViewModel.acceptInvite(tok, pwd) { jobsViewModel.load() }
            },
            onResetPassword = { tok, pwd -> platformViewModel.resetPassword(tok, pwd) },
            onUseLegacyWebLogin = {
                bypassToWebAuth = !PreviewDemoRepository.isAvailable
                currentDestination = AppDestination.MORE
                activeMoreSection = MoreSection.WORKSPACE
            }
        )
        return
    }

    key(platformState.user?.id, platformState.user?.role, platformState.user?.permissions) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp
            val handoverLocked = jobsState.customerHandoverLocked

            AdaptiveShellFrame(
                useRail = useNavigationRail && !handoverLocked,
                rail = {
                    if (!handoverLocked) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxHeight().statusBarsPadding().testTag("adaptive_navigation_rail")
                        ) {
                            visibleTabs.forEach { destination ->
                                val selected = currentDestination == destination && !showCreateInvoice && !showQuickInvoice
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        showCreateInvoice = false
                                        showQuickInvoice = false
                                        if (currentDestination == AppDestination.MORE && activeMoreSection == MoreSection.WORKSPACE && destination != AppDestination.MORE) {
                                            platformViewModel.refreshSession()
                                        }
                                        currentDestination = destination
                                    },
                                    icon = { Icon(if (selected) destination.selectedIcon else destination.unselectedIcon, contentDescription = null) },
                                    label = { NavLabel(stringResource(id = destination.labelResId)) },
                                    alwaysShowLabel = true,
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(destination.testTag)
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!handoverLocked) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(Modifier.fillMaxWidth().height(1.dp).background(GoldAccent.copy(alpha = 0.28f)))
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.primary,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars,
                                modifier = Modifier.testTag("adaptive_navigation_bar")
                            ) {
                                visibleTabs.forEach { destination ->
                                    val selected = currentDestination == destination && !showCreateInvoice && !showQuickInvoice
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            showCreateInvoice = false
                                            showQuickInvoice = false
                                            if (currentDestination == AppDestination.MORE && activeMoreSection == MoreSection.WORKSPACE && destination != AppDestination.MORE) {
                                                platformViewModel.refreshSession()
                                            }
                                            currentDestination = destination
                                        },
                                        icon = { Icon(if (selected) destination.selectedIcon else destination.unselectedIcon, contentDescription = null) },
                                        label = { NavLabel(stringResource(id = destination.labelResId)) },
                                        alwaysShowLabel = true,
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(destination.testTag)
                                    )
                                }
                            }
                        }
                    }
                },
                snackbarHost = {
                    SnackbarHost(hostState = shellSnackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = ForestCanopy,
                            contentColor = PureWhite,
                            actionColor = GoldAccent
                        )
                    }
                }
            ) { innerPadding ->
                Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    if (platformState.demoMode) {
                        PreviewDemoModeBanner(
                            onExitDemo = triggerExitDemo,
                            modifier = Modifier.statusBarsPadding()
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (showQuickInvoice) {
                            QuickInvoiceForm(
                                formState = invoicesState.form,
                                availableCustomers = invoicesState.availableCustomers,
                                onSelectCustomer = invoiceVm::onSelectExistingCustomer,
                                onCustomerNameChanged = invoiceVm::onCustomerNameChanged,
                                onTotalAmountChanged = invoiceVm::onTotalAmountChanged,
                                onInvoiceDateChanged = invoiceVm::onIssueDateChanged,
                                onIssueImmediatelyChanged = invoiceVm::onIssueImmediatelyChanged,
                                onResetForm = invoiceVm::resetForm,
                                onSubmit = invoiceVm::submitQuickInvoice,
                                onOpenFullInvoiceForm = {
                                    showQuickInvoice = false
                                    showCreateInvoice = true
                                },
                                onGoToSignIn = { platformViewModel.openSignInSheet() },
                                onNavigateBack = { showQuickInvoice = false },
                                modifier = Modifier.fillMaxSize().zIndex(4f)
                            )
                        } else if (showCreateInvoice) {
                            CreateInvoiceScreen(
                                formState = invoicesState.form,
                                availableCustomers = invoicesState.availableCustomers,
                                onSelectCustomer = invoiceVm::onSelectExistingCustomer,
                                onCustomerNameChanged = invoiceVm::onCustomerNameChanged,
                                onCustomerAddressChanged = invoiceVm::onCustomerAddressChanged,
                                onServicesPerformedChanged = invoiceVm::onServicesPerformedChanged,
                                onTotalAmountChanged = invoiceVm::onTotalAmountChanged,
                                onIssueDateChanged = invoiceVm::onIssueDateChanged,
                                onDueDateChanged = invoiceVm::onDueDateChanged,
                                onIssueImmediatelyChanged = invoiceVm::onIssueImmediatelyChanged,
                                onResetForm = invoiceVm::resetForm,
                                onSubmit = invoiceVm::submitNewInvoice,
                                onNavigateBack = { showCreateInvoice = false },
                                onGoToSignIn = { platformViewModel.openSignInSheet() },
                                availableRateCards = invoicesState.rateCards,
                                onSegmentChanged = invoiceVm::onSegmentChanged,
                                onRateCardSelected = invoiceVm::onRateCardSelected,
                                onPickupChanged = invoiceVm::onPickupChanged,
                                onDeliveryChanged = invoiceVm::onDeliveryChanged,
                                onAddExtraItem = invoiceVm::addExtraItem,
                                onRemoveExtraItem = invoiceVm::removeExtraItem,
                                modifier = Modifier.fillMaxSize().zIndex(4f)
                            )
                        } else {
                            AnimatedContent(
                                targetState = currentDestination,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
                                },
                                label = "main_tab_transition",
                                modifier = Modifier.fillMaxSize()
                            ) { targetDestination ->
                                when (targetDestination) {
                                    AppDestination.DASHBOARD -> DashboardScreen(
                                        platformState = platformState,
                                        jobsSnapshot = jobsState.snapshot,
                                        jobsLoading = jobsState.loading,
                                        onRefreshAll = {
                                            jobsViewModel.load()
                                            platformViewModel.preloadRoleSafeModules()
                                        },
                                        onOpenSignIn = { platformViewModel.openSignInSheet() },
                                        onOpenNotifications = {
                                            currentDestination = AppDestination.MORE
                                            activeMoreSection = MoreSection.NOTIFICATIONS
                                        },
                                        onOpenSettings = { showSettingsSheet = true },
                                        onSyncNow = {
                                            platformViewModel.flushOfflineQueue { jobsViewModel.load() }
                                        },
                                        onOpenOfflineQueue = {
                                            currentDestination = AppDestination.MORE
                                            activeMoreSection = MoreSection.OFFLINE_QUEUE
                                        },
                                        onOpenJob = { jobId ->
                                            currentDestination = AppDestination.JOBS
                                            jobsViewModel.openJob(jobId)
                                        },
                                        onNavigateJobsDispatch = {
                                            currentDestination = AppDestination.JOBS
                                            if (RoleUiPolicy.canDispatch(platformState.user)) {
                                                jobsViewModel.selectView(CalendarView.DISPATCH)
                                            }
                                        },
                                        onNavigateNewInvoice = {
                                            if (invoicesState.loadState !is InvoicesLoadState.Loaded) {
                                                invoiceVm.loadInvoices(isPullRefresh = false)
                                            }
                                            showQuickInvoice = false
                                            showCreateInvoice = true
                                        },
                                        onNavigateQuickInvoice = {
                                            if (invoicesState.loadState !is InvoicesLoadState.Loaded) {
                                                invoiceVm.loadInvoices(isPullRefresh = false)
                                            }
                                            showCreateInvoice = false
                                            showQuickInvoice = true
                                        },
                                        onNavigateAnalytics = {
                                            currentDestination = AppDestination.MORE
                                            activeMoreSection = MoreSection.ANALYTICS
                                        },
                                        onNavigateTimesheets = {
                                            currentDestination = AppDestination.MORE
                                            activeMoreSection = MoreSection.TIMESHEETS
                                        },
                                        onViewCalendar = {
                                            currentDestination = AppDestination.JOBS
                                            jobsViewModel.selectView(CalendarView.AGENDA)
                                        },
                                        onAddCustomer = {
                                            crmLaunchIntent = CrmLaunchIntent.ADD_CUSTOMER
                                            currentDestination = AppDestination.CUSTOMERS
                                        },
                                        onCreateQuotation = {
                                            crmLaunchIntent = CrmLaunchIntent.CREATE_QUOTE
                                            currentDestination = AppDestination.CUSTOMERS
                                        },
                                        onSyncBookings = { jobsViewModel.syncCalendar() },
                                        onNavigateEnquiries = {
                                            currentDestination = AppDestination.MORE
                                            activeMoreSection = MoreSection.ENQUIRIES
                                        },
                                        onNavigateFleet = {
                                            currentDestination = AppDestination.MORE
                                            activeMoreSection = MoreSection.FLEET
                                        },
                                        onNavigateStaff = {
                                            currentDestination = AppDestination.MORE
                                            activeMoreSection = MoreSection.STAFF
                                        },
                                        onNavigateInvoices = {
                                            currentDestination = AppDestination.INVOICES
                                        },
                                        invoices = invoicesState.allInvoices,
                                        onNavigateInvoicesWithStatus = { status ->
                                            invoiceVm.onStatusFilterSelected(status)
                                            currentDestination = AppDestination.INVOICES
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    AppDestination.JOBS -> JobsTab(
                                        state = jobsState,
                                        viewModel = jobsViewModel,
                                        onGoToSignIn = { platformViewModel.openSignInSheet() },
                                        onDownloadCompletionPdf = { jobId, includePhotos ->
                                            val photoQuery = if (includePhotos) "?photos=1" else ""
                                            requestDocumentDownload(
                                                url = "${TrustedOriginPolicy.PRODUCTION_URL}/api/jobs/$jobId/completion-pdf$photoQuery",
                                                mimeType = "application/pdf",
                                                openPrintImmediately = false
                                            )
                                        },
                                        onDownloadInventoryPdf = { jobId ->
                                            requestDocumentDownload(
                                                url = "${TrustedOriginPolicy.PRODUCTION_URL}/api/jobs/$jobId/inventory?format=pdf",
                                                mimeType = "application/pdf",
                                                openPrintImmediately = false
                                            )
                                        },
                                        onDownloadJobSheetPdf = { jobId ->
                                            requestDocumentDownload(
                                                url = "${TrustedOriginPolicy.PRODUCTION_URL}/api/jobs/$jobId/job-sheet",
                                                mimeType = "application/pdf",
                                                openPrintImmediately = false
                                            )
                                        },
                                        permissions = platformState.user?.permissions.orEmpty(),
                                        currentStaffId = platformState.user?.id,
                                        currentStaffName = platformState.user?.name.orEmpty(),
                                        canDispatch = RoleUiPolicy.canDispatch(platformState.user),
                                        availableStaff = platformState.staff,
                                        availableVehicles = platformState.fleet?.vehicles.orEmpty(),
                                        dispatchBoard = platformState.dispatchBoard,
                                        allocationRecs = platformState.allocationRecs,
                                        onRequestRecommendations = platformViewModel::loadAllocationRecommendations,
                                        rateCards = invoicesState.rateCards,
                                        onPreviewInvoicePdf = { invoiceId ->
                                            requestDocumentDownload(
                                                url = "${TrustedOriginPolicy.PRODUCTION_URL}/api/pdf/$invoiceId",
                                                mimeType = "application/pdf",
                                                openPrintImmediately = false
                                            )
                                        },
                                        onVerifyStaffUnlock = { password ->
                                            val user = platformState.user
                                            when {
                                                platformState.demoMode -> null
                                                user == null -> "Sign in required."
                                                !networkMonitor.refreshNow() -> {
                                                    if (authRepository.verifyLocalUnlockPassword(user.id, password)) null
                                                    else "Offline unlock requires your verified staff password."
                                                }
                                                user.isLegacyAdmin || user.email.isBlank() -> {
                                                    when (val res = authRepository.loginAdmin(password)) {
                                                        is com.hfremovalsadelaide.invoices.network.ApiResult.Success -> null
                                                        is com.hfremovalsadelaide.invoices.network.ApiResult.ServerError -> res.message
                                                        is com.hfremovalsadelaide.invoices.network.ApiResult.Forbidden -> res.message
                                                        else -> "Staff authentication failed. Check password and try again."
                                                    }
                                                }
                                                else -> {
                                                    when (val res = authRepository.loginStaff(user.email, password)) {
                                                        is com.hfremovalsadelaide.invoices.network.ApiResult.Success -> null
                                                        is com.hfremovalsadelaide.invoices.network.ApiResult.ServerError -> res.message
                                                        is com.hfremovalsadelaide.invoices.network.ApiResult.Forbidden -> res.message
                                                        else -> "Staff authentication failed. Check password and try again."
                                                    }
                                                }
                                            }
                                        },
                                        requireStaffPasswordOnUnlock = !platformState.demoMode,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    AppDestination.INVOICES -> InvoiceListScreen(
                                        uiState = invoicesState,
                                        savedDocumentsCount = workspaceState.savedDocuments.size,
                                        onRefresh = { isPull -> invoiceVm.loadInvoices(isPullRefresh = isPull) },
                                        onSearchQueryChanged = invoiceVm::onSearchQueryChanged,
                                        onStatusFilterSelected = invoiceVm::onStatusFilterSelected,
                                        onCreateInvoiceClick = { showCreateInvoice = true },
                                        onGoToSignInClick = { platformViewModel.openSignInSheet() },
                                        onDownloadPdfClick = { invoice ->
                                            requestDocumentDownload(
                                                url = "${TrustedOriginPolicy.PRODUCTION_URL}/api/pdf/${invoice.id}",
                                                mimeType = "application/pdf",
                                                openPrintImmediately = false
                                            )
                                        },
                                        onPrintPdfClick = { invoice ->
                                            requestDocumentDownload(
                                                url = "${TrustedOriginPolicy.PRODUCTION_URL}/api/pdf/${invoice.id}?inline",
                                                mimeType = "application/pdf",
                                                openPrintImmediately = true
                                            )
                                        },
                                        onSavedDocumentsClick = { workspaceViewModel.openSavedDocumentsSheet() },
                                        onNavigateBackToWorkspace = { currentDestination = AppDestination.DASHBOARD },
                                        onSelectInvoice = invoiceVm::selectInvoice,
                                        onRecordPayment = invoiceVm::recordPayment,
                                        onConfirmIdenticalPayment = invoiceVm::confirmIdenticalPayment,
                                        onCancelIdenticalPaymentReview = invoiceVm::cancelIdenticalPaymentReview,
                                        onClearPaymentError = invoiceVm::clearPaymentError,
                                        onMarkPaid = invoiceVm::markPaid,
                                        onVoidInvoice = invoiceVm::voidInvoice,
                                        onDuplicateInvoice = invoiceVm::duplicateInvoice,
                                        onQuickInvoiceClick = {
                                            showCreateInvoice = false
                                            showQuickInvoice = true
                                        },
                                        onOpenReconciliation = if (platformState.user?.can("invoices.read") == true) {
                                            {
                                                currentDestination = AppDestination.MORE
                                                activeMoreSection = MoreSection.RECONCILIATION
                                            }
                                        } else null,
                                        onOpenReports = if (platformState.user?.can("reports.read") == true) {
                                            {
                                                currentDestination = AppDestination.MORE
                                                activeMoreSection = MoreSection.ANALYTICS
                                            }
                                        } else null,
                                        canWriteInvoices = RoleUiPolicy.canWriteInvoices(platformState.user),
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    AppDestination.CUSTOMERS -> CustomersScreen(
                                        platformState = platformState,
                                        platformViewModel = platformViewModel,
                                        allJobs = jobsState.snapshot?.jobs.orEmpty(),
                                        allInvoices = invoicesState.allInvoices,
                                        modifier = Modifier.fillMaxSize(),
                                        launchIntent = crmLaunchIntent,
                                        onLaunchIntentConsumed = { crmLaunchIntent = null },
                                        jobsLoaded = jobsState.snapshot != null,
                                        invoicesLoaded = invoicesState.loadState is InvoicesLoadState.Loaded,
                                        onDownloadQuotePdf = { quoteId, revisionId ->
                                            val revSuffix = revisionId?.let { "?revisionId=$it" }.orEmpty()
                                            requestDocumentDownload(
                                                url = "${TrustedOriginPolicy.PRODUCTION_URL}/api/quotes/$quoteId/pdf$revSuffix",
                                                mimeType = "application/pdf",
                                                openPrintImmediately = false
                                            )
                                        },
                                        onOpenConvertedJob = { jobId ->
                                            jobsViewModel.load()
                                            currentDestination = AppDestination.JOBS
                                            jobsViewModel.openJob(jobId)
                                        }
                                    )

                                    AppDestination.MORE -> MoreRouterScreen(
                                        section = activeMoreSection,
                                        platformState = platformState,
                                        platformViewModel = platformViewModel,
                                        onSelectSection = {
                                            if (activeMoreSection == MoreSection.WORKSPACE && it != MoreSection.WORKSPACE) {
                                                platformViewModel.refreshSession()
                                            }
                                            activeMoreSection = it
                                        },
                                        onOpenSettings = { showSettingsSheet = true },
                                        onDownloadCsvExport = {
                                            requestDocumentDownload(
                                                url = "${TrustedOriginPolicy.PRODUCTION_URL}/api/export?format=csv",
                                                mimeType = "text/csv",
                                                openPrintImmediately = false
                                            )
                                        },
                                        onDownloadStatementPdf = { statementId ->
                                            requestDocumentDownload(
                                                url = "${TrustedOriginPolicy.PRODUCTION_URL}/api/timesheets/statements/$statementId/pdf",
                                                mimeType = "application/pdf",
                                                openPrintImmediately = false
                                            )
                                        },
                                        onOpenJob = { jobId ->
                                            currentDestination = AppDestination.JOBS
                                            jobsViewModel.openJob(jobId)
                                        },
                                        assignedJobs = jobsState.snapshot?.jobs.orEmpty(),
                                        onRespondAssignment = { jobId, decision ->
                                            jobsViewModel.respondAssignment(jobId, decision, "")
                                        },
                                        onDownloadDocument = { url, mimeType ->
                                            val fullUrl = if (url.startsWith("http")) url else "${TrustedOriginPolicy.PRODUCTION_URL}$url"
                                            requestDocumentDownload(
                                                url = fullUrl,
                                                mimeType = mimeType,
                                                openPrintImmediately = false
                                            )
                                        },
                                        workspaceContent = {
                                            if (!PreviewDemoRepository.isAvailable) WorkspaceScreen(
                                                viewModel = workspaceViewModel,
                                                isActiveTab = true,
                                                externalReloadSignal = webReloadSignal,
                                                applyNavigationBarPadding = useNavigationRail
                                            )
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        DownloadProgressBanner(
                            visible = workspaceState.isDownloading,
                            statusText = stringResource(id = workspaceState.downloadStatusResId),
                            progress = workspaceState.downloadProgress?.fraction,
                            onCancel = { workspaceViewModel.cancelDownload() },
                            modifier = Modifier.align(Alignment.BottomCenter).zIndex(5f)
                        )
                    }
                }
            }
        }

    }

    if (!platformState.demoMode) WorkspaceDocumentSheets(
        state = workspaceState,
        onDismissActive = workspaceViewModel::dismissActiveDocument,
        onDismissSaved = workspaceViewModel::dismissSavedDocumentsSheet,
        onOpen = { if (!PdfActions.openDocument(context, it)) showDocumentMessage(R.string.error_no_pdf_viewer) },
        onShare = { if (!PdfActions.shareDocument(context, it)) showDocumentMessage(R.string.download_failed_generic) },
        onPrint = ::printDocument
    )

    if (showSettingsSheet) {
        SettingsSheet(
            privacyModeEnabled = privacyModeEnabled,
            onPrivacyModeChange = { appSettings.setPrivacyMode(it) },
            versionName = BuildConfig.VERSION_NAME,
            onDismiss = { showSettingsSheet = false },
            themeMode = themeMode,
            onThemeModeChange = { appSettings.setThemeMode(it) },
            currentUser = platformState.user,
            isDemoMode = platformState.demoMode,
            onSignInClick = { platformViewModel.openSignInSheet() },
            onSignOutClick = {
                if (platformState.demoMode) {
                    triggerExitDemo()
                } else {
                    bypassToWebAuth = false
                    showSettingsSheet = false
                    platformViewModel.logout()
                }
            }
        )
    }

    if (platformState.showSignInSheet) {
        SignInModalSheet(
            busy = platformState.authBusy,
            error = platformState.authError,
            onEnterDemoMode = if (!platformState.demoMode) triggerEnterDemo else null,
            onLoginStaff = { email, pwd ->
                platformViewModel.loginStaff(email, pwd) {
                    jobsViewModel.load()
                    if (RoleUiPolicy.canWriteInvoices(platformViewModel.state.value.user)) invoiceVm.loadInvoices()
                }
            },
            onLoginAdmin = { pwd ->
                platformViewModel.loginAdmin(pwd) {
                    jobsViewModel.load()
                    invoiceVm.loadInvoices()
                }
            },
            onAcceptInvite = { tok, pwd -> platformViewModel.acceptInvite(tok, pwd) { jobsViewModel.load() } },
            onResetPassword = { tok, pwd -> platformViewModel.resetPassword(tok, pwd) },
            onUseLegacyWebLogin = {
                platformViewModel.dismissSignInSheet()
                bypassToWebAuth = !PreviewDemoRepository.isAvailable
                currentDestination = AppDestination.MORE
                activeMoreSection = MoreSection.WORKSPACE
            },
            onDismiss = { platformViewModel.dismissSignInSheet() }
        )
    }
}
