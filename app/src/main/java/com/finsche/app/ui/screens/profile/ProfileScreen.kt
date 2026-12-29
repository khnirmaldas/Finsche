package com.finsche.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheBlue
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinscheNavy
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.ui.components.ConfirmDialog
import com.finsche.app.ui.components.FinscheCard

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onOpenMyMoney: () -> Unit,
    onOpenRecurring: () -> Unit,
    onLoggedOut: () -> Unit
) {
    val profile by viewModel.profile.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val statusMsg by viewModel.statusMessage.collectAsState()

    var showDetailsDialog by remember { mutableStateOf(false) }
    var showPrimaryDialog by remember { mutableStateOf(false) }
    var showSyncDialog by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var showAppSettingsDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val displayName = profile?.fullName?.takeIf { it.isNotBlank() } ?: prefs.currentUserName.ifBlank { "Finsche User" }
    val displayEmail = profile?.email?.takeIf { it.isNotBlank() } ?: prefs.currentUserEmail
    val primaryBankName = accounts.firstOrNull { it.isPrimary }?.bankName ?: "Not set"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Profile", style = MaterialTheme.typography.headlineMedium, color = FinscheAdaptiveColors.heading)
        }

        // Profile header card matching showcase
        item {
            FinscheCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(FinscheNavy, FinscheBlue, FinscheTeal))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            displayName.take(1).uppercase(),
                            color = FinscheWhite,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(displayName, style = MaterialTheme.typography.titleLarge, color = FinscheAdaptiveColors.heading)
                        Text(displayEmail, style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.subText)
                        if (!profile?.phone.isNullOrBlank()) {
                            Text(profile!!.phone, style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.mutedText)
                        }
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = if (viewModel.isCloudConnected) FinscheAdaptiveColors.tealSoft else FinscheAdaptiveColors.blueSoft,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (viewModel.isCloudConnected) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                    contentDescription = null,
                                    tint = if (viewModel.isCloudConnected) FinscheAdaptiveColors.tealText else FinscheBlue,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    if (viewModel.isCloudConnected) "Cloud Sync: On" else "Local Mode (Supabase unconfigured)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (viewModel.isCloudConnected) FinscheAdaptiveColors.tealText else FinscheAdaptiveColors.heading,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        statusMsg?.let { msg ->
            item {
                Surface(color = FinscheAdaptiveColors.tealSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.heading, modifier = Modifier.weight(1f))
                        TextButton(onClick = { viewModel.clearStatus() }) { Text("OK", color = FinscheAdaptiveColors.heading) }
                    }
                }
            }
        }

        // Settings Menu Card (all 8 exact items)
        item {
            FinscheCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                Column {
                    ProfileMenuRow(Icons.Filled.Person, "My Details", "Name, email & phone") { showDetailsDialog = true }
                    MenuDivider()
                    ProfileMenuRow(
                        Icons.Filled.AccountBalanceWallet,
                        "My Money",
                        "Total available balance & adjustments"
                    ) { onOpenMyMoney() }
                    MenuDivider()
                    ProfileMenuRow(Icons.Filled.Repeat, "Edit Recurring", "Expenses, Income & Savings") { onOpenRecurring() }
                    MenuDivider()
                    ProfileMenuRow(
                        Icons.Filled.Sync,
                        "Data & Sync",
                        if (viewModel.isCloudConnected) "Supabase connected" else "Setup cloud backup"
                    ) { showSyncDialog = true }
                    MenuDivider()
                    ProfileMenuRow(Icons.Filled.Security, "Security & Privacy", "Balance mask, screenshot lock & app lock") { showSecurityDialog = true }
                    MenuDivider()
                    ProfileMenuRow(Icons.Filled.Settings, "App Settings", "Currency, theme & notifications") { showAppSettingsDialog = true }
                    MenuDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showLogoutDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = FinscheExpense, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(14.dp))
                        Text("Logout", style = MaterialTheme.typography.titleSmall, color = FinscheExpense, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showDetailsDialog) {
        var name by remember { mutableStateOf(displayName) }
        var phone by remember { mutableStateOf(profile?.phone ?: "") }
        AlertDialog(
            onDismissRequest = { showDetailsDialog = false },
            title = { Text("My Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = displayEmail, onValueChange = {}, label = { Text("Email") }, enabled = false, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateProfile(name, phone)
                    showDetailsDialog = false
                }) { Text("Save", color = FinscheTeal, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showDetailsDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPrimaryDialog) {
        AlertDialog(
            onDismissRequest = { showPrimaryDialog = false },
            title = { Text("Select Primary Account") },
            text = {
                if (accounts.isEmpty()) {
                    Text("No bank accounts added yet. Add one under Bank Accounts.", color = FinscheAdaptiveColors.subText)
                } else {
                    Column {
                        accounts.forEach { acc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.setPrimaryAccount(acc.id)
                                        showPrimaryDialog = false
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = acc.isPrimary, onClick = {
                                    viewModel.setPrimaryAccount(acc.id)
                                    showPrimaryDialog = false
                                })
                                Column {
                                    Text(acc.bankName, fontWeight = FontWeight.SemiBold)
                                    Text(acc.displaySubtitle, style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.mutedText)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPrimaryDialog = false }) { Text("Close") } }
        )
    }

    if (showSyncDialog) {
        AlertDialog(
            onDismissRequest = { showSyncDialog = false },
            title = { Text("Data & Sync") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (viewModel.isCloudConnected) {
                            "Connected to Supabase cloud database with Row Level Security (RLS)."
                        } else {
                            "Finsche is running in Local Persistence Mode (Room SQLite). To enable Supabase cloud sync and Google OAuth, add SUPABASE_URL and SUPABASE_ANON_KEY to local.properties (see supabase/README.md)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = FinscheAdaptiveColors.subText
                    )
                    Text(
                        "Gmail access is intentionally NOT requested during Google Sign-In. Optional Gmail integration can be connected separately if added later.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinscheAdaptiveColors.mutedText
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.triggerCloudSync()
                    showSyncDialog = false
                }) { Text("Sync Now", color = FinscheTeal, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showSyncDialog = false }) { Text("Close") } }
        )
    }

    if (showSecurityDialog) {
        AlertDialog(
            onDismissRequest = { showSecurityDialog = false },
            title = { Text("Security & Privacy") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingToggleRow("Hide Balance by Default", "Mask balance as ₹ ••••••", prefs.hideBalanceByDefault) {
                        viewModel.setHideBalanceDefault(it)
                    }
                    SettingToggleRow("Screenshot Protection", "Block screenshots (FLAG_SECURE)", prefs.screenshotProtectionEnabled) {
                        viewModel.setScreenshotProtection(it)
                    }
                    SettingToggleRow("App Lock Preference", "Require device auth on open", prefs.appLockEnabled) {
                        viewModel.setAppLock(it)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSecurityDialog = false }) { Text("Done", color = FinscheTeal, fontWeight = FontWeight.Bold) } }
        )
    }

    if (showAppSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showAppSettingsDialog = false },
            title = { Text("App Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingToggleRow("Dark Mode", "Switch between light & dark theme", prefs.darkThemeEnabled) {
                        viewModel.setDarkTheme(it)
                    }
                    SettingToggleRow("Notifications", "Budget & settlement alerts (no balances)", prefs.notificationsEnabled) {
                        viewModel.setNotifications(it)
                    }
                    Text("Currency Symbol", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("₹", "$", "€", "£").forEach { sym ->
                            Surface(
                                color = if (prefs.currencySymbol == sym) FinscheAdaptiveColors.tealSoft else MaterialTheme.colorScheme.background,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable { viewModel.setCurrencySymbol(sym) }
                            ) {
                                Text(
                                    sym,
                                    fontWeight = FontWeight.Bold,
                                    color = FinscheAdaptiveColors.heading,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAppSettingsDialog = false }) { Text("Done", color = FinscheTeal, fontWeight = FontWeight.Bold) } }
        )
    }

    if (showLogoutDialog) {
        ConfirmDialog(
            title = "Log out of Finsche?",
            message = "Your local records stay safe on this device. You can sign back in anytime.",
            confirmText = "Logout",
            isDestructive = true,
            onConfirm = {
                showLogoutDialog = false
                viewModel.logout(onLoggedOut)
            },
            onDismiss = { showLogoutDialog = false }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = FinscheAdaptiveColors.heading, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = FinscheAdaptiveColors.heading)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.mutedText)
        }
        badge?.let {
            Text(it, style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.tealText, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(4.dp))
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = FinscheAdaptiveColors.mutedText, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun MenuDivider() {
    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = FinscheAdaptiveColors.heading)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.mutedText)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
