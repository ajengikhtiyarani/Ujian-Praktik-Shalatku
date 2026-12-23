package com.example.shalatku

import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.shalatku.ui.theme.ShalatkuTheme
data class CalculationMethodOption(val code: Int, val label: String)
val calculationMethods = listOf(
    CalculationMethodOption(3, "Muslim World League"),
    CalculationMethodOption(2, "ISNA (North America)"),
    CalculationMethodOption(5, "Egyptian General Authority"),
    CalculationMethodOption(4, "Umm al-Qura, Makkah"),
    CalculationMethodOption(1, "University of Islamic Sciences, Karachi"),
    CalculationMethodOption(7, "Institute of Geophysics, Tehran"),
    CalculationMethodOption(11, "Majlis Ugama Islam Singapura"),
    CalculationMethodOption(20, "Kemenag RI (Indonesia)"),
)

data class MadhabOption(val code: Int, val label: String)

val madhabOptions = listOf(
    MadhabOption(0, "Shafii / Maliki / Hanbali"),
    MadhabOption(1, "Hanafi"),
)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SettingsScreen(
    madhab: Int,
    calculationMethod: Int,
    adzanNotificationsEnabled: Boolean,
    onMadhabSelected: (Int) -> Unit,
    onCalculationMethodSelected: (Int) -> Unit,
    onAdzanNotificationsToggled: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(Modifier.fillMaxSize().padding(innerPadding)) {
            item { SectionHeader("Madhab (affects Asr timing)") }
            item {
                ChipRow(
                    options = madhabOptions.map { it.code to it.label },
                    selected = madhab,
                    onSelected = onMadhabSelected
                )
            }
            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item { SectionHeader("Calculation method") }
            items(calculationMethods, key = { it.code }) { option ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(option.label, style = MaterialTheme.typography.bodyLarge)
                    RadioButton(
                        selected = calculationMethod == option.code,
                        onClick = { onCalculationMethodSelected(option.code) }
                    )
                }
            }
            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item { SectionHeader("Notifications") }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Adzan notifications", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "One notification per prayer time, every day",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(checked = adzanNotificationsEnabled, onCheckedChange = onAdzanNotificationsToggled)
                }
            }
            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item { SectionHeader("About") }
            item {
                Image(
                    painter = painterResource(R.drawable.uii_logo),
                    contentDescription = "Universitas Islam Indonesia logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).height(40.dp)
                )
            }
            item { AppVersionRow() }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun ChipRow(options: List<Pair<Int, String>>, selected: Int, onSelected: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (code, label) ->
            FilterChip(selected = selected == code, onClick = { onSelected(code) }, label = { Text(label) })
        }
    }
}

@Composable
private fun AppVersionRow() {
    val context = LocalContext.current
    val versionName = remember(context) {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "unknown"
        } catch (e: PackageManager.NameNotFoundException) {
            "unknown"
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Shalatku", style = MaterialTheme.typography.bodyLarge)
        Text("v$versionName", style = MaterialTheme.typography.bodyMedium)
    }
}

@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    ShalatkuTheme {
        SettingsScreen(
            madhab = 0,
            calculationMethod = 2,
            adzanNotificationsEnabled = false,
            onMadhabSelected = {},
            onCalculationMethodSelected = {},
            onAdzanNotificationsToggled = {},
            onBack = {}
        )
    }
}
