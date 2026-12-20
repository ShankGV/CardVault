package com.cardvault.app.ui.importcard

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cardvault.app.import.CardDetailsParser
import com.cardvault.app.import.CardOcrProcessor
import com.cardvault.app.import.ParsedCardDetails
import com.cardvault.app.ui.theme.LocalCardVaultColors
import kotlinx.coroutines.launch

@Composable
fun ImportMethodScreen(
    onBack: () -> Unit,
    onManualAdd: () -> Unit,
    onPasteImport: () -> Unit,
    onOcrResult: (ParsedCardDetails) -> Unit
) {
    val colors = LocalCardVaultColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isProcessing by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isProcessing = true
            scope.launch {
                val rawText = CardOcrProcessor.processImage(context, uri)
                isProcessing = false
                val parsed = if (rawText != null) {
                    CardDetailsParser.parse(rawText)
                } else {
                    ParsedCardDetails()
                }
                onOcrResult(parsed)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .padding(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp)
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
                "Add Card",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.primaryText,
                modifier = Modifier.offset(x = (-4).dp)
            )
        }

        if (isProcessing) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = colors.primaryText)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Processing image locally...",
                        color = colors.secondaryText,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            Text(
                "IMPORT",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.secondaryText,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            ImportOptionCard(
                icon = { Icon(Icons.Default.Image, contentDescription = null, tint = colors.primaryText) },
                title = "Import from image",
                description = "Extract details locally on this device",
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )

            Spacer(Modifier.height(12.dp))

            ImportOptionCard(
                icon = { Icon(Icons.Default.ContentPaste, contentDescription = null, tint = colors.primaryText) },
                title = "Paste card details",
                description = "Parse copied text locally",
                onClick = onPasteImport
            )

            Spacer(Modifier.height(28.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = colors.border)
                Text(
                    " or ",
                    color = colors.secondaryText,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = colors.border)
            }

            Spacer(Modifier.height(28.dp))

            ImportOptionCard(
                icon = { Icon(Icons.Default.Edit, contentDescription = null, tint = colors.primaryText) },
                title = "Add manually",
                description = "Enter card details manually",
                onClick = onManualAdd
            )
        }
    }
}

@Composable
private fun ImportOptionCard(
    icon: @Composable () -> Unit,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    val colors = LocalCardVaultColors.current
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(colors.mutedSurface, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.primaryText
                )
                Text(
                    description,
                    fontSize = 12.sp,
                    color = colors.secondaryText
                )
            }
        }
    }
}
