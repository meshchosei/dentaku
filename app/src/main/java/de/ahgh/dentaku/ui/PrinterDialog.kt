package de.ahgh.dentaku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import de.ahgh.dentaku.printer.FoundPrinter
import de.ahgh.dentaku.printer.PrintDensity
import de.ahgh.dentaku.printer.PrinterConfig
import de.ahgh.dentaku.printer.PrinterDriverRegistry

private val DialogShape = RoundedCornerShape(2.dp)
private const val INACTIVE = 0.28f

/**
 * Kompaktes Drucker-Menü (Android): Treiber-Profil, gespeicherter Drucker, Schwärzung, Testdruck und BLE-Suche.
 * Rahmenlos im Bauhaus-Stil wie das Seitenmenü: aktiv voll und fett, inaktiv gedimmt.
 */
@Composable
fun PrinterDialog(
    config: PrinterConfig,
    profiles: List<PrinterDriverRegistry.Profile>,
    activeDriverName: String,
    found: List<FoundPrinter>,
    scanning: Boolean,
    busy: Boolean,
    status: String?,
    onScan: () -> Unit,
    onSelect: (FoundPrinter) -> Unit,
    onDensity: (PrintDensity) -> Unit,
    onDriver: (String) -> Unit,
    onTestPrint: () -> Unit,
    onPrintTape: () -> Unit,
    onForget: () -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(DialogShape)
                .background(p.surface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PrinterIcon(p.ink, Modifier.size(24.dp))
                Spacer(Modifier.size(10.dp))
                Text("Receipt printer", color = p.ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            HorizontalDivider(color = p.outline.copy(alpha = 0.4f))

            // Treiber-Profil: Auto erkennt das Gerät, sonst fest gewählt
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Driver", color = p.inkMuted, fontSize = 14.sp)
                profiles.forEach { pr ->
                    Choice(pr.label, pr.id == config.driver) { onDriver(pr.id) }
                }
            }

            // Gespeicherter Drucker
            if (config.address != null) {
                Column {
                    Text(config.name ?: activeDriverName, color = p.ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "${config.address}  ·  $activeDriverName",
                        color = p.inkMuted, fontSize = 13.sp, fontFamily = FontFamily.Monospace
                    )
                }
                // Schwärzung
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Density", color = p.inkMuted, fontSize = 14.sp)
                    PrintDensity.entries.forEach { d ->
                        val active = d == config.density
                        Choice(d.label, active) { onDensity(d) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Action("Print tape", enabled = !busy, onClick = onPrintTape)
                    Action("Test print", enabled = !busy, onClick = onTestPrint)
                    Action("Forget", enabled = !busy, onClick = onForget)
                }
            } else {
                Text(
                    "No printer selected. Switch on your printer (e.g. MKW01 / MXW01) and search.",
                    color = p.inkMuted, fontSize = 14.sp
                )
            }

            HorizontalDivider(color = p.outline.copy(alpha = 0.4f))

            // Suche
            Row(verticalAlignment = Alignment.CenterVertically) {
                Action(if (scanning) "Searching…" else "Search printers", enabled = !scanning && !busy, onClick = onScan)
            }
            if (found.isNotEmpty()) {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 200.dp)) {
                    items(found, key = { it.address }) { f ->
                        val saved = f.address == config.address
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(DialogShape)
                                .clickable(role = Role.Button, onClickLabel = "Use printer") { onSelect(f) }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                f.name ?: "Unknown printer", color = p.ink, fontSize = 15.sp,
                                fontWeight = if (saved) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(listOfNotNull(f.address, f.driverName, "${f.rssi} dBm").joinToString("  ·  "),color = p.inkMuted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }

            if (status != null) Text(status, color = p.inkMuted, fontSize = 13.sp)

            Spacer(Modifier.height(2.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Action("Done", enabled = true, onClick = onDismiss)
            }
        }
    }
}

@Composable
private fun Choice(label: String, active: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Text(
        label,
        color = p.ink,
        fontSize = 15.sp,
        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
        modifier = Modifier
            .alpha(if (active) 1f else INACTIVE)
            .clip(DialogShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp)
    )
}

@Composable
private fun Action(label: String, enabled: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Text(
        label,
        color = p.ink,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .alpha(if (enabled) 1f else INACTIVE)
            .clip(DialogShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp)
    )
}
