package com.mandionline.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mandionline.app.R
import com.mandionline.app.ui.AppViewModel
import com.mandionline.app.ui.theme.MandiColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageScreen(vm: AppViewModel, fromSettings: Boolean) {
    var selected by remember { mutableStateOf(vm.currentLanguage()) }
    Scaffold(
        bottomBar = {
            Button(
                onClick = { vm.chooseLanguage(selected, fromSettings) },
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).height(52.dp),
                shape = RoundedCornerShape(12.dp),
            ) { Text(stringResource(R.string.continue_btn), fontSize = 17.sp) }
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text("🌾", fontSize = 40.sp)
                Text(
                    stringResource(R.string.choose_language),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            items(AppViewModel.LANGUAGES, key = { it.code }) { lang ->
                val isSel = lang.code == selected
                OutlinedCard(
                    onClick = { selected = lang.code },
                    border = BorderStroke(if (isSel) 2.dp else 0.5.dp, if (isSel) MandiColors.Green else MandiColors.Border),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(lang.nativeName, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                            if (lang.code !in AppViewModel.TRANSLATED) {
                                Text("${lang.englishName} · full translation coming soon", color = MandiColors.Gray, fontSize = 12.sp)
                            } else if (lang.code != "en") {
                                Text(lang.englishName, color = MandiColors.Gray, fontSize = 12.sp)
                            }
                        }
                        if (isSel) Text("✓", color = MandiColors.Green, fontSize = 20.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun ConsentScreen(vm: AppViewModel) {
    var agreed by remember { mutableStateOf(false) }
    Scaffold(
        bottomBar = {
            Column(Modifier.navigationBarsPadding().padding(16.dp)) {
                Row(
                    Modifier.fillMaxWidth().clickable { agreed = !agreed },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = agreed, onCheckedChange = { agreed = it })
                    Text(stringResource(R.string.consent_agree), fontSize = 15.sp)
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { vm.acceptConsent() },
                    enabled = agreed,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                ) { Text(stringResource(R.string.continue_btn), fontSize = 17.sp) }
            }
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.consent_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            ConsentPoint("📍", stringResource(R.string.consent_location))
            ConsentPoint("📱", stringResource(R.string.consent_distance))
            ConsentPoint("📞", stringResource(R.string.consent_phone))
            ConsentPoint("📢", stringResource(R.string.consent_ads))
        }
    }
}

@Composable
private fun ConsentPoint(icon: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(icon, fontSize = 22.sp)
        Text(text, fontSize = 16.sp, lineHeight = 22.sp)
    }
}
