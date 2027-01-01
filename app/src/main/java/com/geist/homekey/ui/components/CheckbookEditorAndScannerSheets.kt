package com.geist.homekey.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CallSplit
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.geist.homekey.data.BudgetCategoryEntity
import com.geist.homekey.data.BudgetTransactionEntity
import com.geist.homekey.domain.CheckbookLedgerEntry
import com.geist.homekey.domain.DocumentOcrParser
import com.geist.homekey.domain.ParsedLoanEstimateScan
import com.geist.homekey.domain.ParsedReceiptScan
import com.geist.homekey.domain.VirtualBucketsEngine
import com.geist.homekey.ui.theme.Brass500
import com.geist.homekey.ui.theme.CoralWarn
import com.geist.homekey.ui.theme.Emerald500
import com.geist.homekey.ui.theme.Emerald950
import com.geist.homekey.ui.theme.MoneyFormat
import com.geist.homekey.util.MlKitDocumentScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.util.Locale

@Composable
fun LocalStoredPhotoThumbnail(
    storedPath: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = storedPath) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                val bmp = when {
                    storedPath.isBlank() -> null
                    storedPath.startsWith("content://") || storedPath.startsWith("file://") -> {
                        context.contentResolver.openInputStream(Uri.parse(storedPath))?.use {
                            BitmapFactory.decodeStream(it, null, opts)
                        }
                    }
                    else -> {
                        val f = File(storedPath)
                        if (f.exists()) BitmapFactory.decodeFile(f.absolutePath, opts) else null
                    }
                }
                bmp?.asImageBitmap()
            }.getOrNull()
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Icon(
                imageVector = Icons.Outlined.ReceiptLong,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CheckbookTransactionEditorSheet(
    entry: CheckbookLedgerEntry,
    categories: List<BudgetCategoryEntity>,
    onDismiss: () -> Unit,
    onSaveEdit: (
        newTitle: String,
        newCategoryId: String,
        newNote: String,
        isCleared: Boolean,
        receiptUri: String,
        alwaysApplyMerchantRule: Boolean,
    ) -> Unit,
    onSplitTransaction: (
        firstCategoryId: String,
        firstAmount: Double,
        firstTitle: String,
        secondCategoryId: String,
        secondTitle: String,
    ) -> Unit,
    onDelete: () -> Unit,
) {
    val tx = entry.transaction
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sheetMode by remember { mutableStateOf("EDIT") } // EDIT | SPLIT
    var titleText by remember(tx.id) { mutableStateOf(entry.displayTitle) }
    var selectedCategoryId by remember(tx.id) {
        mutableStateOf(
            categories.firstOrNull { it.id == tx.categoryId }?.id
                ?: categories.firstOrNull()?.id
                ?: tx.categoryId
        )
    }
    var noteText by remember(tx.id) { mutableStateOf(tx.note) }
    var isCleared by remember(tx.id) { mutableStateOf(tx.isCleared) }
    var receiptPath by remember(tx.id) { mutableStateOf(tx.receiptUri) }
    var alwaysRule by remember(tx.id) { mutableStateOf(false) }
    var showFullReceiptPreview by remember { mutableStateOf(false) }

    // Split state
    val defaultFirstHalf = remember(tx.id) {
        VirtualBucketsEngine.roundToCents(tx.amount / 2.0)
    }
    var splitFirstAmountText by remember(tx.id) {
        mutableStateOf(String.format(Locale.US, "%.2f", defaultFirstHalf))
    }
    var splitFirstTitle by remember(tx.id) { mutableStateOf(entry.displayTitle) }
    var splitFirstCatId by remember(tx.id) { mutableStateOf(selectedCategoryId) }
    var splitSecondTitle by remember(tx.id) { mutableStateOf("${entry.displayTitle} (Part 2)") }
    var splitSecondCatId by remember(tx.id) {
        mutableStateOf(
            categories.firstOrNull { it.id != selectedCategoryId }?.id ?: selectedCategoryId
        )
    }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            scope.launch {
                MlKitDocumentScanner.persistMediaCopy(context, uri, prefix = "receipt")?.let { saved ->
                    receiptPath = saved
                }
            }
        }
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                MlKitDocumentScanner.persistMediaCopy(context, uri, prefix = "receipt")?.let { saved ->
                    receiptPath = saved
                }
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (sheetMode == "SPLIT") "Split Purchase" else "Checkbook Entry",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "${tx.dateIso} · ${MoneyFormat.dollarsAndCents(tx.amount)} · ${entry.sourceBadge}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButtonDelete(onDelete = {
                    onDelete()
                    onDismiss()
                })
            }

            if (tx.type == "EXPENSE" && tx.amount >= 0.02) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = sheetMode == "EDIT",
                        onClick = { sheetMode = "EDIT" },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Edit & Receipt") },
                    )
                    FilterChip(
                        selected = sheetMode == "SPLIT",
                        onClick = { sheetMode = "SPLIT" },
                        leadingIcon = { Icon(Icons.Outlined.CallSplit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Split Across 2 Categories") },
                    )
                }
            }

            if (sheetMode == "EDIT") {
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("Place / Payee") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Memo or Check # (e.g. Check #1042)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isCleared) "Cleared in Bank" else "Pending / Uncleared",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (isCleared) "Posted against your Diamond balance" else "Flagged as pending until it clears",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = isCleared,
                            onCheckedChange = { isCleared = it },
                        )
                    }
                }

                if (tx.type == "EXPENSE") {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.name) },
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { alwaysRule = !alwaysRule }
                            .padding(vertical = 4.dp),
                    ) {
                        Checkbox(
                            checked = alwaysRule,
                            onCheckedChange = { alwaysRule = it },
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Always categorize matching purchases like this",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                HorizontalDivider()

                // Receipt Photo Section
                Text(
                    text = "Receipt Photo",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )

                if (receiptPath.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(10.dp),
                        ) {
                            LocalStoredPhotoThumbnail(
                                storedPath = receiptPath,
                                contentDescription = "Receipt photo",
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showFullReceiptPreview = true },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Receipt Attached",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Tap thumbnail to inspect full receipt",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { receiptPath = "" }) {
                                Text("Remove")
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = {
                            val (_, uri) = MlKitDocumentScanner.createTempCameraCaptureUri(context, "receipt")
                            pendingCameraUri = uri
                            takePhotoLauncher.launch(uri)
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Camera")
                    }
                    OutlinedButton(
                        onClick = { pickPhotoLauncher.launch("image/*") },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gallery")
                    }
                }

                Button(
                    onClick = {
                        onSaveEdit(
                            titleText,
                            selectedCategoryId,
                            noteText,
                            isCleared,
                            receiptPath,
                            alwaysRule,
                        )
                        onDismiss()
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save Checkbook Changes", fontWeight = FontWeight.Bold)
                }
            } else {
                // SPLIT PURCHASE MODE
                val firstAmt = splitFirstAmountText.toDoubleOrNull() ?: 0.0
                val secondAmt = VirtualBucketsEngine.roundToCents((tx.amount - firstAmt).coerceAtLeast(0.0))
                val isValidSplit = firstAmt >= 0.01 && firstAmt <= (tx.amount - 0.01)

                Text(
                    text = "Divide ${MoneyFormat.dollarsAndCents(tx.amount)} across two budget categories with exact cent accuracy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.25 to "25%", 0.50 to "50%", 0.75 to "75%").forEach { (ratio, label) ->
                        AssistChip(
                            onClick = {
                                val computed = VirtualBucketsEngine.roundToCents(tx.amount * ratio)
                                splitFirstAmountText = String.format(Locale.US, "%.2f", computed)
                            },
                            label = { Text("$label Part 1") },
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Text("Part 1", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = splitFirstTitle,
                                onValueChange = { splitFirstTitle = it },
                                label = { Text("Label") },
                                singleLine = true,
                                modifier = Modifier.weight(1.3f),
                            )
                            OutlinedTextField(
                                value = splitFirstAmountText,
                                onValueChange = { splitFirstAmountText = it },
                                label = { Text("Amount ($)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = splitFirstCatId == cat.id,
                                    onClick = { splitFirstCatId = cat.id },
                                    label = { Text(cat.name) },
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Part 2 (Remainder)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = MoneyFormat.dollarsAndCents(secondAmt),
                                style = MaterialTheme.typography.titleMedium,
                                color = Emerald500,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        OutlinedTextField(
                            value = splitSecondTitle,
                            onValueChange = { splitSecondTitle = it },
                            label = { Text("Part 2 Label") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = splitSecondCatId == cat.id,
                                    onClick = { splitSecondCatId = cat.id },
                                    label = { Text(cat.name) },
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        onSplitTransaction(
                            splitFirstCatId,
                            firstAmt,
                            splitFirstTitle,
                            splitSecondCatId,
                            splitSecondTitle,
                        )
                        onDismiss()
                    },
                    enabled = isValidSplit,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Split Purchase Into 2 Entries", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showFullReceiptPreview && receiptPath.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { showFullReceiptPreview = false },
            title = { Text(titleText.ifBlank { "Receipt Photo" }, fontWeight = FontWeight.Bold) },
            text = {
                LocalStoredPhotoThumbnail(
                    storedPath = receiptPath,
                    contentDescription = "Full receipt preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
            },
            confirmButton = {
                TextButton(onClick = { showFullReceiptPreview = false }) {
                    Text("Close")
                }
            },
        )
    }
}

@Composable
private fun IconButtonDelete(onDelete: () -> Unit) {
    TextButton(onClick = onDelete) {
        Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = "Delete",
            tint = CoralWarn,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text("Delete", color = CoralWarn)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CameraOcrScannerSheet(
    initialMode: String = "RECEIPT", // RECEIPT | LOAN_ESTIMATE
    categories: List<BudgetCategoryEntity>,
    onDismiss: () -> Unit,
    onLogScannedReceipt: (
        merchantTitle: String,
        amount: Double,
        categoryId: String,
        dateIso: String,
        receiptPath: String,
        note: String,
        rawOcrText: String,
    ) -> Unit,
    onLoadScannedLoanEstimate: (ParsedLoanEstimateScan) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var scanMode by remember { mutableStateOf(initialMode) }
    var isScanning by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf("") }
    var persistedPhotoPath by remember { mutableStateOf("") }

    var parsedReceipt by remember { mutableStateOf<ParsedReceiptScan?>(null) }
    var latestReceiptRawOcrText by remember { mutableStateOf("") }
    var receiptMerchant by remember { mutableStateOf("") }
    var receiptAmountText by remember { mutableStateOf("") }
    var receiptDateIso by remember { mutableStateOf(LocalDate.now().toString()) }
    var receiptCategoryId by remember {
        mutableStateOf(categories.firstOrNull()?.id ?: "cat_shopping")
    }
    var receiptNote by remember { mutableStateOf("") }

    var parsedLoanEstimate by remember { mutableStateOf<ParsedLoanEstimateScan?>(null) }

    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }

    fun processImageUri(uri: Uri) {
        isScanning = true
        scanError = ""
        scope.launch {
            val savedPath = MlKitDocumentScanner.persistMediaCopy(
                context = context,
                sourceUri = uri,
                prefix = if (scanMode == "LOAN_ESTIMATE") "loan_est" else "receipt",
            ).orEmpty()
            persistedPhotoPath = savedPath

            MlKitDocumentScanner.recognizeTextFromUri(context, uri).fold(
                onSuccess = { rawText ->
                    isScanning = false
                    if (rawText.isBlank()) {
                        scanError = "No readable text found in photo. Try brighter lighting or a closer shot."
                        return@fold
                    }
                    if (scanMode == "LOAN_ESTIMATE") {
                        parsedLoanEstimate = DocumentOcrParser.parseLoanEstimateText(rawText)
                    } else {
                        latestReceiptRawOcrText = rawText
                        val rec = DocumentOcrParser.parseReceiptText(rawText)
                        parsedReceipt = rec
                        receiptMerchant = rec.merchantName
                        receiptAmountText = if (rec.totalAmount > 0.0) {
                            String.format(Locale.US, "%.2f", rec.totalAmount)
                        } else ""
                        receiptDateIso = rec.dateIso
                        receiptCategoryId = categories.firstOrNull { it.id == rec.suggestedCategoryId }?.id
                            ?: categories.firstOrNull()?.id
                            ?: "cat_shopping"
                        receiptNote = rec.taxAmount?.let {
                            String.format(Locale.US, "Scanned receipt (Tax $%.2f)", it)
                        } ?: "Scanned receipt"
                    }
                },
                onFailure = { err ->
                    isScanning = false
                    scanError = "On-device OCR error: ${err.message ?: "Unable to scan image"}"
                }
            )
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCaptureUri
        if (ok && uri != null) {
            processImageUri(uri)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            processImageUri(uri)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                text = "Pixel Camera & Photo Scanner",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = "100% on-device ML Kit text recognition — photos never leave your Pixel.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = scanMode == "RECEIPT",
                    onClick = { scanMode = "RECEIPT" },
                    leadingIcon = { Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Paper Receipt") },
                )
                FilterChip(
                    selected = scanMode == "LOAN_ESTIMATE",
                    onClick = { scanMode = "LOAN_ESTIMATE" },
                    leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Lender Loan Estimate") },
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = {
                        val (_, uri) = MlKitDocumentScanner.createTempCameraCaptureUri(context, "ocr")
                        pendingCaptureUri = uri
                        cameraLauncher.launch(uri)
                    },
                    enabled = !isScanning,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Snap Photo", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    enabled = !isScanning,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Image")
                }
            }

            if (isScanning) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 8.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    Text("Reading document on-device…", style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (scanError.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CoralWarn.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = scanError,
                        color = CoralWarn,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            if (scanMode == "RECEIPT" && parsedReceipt != null) {
                val rec = parsedReceipt!!
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (persistedPhotoPath.isNotBlank()) {
                                LocalStoredPhotoThumbnail(
                                    storedPath = persistedPhotoPath,
                                    contentDescription = "Scanned receipt",
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.confidenceNote,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Emerald500,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = rec.rawPreview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                )
                            }
                        }

                        OutlinedTextField(
                            value = receiptMerchant,
                            onValueChange = { receiptMerchant = it },
                            label = { Text("Merchant / Store") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = receiptAmountText,
                                onValueChange = { receiptAmountText = it },
                                label = { Text("Total ($)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = receiptDateIso,
                                onValueChange = { receiptDateIso = it },
                                label = { Text("Date (YYYY-MM-DD)") },
                                singleLine = true,
                                modifier = Modifier.weight(1.1f),
                            )
                        }

                        Text("Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = receiptCategoryId == cat.id,
                                    onClick = { receiptCategoryId = cat.id },
                                    label = { Text(cat.name) },
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val amt = receiptAmountText.toDoubleOrNull() ?: 0.0
                                onLogScannedReceipt(
                                    receiptMerchant,
                                    amt,
                                    receiptCategoryId,
                                    receiptDateIso,
                                    persistedPhotoPath,
                                    receiptNote,
                                    latestReceiptRawOcrText,
                                )
                                onDismiss()
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Brass500,
                                contentColor = Emerald950,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Receipt to Checkbook", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            if (scanMode == "LOAN_ESTIMATE" && parsedLoanEstimate != null) {
                val le = parsedLoanEstimate!!
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Text(
                            text = "Extracted Loan Estimate · ${le.lenderName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )

                        val metrics = buildList {
                            le.loanAmount?.let { add("Loan Amount" to MoneyFormat.wholeDollars(it)) }
                            le.interestRatePercent?.let { add("Interest Rate" to String.format(Locale.US, "%.3f%%", it)) }
                            le.monthlyPrincipalAndInterest?.let { add("Monthly P&I" to MoneyFormat.dollarsAndCents(it)) }
                            le.originationChargesDollars?.let { add("Sec. A Origination / Points" to MoneyFormat.wholeDollars(it)) }
                            le.servicesAndTitleDollars?.let { add("Title & Third-Party Fees" to MoneyFormat.wholeDollars(it)) }
                            if (le.lenderCreditsDollars > 0.0) add("Lender Credits" to "-${MoneyFormat.wholeDollars(le.lenderCreditsDollars)}")
                            le.totalClosingCostsDollars?.let { add("Total Closing Costs" to MoneyFormat.wholeDollars(it)) }
                            le.estimatedCashToCloseDollars?.let { add("Est. Cash to Close" to MoneyFormat.wholeDollars(it)) }
                        }

                        if (metrics.isEmpty()) {
                            Text(
                                text = "Detected text, but couldn't match standard CFPB Loan Estimate labels. Preview: ${le.rawPreview}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            metrics.forEach { (k, v) ->
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(v, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        le.junkFeeFlagMessage?.let { flagMsg ->
                            val isWarn = (le.originationPercentOfLoan ?: 0.0) > 1.25 || (le.originationChargesDollars ?: 0.0) > 4_500.0
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isWarn) CoralWarn.copy(alpha = 0.14f) else Emerald500.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(10.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isWarn) Icons.Outlined.WarningAmber else Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = if (isWarn) CoralWarn else Emerald500,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = flagMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isWarn) CoralWarn else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onLoadScannedLoanEstimate(le)
                                onDismiss()
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Brass500,
                                contentColor = Emerald950,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Load Into Mortgage Quote Checker →", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
