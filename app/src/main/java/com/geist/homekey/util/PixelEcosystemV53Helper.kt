package com.geist.homekey.util

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.net.Uri
import androidx.core.content.FileProvider
import com.geist.homekey.MainActivity
import com.geist.homekey.data.AppSettingEntity
import com.geist.homekey.data.HomeKeyDao
import com.geist.homekey.domain.CompleteDossierPacketInput
import com.geist.homekey.domain.DynamicPixelShortcutSpec
import com.geist.homekey.domain.FlagshipV53Engine
import com.geist.homekey.domain.RollingVaultSnapshotMeta
import com.geist.homekey.network.VaultSerializer
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object RollingVaultSnapshotManager {

    private const val DIR_NAME = "rolling_snapshots"
    private const val MAX_SNAPSHOTS = 7

    private val displayFmt: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.US)

    private fun snapshotDir(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun captureSnapshot(
        context: Context,
        dao: HomeKeyDao,
        reasonLabel: String,
    ): RollingVaultSnapshotMeta? {
        return runCatching {
            val dir = snapshotDir(context)
            val nowMs = System.currentTimeMillis()
            val snapId = "snap_$nowMs"
            val vaultJsonStr = VaultSerializer.exportVaultJson(dao)
            val vaultObj = JSONObject(vaultJsonStr)
            val acctsCount = vaultObj.optJSONArray("financialAccounts")?.length() ?: 0
            val txsCount = vaultObj.optJSONArray("transactions")?.length() ?: 0

            val wrapper = JSONObject()
                .put("snapshotId", snapId)
                .put("reasonLabel", reasonLabel.trim().ifBlank { "Manual Safety Restore Point" })
                .put("createdAtEpochMs", nowMs)
                .put("accountsCount", acctsCount)
                .put("transactionsCount", txsCount)
                .put("vault", vaultObj)

            val outFile = File(dir, "$snapId.json")
            outFile.writeText(wrapper.toString(), Charsets.UTF_8)
            outFile.setLastModified(nowMs)

            FlagshipV53Engine.pruneRollingSnapshotFiles(dir, MAX_SNAPSHOTS)
            readMetaFromFile(outFile)
        }.getOrNull()
    }

    fun listSnapshots(context: Context): List<RollingVaultSnapshotMeta> {
        val dir = snapshotDir(context)
        val kept = FlagshipV53Engine.pruneRollingSnapshotFiles(dir, MAX_SNAPSHOTS)
        return kept.mapNotNull { readMetaFromFile(it) }
            .sortedByDescending { it.createdAtEpochMs }
    }

    suspend fun restoreSnapshot(
        context: Context,
        dao: HomeKeyDao,
        snapshotId: String,
    ): Result<String> {
        return runCatching {
            val dir = snapshotDir(context)
            val targetFile = File(dir, "$snapshotId.json")
            require(targetFile.exists()) { "Snapshot $snapshotId not found on device." }

            val wrapper = JSONObject(targetFile.readText(Charsets.UTF_8))
            val reason = wrapper.optString("reasonLabel", "Restore Point")
            val vaultObj = wrapper.optJSONObject("vault")
                ?: error("Snapshot payload missing vault object.")

            // Exact rollback: clear mutable entities (preserving local-only Plaid & Google OAuth tokens)
            dao.clearAllFinancialAccounts()
            dao.clearAllCategories()
            dao.clearAllTransactions()
            dao.clearAllRecurringBills()
            dao.clearAllHouseDeposits()
            dao.clearAllSavedProperties()

            val restoredRecords = VaultSerializer.importAndMergeVaultJson(
                dao = dao,
                rawJson = vaultObj.toString(),
                overwriteGoalAlways = true,
            )

            vaultObj.optJSONObject("settings")?.let { settingsObj ->
                val toRestore = mutableListOf<AppSettingEntity>()
                val keys = settingsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (k.isNotBlank()) {
                        toRestore.add(AppSettingEntity(k, settingsObj.optString(k, "")))
                    }
                }
                if (toRestore.isNotEmpty()) {
                    dao.upsertSettings(toRestore)
                }
            }

            "$reason ($restoredRecords records restored)"
        }
    }

    private fun readMetaFromFile(file: File): RollingVaultSnapshotMeta? {
        return runCatching {
            val obj = JSONObject(file.readText(Charsets.UTF_8))
            val createdMs = obj.optLong("createdAtEpochMs", file.lastModified())
            val dt = Instant.ofEpochMilli(createdMs).atZone(ZoneId.systemDefault())
            RollingVaultSnapshotMeta(
                snapshotId = obj.optString("snapshotId", file.nameWithoutExtension),
                fileName = file.name,
                reasonLabel = obj.optString("reasonLabel", "Safety Snapshot"),
                createdAtEpochMs = createdMs,
                createdAtDisplayLabel = displayFmt.format(dt),
                accountsCount = obj.optInt("accountsCount", 0),
                transactionsCount = obj.optInt("transactionsCount", 0),
                fileSizeBytes = file.length(),
            )
        }.getOrNull()
    }
}

object DynamicLauncherShortcutHelper {

    fun syncContextSmartShortcuts(
        context: Context,
        specs: List<DynamicPixelShortcutSpec>,
    ): Int {
        return runCatching {
            val mgr = context.getSystemService(ShortcutManager::class.java) ?: return 0
            val maxAllowed = mgr.maxShortcutCountPerActivity.coerceAtLeast(4)
            val shortcuts = specs.take(minOf(4, maxAllowed)).map { spec ->
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(spec.deepLinkUri),
                    context,
                    MainActivity::class.java,
                ).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val iconRes = when {
                    spec.shortcutId.contains("three_account") -> android.R.drawable.ic_menu_sort_by_size
                    spec.shortcutId.contains("payday") -> android.R.drawable.ic_menu_agenda
                    spec.shortcutId.contains("ask_checkbook") -> android.R.drawable.ic_menu_search
                    else -> android.R.drawable.ic_menu_myplaces
                }
                ShortcutInfo.Builder(context, spec.shortcutId)
                    .setShortLabel(spec.shortLabel)
                    .setLongLabel(spec.longLabel)
                    .setRank(spec.rank)
                    .setIcon(Icon.createWithResource(context, iconRes))
                    .setIntent(intent)
                    .build()
            }
            mgr.dynamicShortcuts = shortcuts
            shortcuts.size
        }.getOrDefault(0)
    }
}

object CompleteDossierZipExporter {

    fun writeAndShareDossierZip(
        context: Context,
        input: CompleteDossierPacketInput,
    ): Result<File> {
        return runCatching {
            val exportsDir = File(context.cacheDir, "exports")
            if (!exportsDir.exists()) exportsDir.mkdirs()

            val zipBytes = FlagshipV53Engine.buildCompleteDossierZipBytes(input)
            val safeDate = input.generatedDateIso.replace(Regex("[^0-9-]"), "")
                .ifBlank { "Today" }
            val zipFile = File(exportsDir, "HomeKey_Complete_Dossier_$safeDate.zip")
            zipFile.writeBytes(zipBytes)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                zipFile,
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_SUBJECT, "HomeKey PA Homebuyer & Financial Dossier ($safeDate)")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Attached: HomeKey Complete PA Homebuyer, Seasoned Funds, Closing Wire & 3-Account Smart Budget Dossier (.zip).",
                )
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Realtor & Loan-Officer .zip Packet").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            zipFile
        }
    }
}
