package com.cardvault.app.ui.importcard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cardvault.app.data.models.CardItem
import com.cardvault.app.import.CardDetailsParser
import com.cardvault.app.import.ParsedCardDetails
import com.cardvault.app.ui.theme.LocalCardVaultColors
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportReviewScreen(
    initialDetails: ParsedCardDetails,
    onBack: () -> Unit,
    onSave: (CardItem) -> Unit
) {
    val colors = LocalCardVaultColors.current

    var nickname by remember { mutableStateOf(initialDetails.nickname.orEmpty()) }
    var number by remember { mutableStateOf(initialDetails.number.orEmpty()) }
    var holder by remember { mutableStateOf(initialDetails.holder.orEmpty()) }
    var expiry by remember { mutableStateOf(initialDetails.expiry.orEmpty()) }
    var cvv by remember { mutableStateOf(initialDetails.cvv.orEmpty()) }
    var statementDay by remember { mutableStateOf(initialDetails.statementDay.orEmpty()) }
    var network by remember { mutableStateOf(initialDetails.network.orEmpty().ifBlank { "Visa" }) }

    var maskCvv by remember { mutableStateOf(true) }
    var maskNumber by remember { mutableStateOf(true) }

    val luhnValid = remember(number) {
        if (number.isNotBlank()) CardDetailsParser.checkLuhn(number) else null
    }

    val networksList = listOf("Visa", "Mastercard", "American Express", "RuPay", "Discover", "Diners Club", "JCB", "Other")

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
                .padding(bottom = 12.dp)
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
                "Review Imported Card",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.primaryText,
                modifier = Modifier.offset(x = (-4).dp)
            )
        }

        Surface(
            color = colors.mutedSurface,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Text(
                "Review imported details before saving.",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = colors.secondaryText,
                modifier = Modifier.padding(12.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            ReviewField(
                label = "Card Nickname",
                value = nickname,
                onValueChange = { nickname = it },
                detected = initialDetails.nickname != null
            )

            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Card Number", fontSize = 12.sp, color = colors.secondaryText, fontWeight = FontWeight.Medium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (initialDetails.number == null) {
                            Badge(text = "Not detected", isWarning = true)
                        } else if (luhnValid == false) {
                            Badge(text = "Invalid checksum", isWarning = true)
                        } else if (luhnValid == true) {
                            Badge(text = "Valid checksum", isWarning = false)
                        }
                        IconButton(
                            onClick = { maskNumber = !maskNumber },
                            modifier = Modifier.size(24.dp).padding(start = 4.dp)
                        ) {
                            Icon(
                                if (maskNumber) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle mask",
                                tint = colors.secondaryText
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = if (maskNumber && number.length >= 4) {
                        "•••• •••• •••• ${number.takeLast(4)}"
                    } else number,
                    onValueChange = { number = it.filter { c -> c.isDigit() } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.primaryText,
                        unfocusedTextColor = colors.primaryText,
                        focusedBorderColor = colors.border,
                        unfocusedBorderColor = colors.border
                    )
                )
            }

            ReviewField(
                label = "Cardholder Name",
                value = holder,
                onValueChange = { holder = it },
                detected = initialDetails.holder != null
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    ReviewField(
                        label = "Expiry (MM/YY)",
                        value = expiry,
                        onValueChange = { expiry = it },
                        detected = initialDetails.expiry != null
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("CVV", fontSize = 12.sp, color = colors.secondaryText, fontWeight = FontWeight.Medium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (initialDetails.cvv == null) {
                                    Badge(text = "Not detected", isWarning = true)
                                }
                                IconButton(
                                    onClick = { maskCvv = !maskCvv },
                                    modifier = Modifier.size(24.dp).padding(start = 4.dp)
                                ) {
                                    Icon(
                                        if (maskCvv) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle CVV",
                                        tint = colors.secondaryText
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(
                            value = if (maskCvv && cvv.isNotEmpty()) "•••" else cvv,
                            onValueChange = { cvv = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = colors.primaryText,
                                unfocusedTextColor = colors.primaryText,
                                focusedBorderColor = colors.border,
                                unfocusedBorderColor = colors.border
                            )
                        )
                    }
                }
            }

            ReviewField(
                label = "Statement Date",
                value = statementDay,
                onValueChange = { statementDay = it },
                detected = initialDetails.statementDay != null
            )

            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Text(
                    "Card Network",
                    fontSize = 12.sp,
                    color = colors.secondaryText,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                OptInNetworkSelector(
                    selectedNetwork = network,
                    networks = networksList,
                    onSelect = { network = it }
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primaryText),
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }

            Button(
                onClick = {
                    val finalCard = CardItem(
                        id = UUID.randomUUID().toString(),
                        nickname = nickname.ifBlank { "Card" },
                        number = number,
                        holder = holder,
                        expiry = expiry,
                        cvv = cvv,
                        statementDay = statementDay,
                        network = network
                    )
                    onSave(finalCard)
                },
                enabled = number.isNotBlank(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryText,
                    contentColor = colors.surface
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text("Save Card")
            }
        }
    }
}

@Composable
private fun ReviewField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    detected: Boolean
) {
    val colors = LocalCardVaultColors.current
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 12.sp, color = colors.secondaryText, fontWeight = FontWeight.Medium)
            if (!detected) {
                Badge(text = "Not detected", isWarning = true)
            }
        }
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.primaryText,
                unfocusedTextColor = colors.primaryText,
                focusedBorderColor = colors.border,
                unfocusedBorderColor = colors.border
            )
        )
    }
}

@Composable
private fun Badge(text: String, isWarning: Boolean) {
    val colors = LocalCardVaultColors.current
    Surface(
        color = if (isWarning) colors.mutedSurface else colors.surface,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.border(
            width = 1.dp,
            color = if (isWarning) colors.secondaryText else colors.border,
            shape = RoundedCornerShape(4.dp)
        )
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            color = colors.secondaryText,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OptInNetworkSelector(
    selectedNetwork: String,
    networks: List<String>,
    onSelect: (String) -> Unit
) {
    val colors = LocalCardVaultColors.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        networks.forEach { net ->
            val isSelected = selectedNetwork.equals(net, ignoreCase = true)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isSelected) colors.primaryText else colors.surface,
                modifier = Modifier
                    .border(
                        width = 1.dp,
                        color = if (isSelected) colors.primaryText else colors.border,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { onSelect(net) }
            ) {
                Text(
                    text = net,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    color = if (isSelected) colors.surface else colors.primaryText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}
