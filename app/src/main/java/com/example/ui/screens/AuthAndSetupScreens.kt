package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.data.onGoogleSignInClicked
import com.example.model.COMPANY_CONTACT
import com.example.model.COMPANY_NAME
import com.example.model.COMPANY_PUBLIC_NAME
import com.example.model.Member
import com.example.model.StaffDirectoryEntry
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.SeagullLogo
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerSoft
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessSoft

@Composable
fun LoginScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_finance_banner) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyDeep)
    ) {
        AsyncImage(
            model = R.drawable.img_finance_banner,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            NavyDeep.copy(alpha = 0.84f),
                            NavyPrimary.copy(alpha = 0.88f),
                            NavyDeep.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SeagullLogo(size = 112.dp)
                Spacer(Modifier.height(20.dp))

                Surface(
                    color = GoldPrimary.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "SECURE OFFICE PORTAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldBright,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = COMPANY_NAME,
                    style = MaterialTheme.typography.headlineLarge,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = COMPANY_PUBLIC_NAME,
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldSoft,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Contact: $COMPANY_CONTACT",
                    style = MaterialTheme.typography.labelSmall,
                    color = PureWhite.copy(alpha = 0.8f)
                )

                Spacer(Modifier.height(32.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, GoldBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.VerifiedUser, null, tint = NavyDeep, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Authorized Staff Sign-In",
                                style = MaterialTheme.typography.titleMedium,
                                color = NavyDeep
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Sign in securely with your Google account. First-time Owner sets up Admin & 5 employee roles cleanly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(18.dp))

                        Button(
                            onClick = {
                                errorMsg = null
                                isLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMsg = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isLoading = false }
                                )
                            },
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("google_sign_in_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldPrimary,
                                contentColor = NavyDeep
                            )
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = NavyDeep,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Icon(Icons.Default.Lock, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Sign in with Google",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (!errorMsg.isNullOrBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                color = StatusDangerSoft,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMsg!!,
                                    color = StatusDanger,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Vehicle Mortgage · Property Lock & Key · Personal · Private Finance",
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldSoft.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun FirstTimeSetupScreen(
    email: String,
    defaultName: String,
    busy: Boolean,
    error: String?,
    onCompleteSetup: (
        ownerFullName: String,
        ownerUsername: String,
        ownerPhone: String,
        orgName: String,
        publicName: String,
        contactPhone: String,
        startHour: Int,
        startMinute: Int
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var ownerFullName by remember { mutableStateOf(defaultName.ifBlank { COMPANY_PUBLIC_NAME }) }
    var ownerUsername by remember { mutableStateOf("owner_admin") }
    var ownerPhone by remember { mutableStateOf(COMPANY_CONTACT) }
    var orgName by remember { mutableStateOf(COMPANY_NAME) }
    var publicName by remember { mutableStateOf(COMPANY_PUBLIC_NAME) }
    var contactPhone by remember { mutableStateOf(COMPANY_CONTACT) }
    var startHour by remember { mutableStateOf("10") }
    var startMinute by remember { mutableStateOf("00") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 560.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SeagullLogo(size = 56.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    StatusPill("FIRST-TIME SETUP", GoldDeep, GoldSoft)
                    Spacer(Modifier.height(4.dp))
                    Text("Claim Owner / Admin 1", style = MaterialTheme.typography.headlineLarge, color = NavyDeep)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "You are initializing the secure cloud workspace for Seagull Enterprises Private Finance using $email. After claiming Admin 1, you can add Admin 2 (Sir) and all 5 Employee accounts inside Employee Management.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(18.dp))

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Owner / Admin 1 Profile", style = MaterialTheme.typography.titleMedium, color = NavyDeep)
                    OutlinedTextField(
                        value = ownerFullName,
                        onValueChange = { ownerFullName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("setup_owner_name")
                    )
                    OutlinedTextField(
                        value = ownerUsername,
                        onValueChange = { ownerUsername = it },
                        label = { Text("Staff Username / Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("setup_owner_username")
                    )
                    OutlinedTextField(
                        value = ownerPhone,
                        onValueChange = { ownerPhone = it },
                        label = { Text("Mobile Number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(4.dp))
                    Text("Company Letterhead Details", style = MaterialTheme.typography.titleMedium, color = NavyDeep)
                    OutlinedTextField(
                        value = orgName,
                        onValueChange = { orgName = it },
                        label = { Text("Company Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = publicName,
                        onValueChange = { publicName = it },
                        label = { Text("Public Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it },
                        label = { Text("Office Contact") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = startHour,
                            onValueChange = { startHour = it.filter(Char::isDigit).take(2) },
                            label = { Text("Office Start Hr (24h)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = startMinute,
                            onValueChange = { startMinute = it.filter(Char::isDigit).take(2) },
                            label = { Text("Start Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!error.isNullOrBlank()) {
                        Surface(color = StatusDangerSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(error, color = StatusDanger, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    PrimaryGoldButton(
                        text = if (busy) "Initializing Workspace..." else "Complete Owner Setup",
                        icon = Icons.Default.AdminPanelSettings,
                        enabled = !busy,
                        onClick = {
                            onCompleteSetup(
                                ownerFullName,
                                ownerUsername,
                                ownerPhone,
                                orgName,
                                publicName,
                                contactPhone,
                                startHour.toIntOrNull() ?: 10,
                                startMinute.toIntOrNull() ?: 0
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("complete_setup_button")
                    )

                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Logout, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Switch Google Account")
                    }
                }
            }
        }
    }
}

@Composable
fun ClaimInviteScreen(
    invite: StaffDirectoryEntry,
    busy: Boolean,
    error: String?,
    onClaim: () -> Unit,
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(1.dp, GoldBorder)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SeagullLogo(size = 68.dp)
                StatusPill("AUTHORIZED INVITE", StatusSuccess, StatusSuccessSoft)
                Text("Welcome, ${invite.fullName}", style = MaterialTheme.typography.headlineLarge, color = NavyDeep, textAlign = TextAlign.Center)
                Text(
                    "Role: ${invite.role} · ${invite.staffCode}\nEmail: ${invite.email}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (invite.fieldEmployee) {
                    StatusPill("Field Marketing Access Enabled", GoldDeep, GoldSoft)
                }
                if (!error.isNullOrBlank()) {
                    Text(error, color = StatusDanger, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(6.dp))
                PrimaryGoldButton(
                    text = if (busy) "Activating..." else "Activate My Staff Account",
                    icon = Icons.Default.CheckCircle,
                    enabled = !busy,
                    onClick = onClaim,
                    modifier = Modifier.fillMaxWidth().testTag("claim_invite_button")
                )
                OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                    Text("Sign Out")
                }
            }
        }
    }
}

@Composable
fun PendingAccessScreen(
    email: String,
    deactivatedMember: Member? = null,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(1.dp, GoldBorder)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SeagullLogo(size = 64.dp)
                StatusPill(
                    if (deactivatedMember != null) "ACCOUNT DEACTIVATED" else "ACCESS PENDING",
                    StatusDanger,
                    StatusDangerSoft
                )
                Text(
                    if (deactivatedMember != null) "Your account is currently deactivated." else "Contact Owner / Admin",
                    style = MaterialTheme.typography.headlineMedium,
                    color = NavyDeep,
                    textAlign = TextAlign.Center
                )
                Text(
                    if (deactivatedMember != null)
                        "Please reach out to $COMPANY_PUBLIC_NAME ($COMPANY_CONTACT) to reactivate your access."
                    else
                        "Ask Admin 1 or Admin 2 (Sir) to add this verified Google email inside Employee Management, then tap Refresh:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Surface(
                    color = GoldSoft,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(email, style = MaterialTheme.typography.labelSmall, color = NavyDeep)
                        OutlinedButton(onClick = { clipboard.setText(AnnotatedString(email)) }) {
                            Icon(Icons.Default.ContentCopy, "Copy email", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                PrimaryGoldButton(
                    text = "Refresh Access",
                    icon = Icons.Default.Refresh,
                    onClick = onRefresh,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Logout, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}
