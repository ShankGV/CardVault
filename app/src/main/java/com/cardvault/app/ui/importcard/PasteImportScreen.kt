package com.cardvault.app.ui.importcard

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cardvault.app.import.CardDetailsParser
import com.cardvault.app.import.ParsedCardDetails
import com.cardvault.app.ui.theme.LocalCardVaultColors

@Composable
fun PasteImportScreen(
    onBack: () -> Unit,
    onParseComplete: (ParsedCardDetails) -> Unit
) {
    val colors = LocalCardVaultColors.current
    val context = LocalContext.current
    var pastedText by remember { mutableStateOf("") }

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
                "Paste Card Details",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.primaryText,
                modifier = Modifier.offset(x = (-4).dp)
            )
        }

        Text(
            "Paste text containing card information. The parser will extract card number, expiry, CVV, holder, and statement date.",
            fontSize = 13.sp,
            color = colors.secondaryText,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        OutlinedButton(
            onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = clipboard.primaryClip
                if (clip != null && clip.itemCount > 0) {
                    val text = clip.getItemAt(0).text?.toString().orEmpty()
                    pastedText = text
                }
            },
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primaryText),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.ContentPaste, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Paste from Clipboard")
        }

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = pastedText,
            onValueChange = { pastedText = it },
            label = { Text("Card Details Text") },
            placeholder = { Text("e.g.\nHDFC Regalia\nCard Number: 4386 1234 5678 4821\nCardholder: SHANK\nExpiry: 09/29\nCVV: 123") },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.primaryText,
                unfocusedTextColor = colors.primaryText,
                focusedBorderColor = colors.border,
                unfocusedBorderColor = colors.border
            )
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                val parsed = CardDetailsParser.parse(pastedText)
                onParseComplete(parsed)
            },
            enabled = pastedText.isNotBlank(),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primaryText,
                contentColor = colors.surface
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Parse Card Details")
        }
    }
}
