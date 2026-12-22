package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FinalKeyboardAndAdsFix
import com.example.data.SpecialKeyManager
import com.example.data.SpecialKeyRecord
import com.example.data.SpecialKeyStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminSpecialKeyMakerScreen(
    isAuthorizedAdmin: Boolean,
    keys: List<SpecialKeyRecord>,
    lastGeneratedKeys: List<SpecialKeyRecord>,
    isBusy: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onGenerateKeys: (count: Int, note: String) -> Unit,
    onRevokeOrBlock: (keyHash: String, newStatus: SpecialKeyStatus) -> Unit,
    onReplaceKey: (oldKeyHash: String, note: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    LaunchedEffect(isAuthorizedAdmin) {
        if (isAuthorizedAdmin) {
            onRefresh()
        }
    }

    val context = LocalContext.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedStatusFilter by rememberSaveable { mutableStateOf("ALL") }
    var batchCount by rememberSaveable { mutableIntStateOf(5) }
    var noteInput by rememberSaveable { mutableStateOf("") }
    var copyFeedback by remember { mutableStateOf<String?>(null) }

    val filteredKeys = remember(keys, searchQuery, selectedStatusFilter) {
        val q = searchQuery.trim().lowercase(Locale.US)
        keys.filter { rec ->
            val statusMatch = selectedStatusFilter == "ALL" ||
                rec.status.name == selectedStatusFilter
            val queryMatch = q.isEmpty() ||
                rec.rawKeyOnceOnly.lowercase(Locale.US).contains(q) ||
                rec.keyHash.lowercase(Locale.US).contains(q) ||
                rec.installationId.lowercase(Locale.US).contains(q) ||
                rec.claimedByUid.lowercase(Locale.US).contains(q) ||
                rec.status.wireValue.contains(q)
            statusMatch && queryMatch
        }
    }

    val bgBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF03060E), Color(0xFF07132B), Color(0xFF02040A))
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .safeDrawingPadding()
            .testTag("admin_special_key_maker_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = SpecialKeyManager.ADMIN_SECTION_TITLE,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = SpecialKeyManager.ADMIN_SECTION_TITLE,
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFF8FAFC)
                        )
                        Text(
                            text = "Admin-only • One Key = One Device",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            color = Color(0xFF7DD3FC)
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = isAuthorizedAdmin && !isBusy,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_admin_refresh_keys")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh Keys",
                        tint = Color(0xFF7DD3FC)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_admin_close_key_maker")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = Color(0xFFCBD5E1)
                    )
                }
            }

            if (!isAuthorizedAdmin) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF450A0A))
                        .border(1.dp, Color(0xFFF87171), RoundedCornerShape(16.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Unauthorized. Sign in with an authorized Admin account to access Special Key Maker.",
                        fontFamily = PlusJakartaSansFamily,
                        color = Color(0xFFFECACA),
                        fontSize = 13.sp
                    )
                }
                return@Column
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                // Summary Strip
                item(key = "admin_summary") {
                    val unusedCount = keys.count { it.status == SpecialKeyStatus.UNUSED }
                    val activatedCount = keys.count { it.status == SpecialKeyStatus.ACTIVE }
                    val revokedCount = keys.count { it.status == SpecialKeyStatus.REVOKED }
                    val blockedCount = keys.count { it.status == SpecialKeyStatus.BLOCKED }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryPill("Total", keys.size, Color(0xFF38BDF8), Modifier.weight(1f))
                        SummaryPill("Unused", unusedCount, Color(0xFF7DD3FC), Modifier.weight(1f))
                        SummaryPill("Active", activatedCount, Color(0xFF4ADE80), Modifier.weight(1f))
                        SummaryPill("Rev/Blk", revokedCount + blockedCount, Color(0xFFFBBF24), Modifier.weight(1f))
                    }
                }

                // Generator Card
                item(key = "admin_generator") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF0A1224))
                            .border(1.2.dp, Color(0xFF1D4ED8), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Generate New Special Keys",
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF8FAFC)
                        )
                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it.take(80) },
                            placeholder = { Text("Optional label / recipient note", color = Color(0xFF64748B)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF38BDF8),
                                unfocusedBorderColor = Color(0xFF1E3A8A),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_admin_key_note")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(1, 5, 10, 20).forEach { count ->
                                FilterChip(
                                    selected = batchCount == count,
                                    onClick = { batchCount = count },
                                    label = { Text("$count") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFF0284C7),
                                        selectedLabelColor = Color.White,
                                        labelColor = Color(0xFFCBD5E1)
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onGenerateKeys(1, noteInput) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_admin_generate_single")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Generate 1", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onGenerateKeys(batchCount, noteInput) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBAE6FD)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_admin_generate_batch")
                            ) {
                                Text("Batch ($batchCount)", fontWeight = FontWeight.Bold)
                            }
                        }
                        if (isBusy) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color(0xFF38BDF8),
                                    strokeWidth = 2.dp
                                )
                                Text("Syncing with Realtime Database...", fontSize = 12.sp, color = Color(0xFF93C5FD))
                            }
                        }
                        if (!statusMessage.isNullOrBlank()) {
                            Text(statusMessage, fontSize = 12.sp, color = Color(0xFF4ADE80))
                        }
                        if (!errorMessage.isNullOrBlank()) {
                            Text(errorMessage, fontSize = 12.sp, color = Color(0xFFFCA5A5))
                        }
                        if (!copyFeedback.isNullOrBlank()) {
                            Text(copyFeedback.orEmpty(), fontSize = 12.sp, color = Color(0xFF7DD3FC))
                        }
                    }
                }

                // Recently Generated Keys Card (Copy Single / All)
                if (lastGeneratedKeys.isNotEmpty()) {
                    item(key = "admin_last_generated") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF082F49))
                                .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Generated Keys (${lastGeneratedKeys.size}) • Copy Now",
                                    fontFamily = SpaceGroteskFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF0F9FF),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        val allText = lastGeneratedKeys.joinToString("\n") { it.displayKey }
                                        if (FinalKeyboardAndAdsFix.safeCopyText(context, "Special Keys", allText)) {
                                            copyFeedback = "Copied ${lastGeneratedKeys.size} keys to clipboard."
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Color(0xFF7DD3FC)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE0F2FE)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_admin_copy_all_generated")
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy All", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(
                                text = "For security, raw keys are shown only once at generation time. Only SHA-256 hashes are stored in Realtime Database.",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                color = Color(0xFFBAE6FD)
                            )
                            lastGeneratedKeys.forEach { rec ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF041A2C))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = rec.displayKey,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFBAE6FD),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (FinalKeyboardAndAdsFix.safeCopyText(context, "Special Key", rec.displayKey)) {
                                                copyFeedback = "Copied ${rec.displayKey}"
                                            }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.ContentCopy,
                                            contentDescription = "Copy Key",
                                            tint = Color(0xFF7DD3FC),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Search & Status Filter
                item(key = "admin_search_filter") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search key, suffix, status or Device ID", color = Color(0xFF64748B)) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = Color(0xFF7DD3FC)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF38BDF8),
                                unfocusedBorderColor = Color(0xFF1E3A8A),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_admin_search_keys")
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val filters = listOf("ALL" to "All") + SpecialKeyStatus.entries.map { it.name to it.displayLabel }
                            items(filters, key = { it.first }) { (key, label) ->
                                FilterChip(
                                    selected = selectedStatusFilter == key,
                                    onClick = { selectedStatusFilter = key },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFF0284C7),
                                        selectedLabelColor = Color.White,
                                        labelColor = Color(0xFFCBD5E1)
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }

                // Keys List
                if (filteredKeys.isEmpty()) {
                    item(key = "admin_empty_list") {
                        Text(
                            text = if (keys.isEmpty()) "No Special Keys generated yet." else "No keys match your search/filter.",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            color = Color(0xFF94A3B8),
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    }
                } else {
                    items(filteredKeys, key = { it.keyHash }) { rec ->
                        AdminKeyRowCard(
                            record = rec,
                            isBusy = isBusy,
                            onCopy = {
                                if (FinalKeyboardAndAdsFix.safeCopyText(context, "Special Key", rec.displayKey)) {
                                    copyFeedback = "Copied ${rec.displayKey}"
                                }
                            },
                            onRevoke = { onRevokeOrBlock(rec.keyHash, SpecialKeyStatus.REVOKED) },
                            onBlock = { onRevokeOrBlock(rec.keyHash, SpecialKeyStatus.BLOCKED) },
                            onReplace = { onReplaceKey(rec.keyHash, "") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryPill(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0A1224))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "$count",
            fontFamily = SpaceGroteskFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accent
        )
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 10.sp,
            color = Color(0xFFCBD5E1),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun AdminKeyRowCard(
    record: SpecialKeyRecord,
    isBusy: Boolean,
    onCopy: () -> Unit,
    onRevoke: () -> Unit,
    onBlock: () -> Unit,
    onReplace: () -> Unit
) {
    val statusColor = when (record.status) {
        SpecialKeyStatus.UNUSED -> Color(0xFF38BDF8)
        SpecialKeyStatus.ACTIVE -> Color(0xFF4ADE80)
        SpecialKeyStatus.REVOKED -> Color(0xFFFBBF24)
        SpecialKeyStatus.BLOCKED -> Color(0xFFF87171)
    }
    val formatter = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }
    val createdLabel = remember(record.createdAt) {
        if (record.createdAt <= 0L) "" else runCatching {
            "Created: ${formatter.format(Date(record.createdAt))}"
        }.getOrDefault("")
    }
    val activatedLabel = remember(record.activatedAt) {
        if (record.activatedAt <= 0L) "" else runCatching {
            "Activated: ${formatter.format(Date(record.activatedAt))}"
        }.getOrDefault("")
    }
    val revokedLabel = remember(record.revokedAt) {
        if (record.revokedAt <= 0L) "" else runCatching {
            "Revoked: ${formatter.format(Date(record.revokedAt))}"
        }.getOrDefault("")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF091122))
            .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = record.displayKey,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF8FAFC),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(statusColor.copy(alpha = 0.16f))
                    .border(1.dp, statusColor, RoundedCornerShape(999.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = record.status.displayLabel.uppercase(Locale.US),
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = statusColor
                )
            }
        }

        if (record.installationId.isNotBlank() || record.claimedByUid.isNotBlank()) {
            val uidShort = record.claimedByUid.take(10)
            Text(
                text = listOfNotNull(
                    record.installationId.takeIf { it.isNotBlank() }?.let { "Install: $it" },
                    uidShort.takeIf { it.isNotBlank() }?.let { "UID: $it…" }
                ).joinToString(" • "),
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = Color(0xFF7DD3FC)
            )
        }
        val metaLine = listOfNotNull(
            createdLabel.takeIf { it.isNotBlank() },
            activatedLabel.takeIf { it.isNotBlank() },
            revokedLabel.takeIf { it.isNotBlank() }
        ).joinToString(" • ")
        if (metaLine.isNotBlank()) {
            Text(
                text = metaLine,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.sp,
                color = Color(0xFF94A3B8)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (record.rawKeyOnceOnly.isNotBlank()) {
                OutlinedButton(
                    onClick = onCopy,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy", fontSize = 11.sp, maxLines = 1)
                }
            }
            if (record.status == SpecialKeyStatus.UNUSED || record.status == SpecialKeyStatus.ACTIVE) {
                OutlinedButton(
                    onClick = onRevoke,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFFBBF24)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFDE68A)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_admin_revoke_key")
                ) {
                    Icon(Icons.Filled.GppBad, contentDescription = "Revoke", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Revoke", fontSize = 11.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onBlock,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFF87171)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFECACA)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_admin_block_key")
                ) {
                    Icon(Icons.Filled.Block, contentDescription = "Block", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Block", fontSize = 11.sp, maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = onReplace,
                enabled = !isBusy,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBAE6FD)),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_admin_replace_key")
            ) {
                Icon(Icons.Filled.Autorenew, contentDescription = "Replace", modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Replace", fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}
