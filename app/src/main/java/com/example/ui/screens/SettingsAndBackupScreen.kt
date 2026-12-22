package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.HospitalSettings
import com.example.ui.components.Mnh3DCard
import com.example.ui.theme.LocalMnhColors
import com.example.util.BackupFileEntry
import com.example.util.BackupManager
import com.example.util.PdfAndShareHelper

@Composable
fun SettingsAndBackupScreen(
    settings: HospitalSettings,
    backupFiles: List<BackupFileEntry>,
    userEmail: String?,
    onSaveSettings: (HospitalSettings) -> Unit,
    onRunBackupNow: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val mnh = LocalMnhColors.current

    var hospitalName by remember(settings) { mutableStateOf(settings.hospitalName) }
    var subtitle by remember(settings) { mutableStateOf(settings.hospitalSubtitle) }
    var doctorName by remember(settings) { mutableStateOf(settings.doctorName) }
    var qualification by remember(settings) { mutableStateOf(settings.qualification) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var phone1 by remember(settings) { mutableStateOf(settings.phonePrimary) }
    var phone2 by remember(settings) { mutableStateOf(settings.phoneSecondary) }
    var openingDate by remember(settings) { mutableStateOf(settings.openingDate) }
    var totalBeds by remember(settings) { mutableStateOf(settings.totalBeds.toString()) }
    var defaultOpd by remember(settings) { mutableStateOf(settings.defaultOpdFee.toInt().toString()) }
    var defaultBed by remember(settings) { mutableStateOf(settings.defaultBedCharge.toInt().toString()) }
    var uhidPrefix by remember(settings) { mutableStateOf(settings.uhidPrefix) }
    var darkUnderline by remember(settings) { mutableStateOf(settings.darkUnderlineName) }
    var darkTheme by remember(settings) { mutableStateOf(settings.darkThemeEnabled) }
    var autoBackup by remember(settings) { mutableStateOf(settings.autoDailyBackup) }
    var backupTreeUri by remember(settings) { mutableStateOf(settings.backupTreeUri) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            backupTreeUri = uri.toString()
            onSaveSettings(settings.copy(backupTreeUri = uri.toString()))
        }
    }

    val localSingleFolder = remember { BackupManager.getSingleBackupFolder(context).absolutePath }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Customize Hospital & Single-Folder Backup",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        }

        // Single Folder 24h Date-by-Date Backup Controls
        item {
            Mnh3DCard(accentColor = mnh.birthViolet) {
                Text(
                    text = "24h Date-by-Date Single Folder Backup",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "All PDFs & daily JSON/CSV backups are stored date-by-date inside one single folder:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = localSingleFolder,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                if (backupTreeUri.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Synced External Folder: $backupTreeUri",
                        style = MaterialTheme.typography.labelSmall,
                        color = mnh.emerald,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onRunBackupNow,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("backup_now_button"),
                    ) {
                        Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.padding(2.dp))
                        Text("Backup Today")
                    }
                    OutlinedButton(
                        onClick = { folderPickerLauncher.launch(null) },
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.padding(2.dp))
                        Text("Pick Folder")
                    }
                }
            }
        }

        // Self-Customise Hospital Settings
        item {
            Mnh3DCard(accentColor = mnh.emerald) {
                Text(
                    text = "Self-Customise Hospital & App Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = hospitalName,
                    onValueChange = { hospitalName = it },
                    label = { Text("Hospital Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Tagline / Subtitle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = doctorName,
                    onValueChange = { doctorName = it },
                    label = { Text("Doctor Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = qualification,
                    onValueChange = { qualification = it },
                    label = { Text("Qualification / Speciality") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Hospital Location & PIN") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone1,
                        onValueChange = { phone1 = it },
                        label = { Text("Phone 1") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = phone2,
                        onValueChange = { phone2 = it },
                        label = { Text("Phone 2") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = openingDate,
                        onValueChange = { openingDate = it },
                        label = { Text("Opening Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f),
                    )
                    OutlinedTextField(
                        value = totalBeds,
                        onValueChange = { totalBeds = it },
                        label = { Text("Total Beds") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.7f),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = defaultOpd,
                        onValueChange = { defaultOpd = it },
                        label = { Text("OPD Fee (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = defaultBed,
                        onValueChange = { defaultBed = it },
                        label = { Text("Bed Charge (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = uhidPrefix,
                        onValueChange = { uhidPrefix = it },
                        label = { Text("UHID Prefix") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                SettingToggleRow("Dark Underline on Patient Names", darkUnderline) { darkUnderline = it }
                SettingToggleRow("Night Mode Theme (Day / Night)", darkTheme) { darkTheme = it }
                SettingToggleRow("Auto 24h Date-by-Date Backup", autoBackup) { autoBackup = it }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSaveSettings(
                            settings.copy(
                                hospitalName = hospitalName,
                                hospitalSubtitle = subtitle,
                                doctorName = doctorName,
                                qualification = qualification,
                                address = address,
                                phonePrimary = phone1,
                                phoneSecondary = phone2,
                                openingDate = openingDate,
                                totalBeds = totalBeds.toLongOrNull()?.coerceIn(1L, 100L) ?: 20L,
                                defaultOpdFee = defaultOpd.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 200.0,
                                defaultBedCharge = defaultBed.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 800.0,
                                uhidPrefix = uhidPrefix,
                                darkUnderlineName = darkUnderline,
                                darkThemeEnabled = darkTheme,
                                autoDailyBackup = autoBackup,
                                backupTreeUri = backupTreeUri,
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_settings_button"),
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null)
                    Spacer(modifier = Modifier.padding(4.dp))
                    Text("Save & Sync All Custom Settings")
                }
            }
        }

        // Saved Files in Single Date-by-Date Folder
        item {
            Text(
                text = "Saved Documents & Backups (${backupFiles.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        if (backupFiles.isEmpty()) {
            item {
                Mnh3DCard {
                    Text(
                        text = "Tap 'Backup Today' or generate any patient PDF to see date-by-date files here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(backupFiles, key = { it.file.absolutePath }) { entry ->
                Mnh3DCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${entry.dateLabel} • ${entry.sizeKb} KB",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row {
                            if (entry.name.endsWith(".pdf", true)) {
                                IconButton(onClick = { PdfAndShareHelper.openPdf(context, entry.file) }) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = "Open PDF", tint = mnh.birthViolet)
                                }
                            }
                            IconButton(onClick = { BackupManager.shareBackupFile(context, entry.file) }) {
                                Icon(Icons.Filled.Share, contentDescription = "Share backup file", tint = mnh.emerald)
                            }
                        }
                    }
                }
            }
        }

        // Account & Sign Out
        item {
            Mnh3DCard(accentColor = mnh.emergencyRed) {
                Text("Cloud Sync Account", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = userEmail ?: "Signed in with Google",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = mnh.emergencyRed),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.padding(4.dp))
                    Text("Sign Out")
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
