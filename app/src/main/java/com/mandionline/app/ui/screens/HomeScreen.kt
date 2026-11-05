package com.mandionline.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mandionline.app.R
import com.mandionline.app.data.CropCategory
import com.mandionline.app.ui.AfterLogin
import com.mandionline.app.ui.AppViewModel
import com.mandionline.app.ui.theme.MandiColors

/** Home screen, style B: big location selector, big category tiles, big Sell button. */
@Composable
fun HomeScreen(vm: AppViewModel, snackbar: SnackbarHostState) {
    val lang = vm.currentLanguage()
    var showAllCategories by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Button(
                onClick = { vm.requireLogin(AfterLogin.SELL) },
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).height(56.dp),
                shape = RoundedCornerShape(12.dp),
            ) { Text("＋  " + stringResource(R.string.sell_your_crop), fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()),
        ) {
            // Title row
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("🌾", fontSize = 26.sp)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.app_name),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MandiColors.GreenDark,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { vm.openLanguage() }) {
                    Text("अ/A", color = MandiColors.Green, fontSize = 16.sp)
                }
                TextButton(onClick = { vm.requireLogin(AfterLogin.ACCOUNT) }) {
                    Text("👤 " + stringResource(R.string.me), color = MandiColors.Green, fontSize = 16.sp)
                }
            }

            // Big location selector
            val d = vm.district
            Row(
                Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(BorderStroke(1.5.dp, MandiColors.Green), RoundedCornerShape(12.dp))
                    .clickable { vm.openPlacePicker() }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("📍", fontSize = 22.sp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (d == null) stringResource(R.string.choose_district)
                        else stringResource(R.string.district_label, d.names.get(lang)),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (d != null) {
                        Text(vm.locations.state(d.stateCode)?.names?.get(lang).orEmpty(), color = MandiColors.Gray, fontSize = 13.sp)
                    }
                }
                Text("▾", fontSize = 20.sp, color = MandiColors.Green)
            }

            // Category tiles
            SectionTitle(stringResource(R.string.crop_categories), Modifier.padding(horizontal = 16.dp))
            Spacer(Modifier.height(10.dp))
            val cats = vm.crops.categories
            val shown: List<CropCategory?> =
                if (showAllCategories) cats else cats.take(5) + listOf(null) // null = "More" tile
            shown.chunked(3).forEach { rowCats ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowCats.forEach { cat ->
                        CategoryTile(
                            emoji = if (cat == null) "⋯" else categoryEmoji(cat.id),
                            label = cat?.names?.get(lang) ?: stringResource(R.string.more),
                            colors = tileColors(cat?.id),
                            modifier = Modifier.weight(1f),
                        ) {
                            if (cat == null) showAllCategories = true else vm.openResults(category = cat.id)
                        }
                    }
                    repeat(3 - rowCats.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            // Preview of listings in the district (style C rows)
            if (d != null) {
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionTitle(stringResource(R.string.nearby_listings), Modifier.weight(1f))
                    OutlinedButton(onClick = { vm.openResults(category = null) }) {
                        Text(stringResource(R.string.see_all))
                    }
                }
                Spacer(Modifier.height(6.dp))
                val preview = vm.rows(limitToFilters = false).take(4)
                if (vm.loadFailed) {
                    LoadFailed(vm)
                } else if (preview.isEmpty()) {
                    Text(
                        stringResource(R.string.no_listings),
                        color = MandiColors.Gray,
                        modifier = Modifier.padding(16.dp),
                    )
                } else {
                    preview.forEach { row ->
                        PriceBoardRow(vm, row, lang) { vm.openResults(category = null); vm.openDetail(row.listing.id) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

private data class TileColors(val bg: Color, val fg: Color)

private fun tileColors(categoryId: String?): TileColors = when (categoryId) {
    "grains", "fodder", "cash" -> TileColors(MandiColors.GreenLight, MandiColors.GreenDark)
    "pulses", "oilseeds", "spices", "dryfruits" -> TileColors(MandiColors.AmberLight, MandiColors.Brown)
    "vegetables", "fruits", "flowers" -> TileColors(MandiColors.CoralLight, MandiColors.Coral)
    else -> TileColors(MandiColors.GrayLight, MandiColors.Gray)
}

@Composable
private fun CategoryTile(
    emoji: String,
    label: String,
    colors: TileColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.bg)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 30.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                label,
                color = colors.fg,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
