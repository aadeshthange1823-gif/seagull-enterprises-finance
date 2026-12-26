package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.DateUtils
import com.example.data.SeagullRepository
import com.example.data.attemptAutoSignIn
import com.example.data.performSignOut
import com.example.model.AppLanguage
import com.example.model.EnquiryStatus
import com.example.model.FinanceCategory
import com.example.model.LocalizedLabels
import com.example.model.Member
import com.example.model.OrgConfig
import com.example.ui.components.SeagullLogo
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AgreementDraftScreen
import com.example.ui.screens.AgreementPreviewScreen
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.BackupAndAuditScreen
import com.example.ui.screens.ClaimInviteScreen
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.CustomerManagementScreen
import com.example.ui.screens.EmployeeDashboardScreen
import com.example.ui.screens.EmployeeManagementScreen
import com.example.ui.screens.EnquiryScreen
import com.example.ui.screens.FirstTimeSetupScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MarketingVisitDetailScreen
import com.example.ui.screens.MarketingVisitsScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PaymentManagementScreen
import com.example.ui.screens.PendingAccessScreen
import com.example.ui.screens.ReceiptDetailScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.state.AppRoute
import com.example.ui.state.SeagullViewModel
import com.example.ui.state.SessionState
import com.example.ui.state.SessionViewModel
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SeagullFinanceTheme
import com.example.util.ExportUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SeagullFinanceTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var autoSignInChecked by remember { mutableStateOf(currentUser != null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    autoSignInChecked = true
                },
                onUnauthenticated = { autoSignInChecked = true },
                scope = scope
            )
        }
    }

    val doSignOut: () -> Unit = {
        performSignOut(credentialManager, scope) {
            currentUser = null
        }
    }

    val user = currentUser
    when {
        user == null && !autoSignInChecked -> SplashLoadingView("Checking secure session...")
        user == null -> LoginScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        else -> {
            key(user.uid) {
                AuthenticatedSessionHost(
                    uid = user.uid,
                    email = user.email.orEmpty(),
                    displayName = user.displayName.orEmpty(),
                    onSignOut = doSignOut
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedSessionHost(
    uid: String,
    email: String,
    displayName: String,
    onSignOut: () -> Unit
) {
    val sessionVm: SessionViewModel = viewModel(
        key = "session_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                SessionViewModel(SeagullRepository(db), uid, email, displayName)
            }
        }
    )

    val state by sessionVm.sessionState.collectAsStateWithLifecycle()
    val busy by sessionVm.actionBusy.collectAsStateWithLifecycle()
    val err by sessionVm.actionError.collectAsStateWithLifecycle()

    when (val s = state) {
        SessionState.Loading -> SplashLoadingView("Loading workspace & permissions...")
        is SessionState.NeedsFirstTimeSetup -> FirstTimeSetupScreen(
            email = s.email,
            defaultName = s.displayName,
            busy = busy,
            error = err,
            onCompleteSetup = { ownerName, ownerUser, ownerPhone, orgName, pubName, phone, sh, sm ->
                sessionVm.completeFirstTimeSetup(ownerName, ownerUser, ownerPhone, orgName, pubName, phone, sh, sm)
            },
            onSignOut = onSignOut
        )
        is SessionState.CanClaimInvite -> ClaimInviteScreen(
            invite = s.invite,
            busy = busy,
            error = err,
            onClaim = { sessionVm.claimInvite(s.invite) },
            onSignOut = onSignOut
        )
        is SessionState.PendingAccess -> PendingAccessScreen(
            email = s.email,
            onRefresh = { sessionVm.refreshSession() },
            onSignOut = onSignOut
        )
        is SessionState.Deactivated -> PendingAccessScreen(
            email = s.member.email,
            deactivatedMember = s.member,
            onRefresh = { sessionVm.refreshSession() },
            onSignOut = onSignOut
        )
        is SessionState.Error -> PendingAccessScreen(
            email = email,
            onRefresh = { sessionVm.refreshSession() },
            onSignOut = onSignOut
        )
        is SessionState.Active -> MainAppShell(
            member = s.member,
            initialOrgConfig = s.orgConfig,
            onSignOut = onSignOut
        )
    }
}

private data class NavTab(val route: AppRoute, val label: String, val icon: ImageVector)

@Composable
private fun MainAppShell(
    member: Member,
    initialOrgConfig: OrgConfig?,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val vm: SeagullViewModel = viewModel(
        key = "main_${member.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                SeagullViewModel(SeagullRepository(db), member, initialOrgConfig)
            }
        }
    )

    val language by vm.language.collectAsStateWithLifecycle()
    val labels = remember(language) { LocalizedLabels(language == AppLanguage.MARATHI) }
    val orgConfig by vm.orgConfig.collectAsStateWithLifecycle()
    val members by vm.members.collectAsStateWithLifecycle()
    val staffDirectory by vm.staffDirectory.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val drafts by vm.drafts.collectAsStateWithLifecycle()
    val agreements by vm.agreements.collectAsStateWithLifecycle()
    val attendance by vm.attendance.collectAsStateWithLifecycle()
    val visits by vm.marketingVisits.collectAsStateWithLifecycle()
    val enquiries by vm.enquiries.collectAsStateWithLifecycle()
    val payments by vm.payments.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val backups by vm.backups.collectAsStateWithLifecycle()
    val pendingPreview by vm.pendingPreview.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        vm.messages.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    val backStack = remember { mutableStateListOf<AppRoute>(AppRoute.Dashboard) }
    val currentRoute = backStack.lastOrNull() ?: AppRoute.Dashboard
    val pushRoute: (AppRoute) -> Unit = { target ->
        if (currentRoute != target) backStack.add(target)
    }
    val selectTab: (AppRoute) -> Unit = { target ->
        backStack.clear()
        backStack.add(target)
    }
    val popRoute: () -> Unit = {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    val topTabs = remember(labels) {
        listOf(
            NavTab(AppRoute.Dashboard, "Home", Icons.Default.Dashboard),
            NavTab(AppRoute.Customers, "Customers", Icons.Default.People),
            NavTab(AppRoute.MarketingVisits, "Marketing", Icons.Default.Storefront),
            NavTab(AppRoute.Attendance, "Attendance", Icons.Default.AccessTime),
            NavTab(AppRoute.MoreHub, "More", Icons.Default.Menu)
        )
    }
    val isTopTab = topTabs.any { it.route == currentRoute }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (!useRail && isTopTab) {
                    NavigationBar(
                        containerColor = NavyDeep,
                        contentColor = PureWhite,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NavyDeep,
                                    selectedTextColor = GoldBright,
                                    indicatorColor = GoldBright,
                                    unselectedIconColor = PureWhite.copy(alpha = 0.72f),
                                    unselectedTextColor = PureWhite.copy(alpha = 0.72f)
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail(containerColor = NavyDeep, contentColor = PureWhite) {
                        Spacer(Modifier.height(16.dp))
                        SeagullLogo(size = 40.dp)
                        Spacer(Modifier.height(16.dp))
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NavyDeep,
                                    selectedTextColor = GoldBright,
                                    indicatorColor = GoldBright,
                                    unselectedIconColor = PureWhite.copy(alpha = 0.72f),
                                    unselectedTextColor = PureWhite.copy(alpha = 0.72f)
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Box(modifier = Modifier.fillMaxSize().widthIn(max = 840.dp)) {
                        when (val route = currentRoute) {
                            AppRoute.Dashboard -> {
                                if (vm.isAdmin) {
                                    AdminDashboardScreen(
                                        labels = labels,
                                        member = member,
                                        orgConfig = orgConfig,
                                        customers = customers,
                                        enquiries = enquiries,
                                        agreements = agreements,
                                        payments = payments,
                                        attendance = attendance,
                                        visits = visits,
                                        notifications = notifications,
                                        staffDirectory = staffDirectory,
                                        onNavigate = pushRoute
                                    )
                                } else {
                                    val todayAtt = attendance.firstOrNull {
                                        it.employeeUid == member.uid && it.dateKey == DateUtils.todayKey()
                                    }
                                    EmployeeDashboardScreen(
                                        labels = labels,
                                        member = member,
                                        orgConfig = orgConfig,
                                        todayAttendance = todayAtt,
                                        myVisits = visits,
                                        myEnquiries = enquiries,
                                        myPayments = payments,
                                        notifications = notifications,
                                        onMarkIn = { vm.markIn() },
                                        onMarkOut = { vm.markOut(todayAtt) },
                                        onNavigate = pushRoute
                                    )
                                }
                            }

                            AppRoute.Customers -> CustomerManagementScreen(
                                labels = labels,
                                isAdmin = vm.isAdmin,
                                customers = customers,
                                onSaveCustomer = vm::saveCustomer,
                                onDeleteCustomer = vm::deleteCustomer,
                                onOpenCustomer = { pushRoute(AppRoute.CustomerDetail(it.id)) }
                            )

                            is AppRoute.CustomerDetail -> {
                                val customer = customers.firstOrNull { it.id == route.customerId }
                                if (customer != null) {
                                    CustomerDetailScreen(
                                        customer = customer,
                                        agreements = agreements,
                                        payments = payments,
                                        canCreateAgreement = vm.isAdmin || member.canGenerateAgreement,
                                        onBack = popRoute,
                                        onCreateAgreement = { pushRoute(AppRoute.AgreementDraft) },
                                        onRecordPayment = { pushRoute(AppRoute.Payments) },
                                        onOpenReceipt = { pushRoute(AppRoute.ReceiptDetail(it.id)) },
                                        onExportAgreementPdf = { agr ->
                                            ExportUtils.generateAgreementPdf(context, agr)
                                                .onSuccess { ExportUtils.shareFile(context, it, "application/pdf", "Share Agreement PDF") }
                                                .onFailure { vm.emitMessage(it.message ?: "PDF export failed") }
                                        }
                                    )
                                } else {
                                    popRoute()
                                }
                            }

                            AppRoute.Enquiries -> EnquiryScreen(
                                labels = labels,
                                isAdmin = vm.isAdmin,
                                enquiries = enquiries,
                                members = members,
                                onBack = popRoute,
                                onAddEnquiry = vm::saveEnquiry,
                                onUpdateStatus = vm::updateEnquiryStatus,
                                onConvertToCustomer = { enq ->
                                    vm.saveCustomer(
                                        existingId = null,
                                        fullName = enq.customerName,
                                        mobile = enq.mobile,
                                        address = "Converted from Enquiry",
                                        vehicleNumber = "",
                                        vehicleDetails = "",
                                        category = FinanceCategory.fromRaw(enq.serviceCategory),
                                        notes = enq.notes
                                    )
                                    vm.updateEnquiryStatus(enq, EnquiryStatus.CONVERTED, enq.notes, enq.followUpDateKey)
                                },
                                onDelete = vm::deleteEnquiry
                            )

                            AppRoute.AgreementDraft -> AgreementDraftScreen(
                                isAdmin = vm.isAdmin,
                                canGenerateAgreement = vm.isAdmin || member.canGenerateAgreement,
                                drafts = drafts,
                                customers = customers,
                                agreements = agreements,
                                onBack = popRoute,
                                onSaveDraft = { id, title, cat, body -> vm.saveDraft(id, title, cat, body) },
                                onOpenPreview = { payload ->
                                    vm.setPendingPreview(payload)
                                    pushRoute(AppRoute.AgreementPreview)
                                },
                                onNotify = vm::emitMessage
                            )

                            AppRoute.AgreementPreview -> {
                                val payload = pendingPreview
                                if (payload != null) {
                                    AgreementPreviewScreen(
                                        payload = payload,
                                        busy = busy,
                                        onBack = popRoute,
                                        onSaveAgreement = vm::saveGeneratedAgreement,
                                        onNotify = vm::emitMessage
                                    )
                                } else {
                                    popRoute()
                                }
                            }

                            AppRoute.Attendance -> AttendanceScreen(
                                labels = labels,
                                member = member,
                                isAdmin = vm.isAdmin,
                                records = attendance,
                                onBack = if (backStack.size > 1) popRoute else null,
                                onMarkIn = vm::markIn,
                                onMarkOut = vm::markOut,
                                onCorrect = vm::correctAttendance,
                                onNotify = vm::emitMessage
                            )

                            AppRoute.MarketingVisits -> MarketingVisitsScreen(
                                labels = labels,
                                member = member,
                                isAdmin = vm.isAdmin,
                                visits = visits,
                                onBack = if (backStack.size > 1) popRoute else null,
                                onSaveVisit = vm::saveMarketingVisit,
                                onOpenVisitDetail = { pushRoute(AppRoute.MarketingVisitDetail(it.id)) },
                                onNotify = vm::emitMessage
                            )

                            is AppRoute.MarketingVisitDetail -> {
                                val visit = visits.firstOrNull { it.id == route.visitId }
                                if (visit != null) {
                                    val canEdit = vm.isAdmin || (visit.employeeUid == member.uid && member.canEditOwnVisits)
                                    MarketingVisitDetailScreen(
                                        visit = visit,
                                        isAdmin = vm.isAdmin,
                                        canEdit = canEdit,
                                        onBack = popRoute,
                                        onEdit = vm::saveMarketingVisit,
                                        onDelete = { v -> vm.deleteMarketingVisit(v) { popRoute() } },
                                        onNotify = vm::emitMessage
                                    )
                                } else {
                                    popRoute()
                                }
                            }

                            AppRoute.Payments -> PaymentManagementScreen(
                                labels = labels,
                                isAdmin = vm.isAdmin,
                                payments = payments,
                                customers = customers,
                                onBack = popRoute,
                                onRecordPayment = vm::recordPayment,
                                onVerifyPayment = vm::verifyPayment,
                                onDeletePayment = vm::deletePayment,
                                onOpenReceipt = { pushRoute(AppRoute.ReceiptDetail(it.id)) }
                            )

                            is AppRoute.ReceiptDetail -> {
                                val payment = payments.firstOrNull { it.id == route.paymentId }
                                if (payment != null) {
                                    ReceiptDetailScreen(
                                        payment = payment,
                                        onBack = popRoute,
                                        onNotify = vm::emitMessage
                                    )
                                } else {
                                    popRoute()
                                }
                            }

                            AppRoute.Reports -> ReportsScreen(
                                labels = labels,
                                customers = customers,
                                attendance = attendance,
                                visits = visits,
                                enquiries = enquiries,
                                payments = payments,
                                agreements = agreements,
                                onBack = popRoute,
                                onNotify = vm::emitMessage
                            )

                            AppRoute.Notifications -> NotificationsScreen(
                                labels = labels,
                                notifications = notifications,
                                onMarkRead = vm::markNotificationRead,
                                onBack = popRoute
                            )

                            AppRoute.Employees -> {
                                if (vm.isAdmin) {
                                    EmployeeManagementScreen(
                                        labels = labels,
                                        staffDirectory = staffDirectory,
                                        onBack = popRoute,
                                        onSaveStaff = vm::upsertStaff,
                                        onDeleteStaff = vm::deleteStaff
                                    )
                                } else {
                                    popRoute()
                                }
                            }

                            AppRoute.Backup -> {
                                if (vm.isAdmin) {
                                    BackupAndAuditScreen(
                                        labels = labels,
                                        backups = backups,
                                        auditLogs = auditLogs,
                                        onBack = popRoute,
                                        onExportBackup = vm::exportBackup,
                                        onRestoreBackup = vm::restoreBackup,
                                        onNotify = vm::emitMessage
                                    )
                                } else {
                                    popRoute()
                                }
                            }

                            AppRoute.Settings -> SettingsScreen(
                                labels = labels,
                                member = member,
                                orgConfig = orgConfig,
                                language = language,
                                onLanguageChange = vm::setLanguage,
                                onUpdateOrg = vm::updateOrgSettings,
                                onSignOut = onSignOut,
                                onBack = popRoute
                            )

                            AppRoute.MoreHub -> MoreHubScreen(
                                labels = labels,
                                isAdmin = vm.isAdmin,
                                member = member,
                                unreadAlerts = notifications.count { !it.read },
                                onNavigate = pushRoute
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplashLoadingView(message: String) {
    Box(
        modifier = Modifier.fillMaxSize().background(NavyDeep),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SeagullLogo(size = 86.dp)
            Spacer(Modifier.height(18.dp))
            CircularProgressIndicator(color = GoldBright)
            Spacer(Modifier.height(12.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = GoldSoft)
        }
    }
}
