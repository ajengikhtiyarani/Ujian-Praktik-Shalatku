package com.example.shalatku

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.shalatku.ui.theme.ShalatkuTheme
@Composable
fun PrayerDetailScreen(
    prayer: Prayer?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (prayer == null) {
            Text("Prayer not found", style = MaterialTheme.typography.headlineSmall)
        } else {
            Text(prayer.name, style = MaterialTheme.typography.headlineMedium)
            Text(prayer.time, style = MaterialTheme.typography.titleLarge)
        }
        Button(onClick = onBack, modifier = Modifier.padding(top = 16.dp)) {
            Text("Back")
        }
    }
}

fun getPrayerByName(prayers: List<Prayer>, name: String): Prayer? =
    prayers.find { it.name == name }

@Preview(showBackground = true)
@Composable
fun PrayerDetailScreenPreview() {
    ShalatkuTheme {
        PrayerDetailScreen(prayer = samplePrayers.first(), onBack = {})
    }
}
