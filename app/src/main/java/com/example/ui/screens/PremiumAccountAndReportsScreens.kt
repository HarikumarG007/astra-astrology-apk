package com.example.ui.screens

import android.app.Activity
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.firebase.AuthAccountManager
import com.example.firebase.PremiumReportDoc
import com.example.model.CompleteJathakamReport
import com.example.network.BackendReportSummary
import com.example.payment.DistributionBillingChannel
import com.example.viewmodel.PremiumCheckoutUiState
import com.example.viewmodel.PremiumReportViewModel
import com.example.viewmodel.ReportsUiState
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Auth-gated Account & Google Sign-In card implementing Jetpack Credential Manager
 * (`GetSignInWithGoogleOption`) with explicit cancellation handling and email status display.
 */
@Composable
fun PremiumAuthAccountCard(
    currentUser: FirebaseUser?,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onSignOutRequested: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (currentUser == null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                    Column {
                        Text(
                            text = "അക്കൗണ്ട് ലോഗിൻ (Account Sign-In)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "₹99 പൂർണ്ണ ജാതക PDF റിപ്പോർട്ട് വാങ്ങാനും ഇമെയിൽ ഡെലിവറിക്കും My Reports ആക്സസിനുമായി Google വഴി സൈൻ ഇൻ ചെയ്യുക.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (authError != null) {
                    Text(
                        text = authError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(
                    onClick = {
                        authError = null
                        isLoading = true
                        AuthAccountManager.onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = { user ->
                                isLoading = false
                                onAuthSuccess(user)
                            },
                            onAuthError = { err ->
                                isLoading = false
                                authError = err
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_google_sign_in")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign in with Google", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = currentUser.displayName?.ifBlank { "Astra Member" } ?: "Astra Member",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = currentUser.email ?: "Email linked to UID",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = if (currentUser.isEmailVerified) Icons.Default.Verified else Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (currentUser.isEmailVerified) "Email Verified • UID സജീവം" else "UID സജീവം",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            AuthAccountManager.signOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignOutRequested
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_sign_out_account")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Logout")
                    }
                }
            }
        }
    }
}

@Composable
fun PremiumReportCheckoutGateScreen(
    currentUser: FirebaseUser?,
    report: CompleteJathakamReport,
    premiumViewModel: PremiumReportViewModel?,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onSignOutRequested: () -> Unit,
    onOpenMyReports: () -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        MoreScreenHeader("പൂർണ്ണ ജാതക റിപ്പോർട്ട് (₹99 PDF)", onBack)

        if (currentUser == null || premiumViewModel == null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("premium_checkout_unauth_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    FreeHoroscopePreviewCard(report = report)
                }
                item {
                    PremiumFeatureShowcaseCard()
                }
                item {
                    PremiumAuthAccountCard(
                        currentUser = null,
                        onAuthSuccess = onAuthSuccess,
                        onSignOutRequested = onSignOutRequested
                    )
                }
            }
        } else {
            PremiumAuthenticatedCheckoutBody(
                user = currentUser,
                report = report,
                viewModel = premiumViewModel,
                onSignOutRequested = onSignOutRequested,
                onOpenMyReports = onOpenMyReports
            )
        }
    }
}

@Composable
private fun FreeHoroscopePreviewCard(report: CompleteJathakamReport) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "സൗജന്യ ജാതക പ്രിവ്യൂ (Free Preview)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${report.birthData.name} • ${report.birthData.formattedDate} • ${report.birthData.formattedTimeAmPm}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "സ്ഥലം: ${report.birthData.placeNameMalayalam} | ലഗ്നം: ${report.lagnaRashi.malayalamName} | ചന്ദ്രരാശി: ${report.chandraRashi.malayalamName} | നക്ഷത്രം: ${report.janmaNakshatra.malayalamName} (${report.janmaPada})",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "നിലവിലെ മഹാദശ: ${report.currentMahadasha.lord.malayalamName} • അപഹാരം: ${report.currentAntardasha.antardashaLord.malayalamName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PremiumFeatureShowcaseCard() {
    val features = listOf(
        "A4 പോർട്രെയ്റ്റ് കേരള-ശൈലി 14-അദ്ധ്യായ മലയാളം PDF റിപ്പോർട്ട്",
        "കവർ പേജ്, ലോഗോ, Report ID, പേജ് നമ്പറുകൾ & ഉള്ളടക്ക പട്ടിക",
        "രാശിചക്രം (D1) & നവാംശക ചക്രം (D9) വ്യക്തമായ ഗ്രിഡ് ചാർട്ടുകൾ",
        "സൂര്യൻ മുതൽ കേതു വരെയുള്ള 9 ഗ്രഹങ്ങളുടെ ഡിഗ്രി, നക്ഷത്രം & ഷഡ്ബല പട്ടിക",
        "12 ഭാവങ്ങളുടെയും (ദ്വാദശ ഭാവങ്ങൾ) വിശദമായ മലയാളം ഫലങ്ങൾ",
        "യഥാർത്ഥ ഗണിതപ്രകാരം തെളിഞ്ഞ യോഗങ്ങളും ദോഷവിചിന്തനവും",
        "വിംശോത്തരി മഹാദശ & അന്തർദശ (തീയതികളും വിശദീകരണവും സഹിതം)",
        "തൊഴിൽ, വിദ്യാഭ്യാസം, സർക്കാർ ജോലി, PSC / KAS സാധ്യതകൾ",
        "വിവാഹം, പങ്കാളി, ധന-സ്വത്ത്, ഭൂത-വർത്തമാന-ഭാവിക്കാല ഗോചര വിശകലനം",
        "പരമ്പരാഗത പരിഹാര മാർഗ്ഗങ്ങൾ, ഓട്ടോമാറ്റിക് ഇമെയിൽ ഡെലിവറി & എന്റെ റിപ്പോർട്ടുകൾ"
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "പൂർണ്ണ ജാതക റിപ്പോർട്ട്",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "₹99",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            features.forEach { feat ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier
                            .size(18.dp)
                            .padding(top = 2.dp)
                    )
                    Text(text = feat, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun PremiumAuthenticatedCheckoutBody(
    user: FirebaseUser,
    report: CompleteJathakamReport,
    viewModel: PremiumReportViewModel,
    onSignOutRequested: () -> Unit,
    onOpenMyReports: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    val checkoutState by viewModel.checkoutState.collectAsStateWithLifecycle()
    val billingChannel by viewModel.billingChannel.collectAsStateWithLifecycle()
    val previewPair by viewModel.activePreviewPdf.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    var pendingSaveFile by remember { mutableStateOf<File?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destUri ->
        val src = pendingSaveFile
        if (destUri != null && src != null && src.exists()) {
            scope.launch(Dispatchers.IO) {
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    src.inputStream().use { input -> input.copyTo(out) }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("premium_checkout_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            PremiumAuthAccountCard(
                currentUser = user,
                onAuthSuccess = { },
                onSignOutRequested = onSignOutRequested
            )
        }
        item { FreeHoroscopePreviewCard(report = report) }
        item { PremiumFeatureShowcaseCard() }

        // Distribution channel switcher (Direct APK Razorpay vs Google Play Billing adapter)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "പേയ്‌മെന്റ് ചാനൽ (Payment Channel)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    DistributionBillingChannel.entries.forEach { ch ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RadioButton(
                                selected = billingChannel == ch,
                                onClick = { viewModel.selectBillingChannel(ch) }
                            )
                            Text(
                                text = ch.labelMal,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Checkout status and primary Pay ₹99 CTA
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (actionMessage != null) {
                        Text(
                            text = actionMessage!!,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    when (val state = checkoutState) {
                        is PremiumCheckoutUiState.Idle -> {
                            Button(
                                onClick = { viewModel.startPremiumCheckout(activity, user, report) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("btn_pay_99_premium_report")
                            ) {
                                Icon(Icons.Default.LockOpen, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("₹99 നൽകി റിപ്പോർട്ട് നേടുക", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        }
                        is PremiumCheckoutUiState.CreatingOrder -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp))
                                Text("ഓർഡർ തയ്യാറാക്കുന്നു... ദയവായി കാത്തിരിക്കുക.")
                            }
                        }
                        is PremiumCheckoutUiState.AwaitingGateway -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp))
                                Text("പേയ്‌മെന്റ് ഗേറ്റ്‌വേ (${state.orderId}) തുറക്കുന്നു...")
                            }
                        }
                        is PremiumCheckoutUiState.PaymentSuccessVerifying -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "പേയ്മെന്റ് വിജയകരമായി പൂർത്തിയായി!",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                                    Text("നിങ്ങളുടെ ജാതക റിപ്പോർട്ട് തയ്യാറാക്കുന്നു. ദയവായി കാത്തിരിക്കുക.")
                                }
                            }
                        }
                        is PremiumCheckoutUiState.PreparingReport -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "പേയ്മെന്റ് വിജയകരമായി പൂർത്തിയായി!",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                                    Text("നിങ്ങളുടെ ജാതക റിപ്പോർട്ട് തയ്യാറാക്കുന്നു. ദയവായി കാത്തിരിക്കുക.")
                                }
                            }
                        }
                        is PremiumCheckoutUiState.ReportReady -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "നിങ്ങളുടെ പൂർണ്ണ ജാതക റിപ്പോർട്ട് തയ്യാറാണ്!",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("txt_premium_report_ready")
                                )
                                Text(
                                    text = "റിപ്പോർട്ട് ഐഡി: ${state.reportId} • ഇമെയിൽ സ്റ്റാറ്റസ്: ${state.emailStatus}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.viewReportPdf(context, state.reportId, report) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("btn_view_premium_pdf")
                                    ) {
                                        Text("PDF കാണുക", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.preparePdfForDownload(context, state.reportId) { file ->
                                                pendingSaveFile = file
                                                savePdfLauncher.launch("Astra_Report_${state.reportId}.pdf")
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("btn_download_premium_pdf")
                                    ) {
                                        Text("PDF ഡൗൺലോഡ് ചെയ്യുക", fontWeight = FontWeight.Bold)
                                    }
                                }
                                TextButton(onClick = { viewModel.resetCheckoutState() }) {
                                    Text("മറ്റൊരു ജാതക റിപ്പോർട്ട് കൂടി നേടുക")
                                }
                            }
                        }
                        is PremiumCheckoutUiState.Error -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = state.message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Button(
                                    onClick = { viewModel.startPremiumCheckout(activity, user, report) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("btn_pay_99_premium_report")
                                ) {
                                    Text("₹99 നൽകി റിപ്പോർട്ട് നേടുക (വീണ്ടും ശ്രമിക്കുക)", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    OutlinedButton(
                        onClick = onOpenMyReports,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_open_my_reports_from_checkout")
                    ) {
                        Icon(Icons.Default.FolderShared, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("എന്റെ റിപ്പോർട്ടുകൾ തുറക്കുക (My Reports)", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Inline PDF preview pages if opened
        val preview = previewPair
        if (preview != null && preview.second.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "റിപ്പോർട്ട് പ്രിവ്യൂ (${preview.second.size} പേജുകൾ)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = { viewModel.closePreview() }) {
                        Text("പ്രിവ്യൂ അടയ്ക്കുക")
                    }
                }
            }
            items(preview.second.indices.toList()) { idx ->
                PdfPreviewPageCard(pageIndex = idx, totalPages = preview.second.size, bitmap = preview.second[idx])
            }
        }
    }
}

@Composable
fun MyReportsDashboardScreen(
    currentUser: FirebaseUser?,
    premiumViewModel: PremiumReportViewModel?,
    activeHoroscopeReport: CompleteJathakamReport,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onSignOutRequested: () -> Unit,
    onGoToCheckout: () -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        MoreScreenHeader("എന്റെ റിപ്പോർട്ടുകൾ (My Reports)", onBack)

        if (currentUser == null || premiumViewModel == null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("my_reports_unauth_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    PremiumAuthAccountCard(
                        currentUser = null,
                        onAuthSuccess = onAuthSuccess,
                        onSignOutRequested = onSignOutRequested
                    )
                }
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "നിങ്ങൾ വാങ്ങിയ റിപ്പോർട്ടുകൾ സുരക്ഷിതമായി ക്ലൗഡിൽ സൂക്ഷിച്ചിരിക്കുന്നു",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "വീണ്ടും ലോഗിൻ ചെയ്യുമ്പോൾ പണം നൽകാതെ തന്നെ നിങ്ങളുടെ പഴയ PDF റിപ്പോർട്ടുകൾ കാണാനും ഡൗൺലോഡ് ചെയ്യാനും ഇമെയിലിലേക്ക് വീണ്ടും അയയ്ക്കാനും സാധിക്കും.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        } else {
            MyReportsAuthenticatedContent(
                user = currentUser,
                viewModel = premiumViewModel,
                activeHoroscopeReport = activeHoroscopeReport,
                onSignOutRequested = onSignOutRequested,
                onGoToCheckout = onGoToCheckout
            )
        }
    }
}

@Composable
private fun MyReportsAuthenticatedContent(
    user: FirebaseUser,
    viewModel: PremiumReportViewModel,
    activeHoroscopeReport: CompleteJathakamReport,
    onSignOutRequested: () -> Unit,
    onGoToCheckout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val firestoreState by viewModel.reportsState.collectAsStateWithLifecycle()
    val backendReports by viewModel.backendReports.collectAsStateWithLifecycle()
    val previewPair by viewModel.activePreviewPdf.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    var pendingSaveFile by remember { mutableStateOf<File?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destUri ->
        val src = pendingSaveFile
        if (destUri != null && src != null && src.exists()) {
            scope.launch(Dispatchers.IO) {
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    src.inputStream().use { input -> input.copyTo(out) }
                }
            }
        }
    }

    val mergedList: List<BackendReportSummary> = remember(firestoreState, backendReports) {
        val fsItems = (firestoreState as? ReportsUiState.Success<List<PremiumReportDoc>>)?.data.orEmpty().map { doc ->
            val dateStr = doc.createdAt?.toDate()?.let {
                SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.US).format(it)
            } ?: "Just now"
            BackendReportSummary(
                reportId = doc.reportId.ifBlank { doc.id },
                orderId = doc.orderId,
                reportName = doc.reportName.ifBlank { "പൂർണ്ണ ജാതക റിപ്പോർട്ട്" },
                userName = doc.userName.ifBlank { user.displayName ?: "User" },
                horoscopeOwnerName = doc.horoscopeOwnerName,
                birthDateFormatted = doc.birthDateFormatted,
                birthTimeFormatted = doc.birthTimeFormatted,
                birthPlaceMalayalam = doc.birthPlaceMalayalam,
                recipientEmail = doc.recipientEmail.ifBlank { user.email.orEmpty() },
                amountPaise = doc.amountPaise.toInt(),
                currency = doc.currency,
                paymentStatus = doc.paymentStatus,
                generationStatus = doc.generationStatus,
                emailStatus = doc.emailStatus,
                pageCount = doc.pageCount.toInt(),
                createdAtIso = dateStr
            )
        }
        val byId = LinkedHashMap<String, BackendReportSummary>()
        fsItems.forEach { byId[it.reportId] = it }
        backendReports.forEach { if (!byId.containsKey(it.reportId)) byId[it.reportId] = it }
        byId.values.toList()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("my_reports_authenticated_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            PremiumAuthAccountCard(
                currentUser = user,
                onAuthSuccess = { },
                onSignOutRequested = onSignOutRequested
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "വാങ്ങിയ റിപ്പോർട്ടുകൾ (${mergedList.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(onClick = { viewModel.refreshBackendReports() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("പുതുക്കുക")
                }
            }
        }

        if (actionMessage != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = actionMessage!!,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (firestoreState is ReportsUiState.Error && mergedList.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = (firestoreState as ReportsUiState.Error).message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        if (mergedList.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                        Text(
                            text = "ഇതുവരെ ₹99 പൂർണ്ണ ജാതക റിപ്പോർട്ടുകൾ വാങ്ങിയിട്ടില്ല.",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = onGoToCheckout,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("₹99 നൽകി റിപ്പോർട്ട് നേടുക", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            items(mergedList, key = { it.reportId }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .testTag("my_report_card_${item.reportId}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.reportName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "₹${item.amountPaise / 100} • ${item.paymentStatus}",
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "ജാതക പേര്: ${item.horoscopeOwnerName.ifBlank { item.userName }} • ${item.birthDateFormatted} (${item.birthPlaceMalayalam})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "വാങ്ങിയ തീയതി: ${item.createdAtIso} | Report ID: ${item.reportId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "PDF സ്റ്റാറ്റസ്: ${item.generationStatus} | ഇമെയിൽ (${item.recipientEmail}): ${item.emailStatus}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.viewReportPdf(context, item.reportId, activeHoroscopeReport) },
                                enabled = item.generationStatus == "READY",
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_my_report_view_${item.reportId}")
                            ) {
                                Text("PDF കാണുക", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.preparePdfForDownload(context, item.reportId) { file ->
                                        pendingSaveFile = file
                                        savePdfLauncher.launch("Astra_Report_${item.reportId}.pdf")
                                    }
                                },
                                enabled = item.generationStatus == "READY",
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_my_report_download_${item.reportId}")
                            ) {
                                Text("PDF ഡൗൺലോഡ് ചെയ്യുക", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = { viewModel.resendReportEmail(item.reportId) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("btn_my_report_resend_${item.reportId}")
                        ) {
                            Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ഇമെയിൽ വീണ്ടും അയയ്ക്കുക (Resend Email)")
                        }
                    }
                }
            }
        }

        val preview = previewPair
        if (preview != null && preview.second.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PDF പ്രിവ്യൂ (${preview.second.size} പേജുകൾ)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = { viewModel.closePreview() }) {
                        Text("അടയ്ക്കുക")
                    }
                }
            }
            items(preview.second.indices.toList()) { idx ->
                PdfPreviewPageCard(pageIndex = idx, totalPages = preview.second.size, bitmap = preview.second[idx])
            }
        }
    }
}

@Composable
private fun PdfPreviewPageCard(pageIndex: Int, totalPages: Int, bitmap: Bitmap) {
    Card(
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(
                text = "Page ${pageIndex + 1} / $totalPages",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "PDF Page ${pageIndex + 1}",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
            )
        }
    }
}
