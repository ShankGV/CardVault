package com.cardvault.app.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cardvault.app.R
import com.cardvault.app.ui.common.rememberTypewriterEasterEgg
import com.cardvault.app.ui.theme.LocalCardVaultColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AboutPrivacyScreen(
    blockScreenshots: Boolean,
    hapticsEnabled: Boolean,
    onBack: () -> Unit
) {
    val colors = LocalCardVaultColors.current
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val easterEggState = rememberTypewriterEasterEgg(hapticsEnabled = hapticsEnabled)

    val appVersion = remember {
        try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pInfo.versionName ?: "1.0"
        } catch (e: Exception) {
            "1.0"
        }
    }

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
                "About & Privacy",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.primaryText,
                modifier = Modifier.offset(x = (-4).dp)
            )
        }

        HorizontalDivider(color = colors.border.copy(alpha = 0.5f))

        // Scrollable Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Box(
                    modifier = Modifier.combinedClickable(
                        onClick = {},
                        onLongClick = easterEggState.trigger
                    )
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_cardvault_logo),
                        contentDescription = "CardVault logo",
                        tint = Color.Unspecified,
                        modifier = Modifier.size(44.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "CardVault",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primaryText,
                        modifier = Modifier.combinedClickable(
                            onClick = {},
                            onLongClick = easterEggState.trigger
                        )
                    )
                    Text(
                        text = if (easterEggState.isActive) {
                            easterEggState.displayedText
                        } else {
                            "Private card storage for Android"
                        },
                        fontSize = 13.sp,
                        fontStyle = if (easterEggState.isActive) FontStyle.Italic else FontStyle.Normal,
                        color = if (easterEggState.isActive) {
                            colors.primaryText.copy(alpha = easterEggState.opacityAlpha)
                        } else {
                            colors.secondaryText
                        }
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                "PRIVACY",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.secondaryText,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    PrivacyItem("Works offline", "CardVault does not require an internet connection.")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.border)
                    PrivacyItem("No account", "No sign-in or CardVault account is required.")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.border)
                    PrivacyItem("No analytics", "CardVault does not include analytics or tracking.")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.border)
                    PrivacyItem("No cloud sync", "Your CardVault database is not synchronized to a CardVault server.")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.border)
                    PrivacyItem("Local storage", "Your saved card data is stored locally on this device using encrypted storage.")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.border)
                    PrivacyItem(
                        "Screenshot protection",
                        if (blockScreenshots) "Blocked" else "Allowed"
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                "DEVELOPER",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.secondaryText,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    DeveloperItem("Instagram", "@shank_gv") {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/shank_gv/"))
                        context.startActivity(intent)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.border)
                    DeveloperItem("X", "@shankgv") {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://x.com/shankgv"))
                        context.startActivity(intent)
                    }
                }
            }

            Spacer(Modifier.height(32.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "CardVault",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primaryText
                )
                Text(
                    "Version $appVersion",
                    fontSize = 12.sp,
                    color = colors.secondaryText
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PrivacyItem(title: String, subtitle: String) {
    val colors = LocalCardVaultColors.current
    Column {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.primaryText)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, fontSize = 12.sp, color = colors.secondaryText)
    }
}

@Composable
private fun DeveloperItem(platform: String, handle: String, onClick: () -> Unit) {
    val colors = LocalCardVaultColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(platform, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.primaryText)
        Text(handle, fontSize = 14.sp, color = colors.secondaryText)
    }
}
