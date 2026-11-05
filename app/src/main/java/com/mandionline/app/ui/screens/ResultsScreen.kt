package com.mandionline.app.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mandionline.app.R
import com.mandionline.app.data.SortOrder
import com.mandionline.app.ui.AppViewModel
import com.mandionline.app.ui.theme.MandiColors
import com.mandionline.app.util.Geo

/** Results screen, style C: mandi "price board". */
@Composable
fun ResultsScreen(vm: AppViewModel) {
    val lang = vm.currentLanguage()
    val district = vm.district ?: return
    val context = LocalContext.current
    var hasLocation by remember { mutableStateOf(Geo.hasPermission(context)) }
    var showCropDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        hasLocation = result.values.any { it }
        if (hasLocation) vm.refreshLocation()
    }
    LaunchedEffect(Unit) { if (hasLocation) vm.refreshLocation() }

    val rows = vm.rows()

    Scaffold(
        topBar = {
            Column(Modifier.background(MandiColors.Brown)) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 16.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { vm.back() }) { Text("←", fontSize = 22.sp, color = MandiColors.AmberLight) }
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.district_label, district.names.get(lang)),
                            color = MandiColors.AmberLight,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            stringResource(R.string.listing_count, rows.size),
                            color = MandiColors.AmberMid,
                            fontSize = 13.sp,
                        )
                    }
                }
                // Tehsil chips: All district + each tehsil
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item {
                        BoardChip(
                            stringResource(R.string.all_district, district.names.get(lang)),
                            vm.tehsilCode == null,
                        ) { vm.pickTehsil(null) }
                    }
                    items(district.tehsils, key = { it.code }) { t ->
                        BoardChip(t.names.get(lang), vm.tehsilCode == t.code) { vm.pickTehsil(t.code) }
                    }
                }
                // Crop chips
                val category = vm.categoryId?.let { vm.crops.category(it) }
                LazyRow(
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item {
                        BoardChip(
                            category?.names?.get(lang) ?: stringResource(R.string.all_crops),
                            vm.cropId == null,
                        ) { vm.pickCrop(vm.categoryId, null) }
                    }
                    items(category?.crops.orEmpty(), key = { it.id }) { c ->
                        BoardChip(c.names.get(lang), vm.cropId == c.id) { vm.pickCrop(c.categoryId, c.id) }
                    }
                    item { BoardChip(stringResource(R.string.select_crop) + " ▾", false) { showCropDialog = true } }
                }
            }
        },
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad)) {
            // Location strip
            item {
                if (hasLocation) {
                    Text(
                        "📍 " + stringResource(R.string.distance_on),
                        color = MandiColors.Brown,
                        fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().background(MandiColors.AmberLight).padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                } else {
                    Text(
                        "📍 " + stringResource(R.string.allow_location) + "  →",
                        color = MandiColors.Brown,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.fillMaxWidth()
                            .background(MandiColors.AmberLight)
                            .clickable {
                                permissionLauncher.launch(
                                    arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION),
                                )
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
            // Board header + sort
            item {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.header_seller_place), color = MandiColors.Gray, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    SortButton(vm)
                    Text(stringResource(R.string.header_price), color = MandiColors.Gray, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp, end = 8.dp))
                }
            }
            if (vm.loadFailed) {
                item { LoadFailed(vm) }
            } else if (rows.isEmpty()) {
                item {
                    Text(stringResource(R.string.no_listings), color = MandiColors.Gray, modifier = Modifier.padding(24.dp))
                }
            }
            items(rows, key = { it.listing.id }) { row ->
                PriceBoardRow(vm, row, lang) { vm.openDetail(row.listing.id) }
            }
        }
    }

    if (showCropDialog) CropDialog(vm, lang, onPick = { cat, crop -> vm.pickCrop(cat, crop) }) { showCropDialog = false }
}

@Composable
private fun BoardChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 14.sp) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MandiColors.Brown,
            labelColor = MandiColors.AmberLight,
            selectedContainerColor = MandiColors.AmberLight,
            selectedLabelColor = MandiColors.Brown,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MandiColors.AmberMid,
            selectedBorderColor = MandiColors.AmberLight,
        ),
    )
}

@Composable
private fun SortButton(vm: AppViewModel) {
    var open by remember { mutableStateOf(false) }
    val labels = mapOf(
        SortOrder.NEAREST to stringResource(R.string.sort_nearest),
        SortOrder.NEWEST to stringResource(R.string.sort_newest),
        SortOrder.PRICE_LOW to stringResource(R.string.sort_price_low),
        SortOrder.PRICE_HIGH to stringResource(R.string.sort_price_high),
        SortOrder.QUANTITY to stringResource(R.string.sort_qty),
    )
    Box {
        TextButton(onClick = { open = true }) {
            Text("⇅ " + labels.getValue(vm.sort), color = MandiColors.Green, fontSize = 13.sp)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            labels.forEach { (order, label) ->
                DropdownMenuItem(
                    text = { Text((if (order == vm.sort) "✓ " else "    ") + label) },
                    onClick = { vm.sort = order; open = false },
                )
            }
        }
    }
}

/**
 * Full crop list with search, grouped by category. [forSelling] hides "All crops" and makes
 * category headings non-clickable (a seller must pick an exact crop).
 */
@Composable
fun CropDialog(
    vm: AppViewModel,
    lang: String,
    forSelling: Boolean = false,
    onPick: (categoryId: String?, cropId: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var q by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.back)) } },
        title = { Text(stringResource(R.string.select_crop)) },
        text = {
            Column {
                OutlinedTextField(
                    value = q,
                    onValueChange = { q = it },
                    placeholder = { Text(stringResource(R.string.search_crop_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                val needle = q.trim().lowercase()
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    if (!forSelling) item {
                        Text(
                            stringResource(R.string.all_crops),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.fillMaxWidth()
                                .clickable { onPick(null, null); onDismiss() }
                                .padding(vertical = 12.dp),
                        )
                    }
                    vm.crops.categories.forEach { cat ->
                        val crops = cat.crops.filter { c -> needle.isEmpty() || c.names.all().any { it.lowercase().contains(needle) } }
                        if (crops.isNotEmpty()) {
                            item(key = "c" + cat.id) {
                                Text(
                                    categoryEmoji(cat.id) + "  " + cat.names.get(lang),
                                    color = MandiColors.Brown,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.fillMaxWidth()
                                        .clickable(enabled = !forSelling) { onPick(cat.id, null); onDismiss() }
                                        .padding(top = 14.dp, bottom = 6.dp),
                                )
                            }
                            items(crops, key = { "k" + it.id }) { c ->
                                Text(
                                    c.names.get(lang),
                                    fontSize = 16.sp,
                                    modifier = Modifier.fillMaxWidth()
                                        .clickable { onPick(cat.id, c.id); onDismiss() }
                                        .padding(start = 28.dp, top = 10.dp, bottom = 10.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
    )
}
