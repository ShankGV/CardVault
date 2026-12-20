package com.cardvault.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cardvault.app.data.preferences.AppTheme
import com.cardvault.app.ui.theme.LocalCardVaultColors

@Composable
fun SettingsScreen(
    currentTheme: AppTheme,
    onSelectTheme: (AppTheme) -> Unit,
    appLockEnabled: Boolean,
    onToggleAppLock: (Boolean) -> Unit,
    blockScreenshots: Boolean,
    onToggleBlockScreenshots: (Boolean) -> Unit,
    hapticsEnabled: Boolean,
    onToggleHaptics: (Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onDeleteAllData: () -> Unit,
    onOpenAboutPrivacy: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalCardVaultColors.current
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        // Fixed Top Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.offset(x = (-12).dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.primaryText
                )
            }
            Text(
                "Settings",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.primaryText,
                modifier = Modifier.offset(x = (-4).dp)
            )
        }

        HorizontalDivider(color = colors.border.copy(alpha = 0.5f))

        // Scrollable Settings Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .navigationBarsPadding()
        ) {
            // SECURITY SECTION
            SectionHeader("SECURITY")
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            ) {
                SettingsSwitchRow(
                    label = "App Lock (Biometric / PIN)",
                    subtitle = "Require authentication when opening CardVault",
                    checked = appLockEnabled,
                    onCheckedChange = onToggleAppLock
                )
            }

            Spacer(Modifier.height(20.dp))

            // PRIVACY SECTION
            SectionHeader("PRIVACY")
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            ) {
                SettingsSwitchRow(
                    label = "Block screenshots",
                    subtitle = "Prevent screenshots and screen recording",
                    checked = blockScreenshots,
                    onCheckedChange = onToggleBlockScreenshots
                )
            }

            Spacer(Modifier.height(20.dp))

            // INTERACTION SECTION
            SectionHeader("INTERACTION")
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            ) {
                SettingsSwitchRow(
                    label = "Haptic feedback",
                    subtitle = "Vibrate on key actions and gestures",
                    checked = hapticsEnabled,
                    onCheckedChange = onToggleHaptics
                )
            }

            Spacer(Modifier.height(20.dp))

            // APPEARANCE SECTION
            SectionHeader("APPEARANCE")
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            ) {
                Column {
                    ThemeOptionRow(
                        label = "System",
                        selected = currentTheme == AppTheme.SYSTEM,
                        onClick = { onSelectTheme(AppTheme.SYSTEM) }
                    )
                    HorizontalDivider(color = colors.border)
                    ThemeOptionRow(
                        label = "Light",
                        selected = currentTheme == AppTheme.LIGHT,
                        onClick = { onSelectTheme(AppTheme.LIGHT) }
                    )
                    HorizontalDivider(color = colors.border)
                    ThemeOptionRow(
                        label = "Dark",
                        selected = currentTheme == AppTheme.DARK,
                        onClick = { onSelectTheme(AppTheme.DARK) }
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // DATA SECTION
            SectionHeader("DATA")
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            ) {
                Column {
                    SettingsActionRow(
                        label = "Export encrypted backup",
                        subtitle = "Save a password-protected backup file",
                        onClick = onExportBackup
                    )
                    HorizontalDivider(color = colors.border)
                    SettingsActionRow(
                        label = "Restore encrypted backup",
                        subtitle = "Import cards from a backup file",
                        onClick = onRestoreBackup
                    )
                    HorizontalDivider(color = colors.border)
                    SettingsActionRow(
                        label = "Delete all data",
                        subtitle = "Permanently remove all saved cards",
                        isDestructive = true,
                        onClick = onDeleteAllData
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // ABOUT SECTION
            SectionHeader("ABOUT")
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            ) {
                SettingsNavigationRow(
                    label = "About & Privacy",
                    subtitle = "App information and privacy details",
                    onClick = onOpenAboutPrivacy
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    val colors = LocalCardVaultColors.current
    Text(
        title,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.secondaryText,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(bottom = 10.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalCardVaultColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.primaryText)
            Text(subtitle, fontSize = 12.sp, color = colors.secondaryText)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.surface,
                checkedTrackColor = colors.primaryText,
                uncheckedThumbColor = colors.secondaryText,
                uncheckedTrackColor = colors.mutedSurface
            )
        )
    }
}

@Composable
private fun SettingsActionRow(
    label: String,
    subtitle: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalCardVaultColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = if (isDestructive) colors.primaryText else colors.primaryText
            )
            Text(subtitle, fontSize = 12.sp, color = colors.secondaryText)
        }
    }
}

@Composable
private fun SettingsNavigationRow(
    label: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalCardVaultColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.primaryText)
            Text(subtitle, fontSize = 12.sp, color = colors.secondaryText)
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.secondaryText,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ThemeOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalCardVaultColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = colors.primaryText
        )
        if (selected) {
            Icon(
                Icons.Default.Check,
                contentDescription = "Selected",
                tint = colors.primaryText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
