package com.mandionline.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mandionline.app.R
import com.mandionline.app.data.FREE_PHOTOS
import com.mandionline.app.data.QtyUnit
import com.mandionline.app.ui.AppViewModel
import com.mandionline.app.ui.theme.MandiColors
import com.mandionline.app.util.Geo
import com.mandionline.app.util.Photos

/** "Sell your crop": one page with big fields. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellScreen(vm: AppViewModel, snackbar: SnackbarHostState) {
    val f = vm.sell
    val lang = vm.currentLanguage()
    val context = LocalContext.current
    var showCropDialog by remember { mutableStateOf(false) }
    var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }

    val gpsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r[Manifest.permission.ACCESS_FINE_LOCATION] == true) vm.captureGps()
        else vm.message = R.string.err_gps_permission
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = cameraUri
        if (ok && uri != null) vm.addPhoto(Uri.parse(uri))
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.addPhoto(uri)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.sell_your_crop)) },
                navigationIcon = { TextButton(onClick = { vm.back() }) { Text("←", fontSize = 22.sp) } },
            )
        },
        bottomBar = {
            Column(Modifier.navigationBarsPadding().imePadding().padding(16.dp)) {
                f.error?.let {
                    Text(stringResource(it), color = MandiColors.Coral, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 8.dp))
                }
                Button(
                    onClick = { vm.postListing() },
                    enabled = !f.posting && !f.addingPhoto,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    if (f.posting) {
                        CircularProgressIndicator(Modifier.size(24.dp), color = MandiColors.GreenLight)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.posting), fontSize = 17.sp)
                    } else {
                        Text(stringResource(R.string.post_listing), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Crop
            StepTitle("1", stringResource(R.string.step_crop))
            val crop = f.cropId?.let { vm.crops.crop(it) }
            BigSelector(
                icon = categoryEmoji(crop?.categoryId),
                text = crop?.names?.get(lang) ?: stringResource(R.string.select_crop),
                filled = crop != null,
            ) { showCropDialog = true }
            OutlinedTextField(
                value = f.variety,
                onValueChange = { f.variety = it.take(60) },
                label = { Text(stringResource(R.string.variety_optional)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            // 2. Quantity
            StepTitle("2", stringResource(R.string.step_quantity))
            OutlinedTextField(
                value = f.quantity,
                onValueChange = { f.quantity = it.filter { c -> c.isDigit() || c == '.' }.take(9) },
                label = { Text(stringResource(R.string.quantity)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QtyUnit.entries) { u ->
                    FilterChip(
                        selected = f.unit == u,
                        onClick = { f.unit = u },
                        label = { Text(unitLabel(u), fontSize = 15.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MandiColors.Green,
                            selectedLabelColor = MandiColors.GreenLight,
                        ),
                    )
                }
            }

            // 3. Price
            StepTitle("3", stringResource(R.string.step_price))
            OutlinedTextField(
                value = f.price,
                onValueChange = { f.price = it.filter { c -> c.isDigit() }.take(8) },
                label = { Text(stringResource(R.string.price_per, unitLabel(f.unit))) },
                prefix = { Text("₹ ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.negotiable), fontSize = 16.sp, modifier = Modifier.weight(1f))
                Switch(checked = f.negotiable, onCheckedChange = { f.negotiable = it })
            }

            // 4. Place
            StepTitle("4", stringResource(R.string.step_place))
            val d = f.district
            BigSelector(
                icon = "📍",
                text = d?.let { stringResource(R.string.district_label, it.names.get(lang)) } ?: stringResource(R.string.choose_district),
                filled = d != null,
            ) { vm.openPlacePicker(forSelling = true) }
            if (d != null) {
                Text(stringResource(R.string.choose_tehsil), color = MandiColors.Gray, fontSize = 14.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(d.tehsils, key = { it.code }) { t ->
                        FilterChip(
                            selected = f.tehsilCode == t.code,
                            onClick = { f.tehsilCode = t.code },
                            label = { Text(t.names.get(lang), fontSize = 15.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MandiColors.Green,
                                selectedLabelColor = MandiColors.GreenLight,
                            ),
                        )
                    }
                }
            }

            // 5. GPS
            StepTitle("5", stringResource(R.string.step_gps))
            Text(stringResource(R.string.gps_hint), color = MandiColors.Gray, fontSize = 14.sp, lineHeight = 20.sp)
            val fix = f.fix
            if (fix != null) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MandiColors.GreenLight).padding(12.dp),
                ) {
                    Text("✓ " + stringResource(R.string.gps_saved), color = MandiColors.GreenDark, fontWeight = FontWeight.SemiBold)
                    Text(
                        String.format(java.util.Locale.US, "%.5f, %.5f", fix.point.lat, fix.point.lng) + "  ·  " +
                            stringResource(R.string.gps_accuracy, fix.accuracyM.toInt()),
                        color = if (fix.accuracyM > 100) MandiColors.Coral else MandiColors.Gray,
                        fontSize = 13.sp,
                    )
                    if (fix.accuracyM > 100) Text(stringResource(R.string.gps_weak), color = MandiColors.Coral, fontSize = 13.sp)
                    TextButton(onClick = {
                        val uri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${fix.point.lat},${fix.point.lng}")
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    }) { Text(stringResource(R.string.check_on_map)) }
                }
            }
            OutlinedButton(
                onClick = {
                    if (Geo.hasFinePermission(context)) vm.captureGps()
                    else gpsPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                },
                enabled = !f.findingGps,
                border = BorderStroke(1.5.dp, MandiColors.Green),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                if (f.findingGps) {
                    CircularProgressIndicator(Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.gps_finding))
                } else {
                    Text("📍  " + stringResource(if (fix == null) R.string.gps_capture else R.string.gps_again), fontSize = 16.sp)
                }
            }

            // 6. Photos
            StepTitle("6", stringResource(R.string.step_photos))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                f.photos.forEach { file ->
                    Box(Modifier.size(100.dp)) {
                        AsyncImage(
                            model = file,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                        )
                        Text(
                            "✕",
                            color = MandiColors.GreenLight,
                            modifier = Modifier.align(Alignment.TopEnd)
                                .clip(RoundedCornerShape(50))
                                .background(MandiColors.Brown)
                                .clickable { vm.removePhoto(file) }
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                if (f.addingPhoto) Box(Modifier.size(100.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            if (f.photos.size < FREE_PHOTOS && !f.addingPhoto) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val uri = Photos.newCameraUri(context)
                            cameraUri = uri.toString()
                            camera.launch(uri)
                        },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("📷  " + stringResource(R.string.camera)) }
                    OutlinedButton(
                        onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("🖼  " + stringResource(R.string.gallery)) }
                }
            }
            // Premium teaser (Seller Premium arrives in v1.004)
            Text(
                "⭐ " + stringResource(R.string.upload_more_photos),
                color = MandiColors.Brown,
                fontSize = 13.sp,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(MandiColors.AmberLight)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showCropDialog) {
        CropDialog(vm, lang, forSelling = true, onPick = { cat, crop ->
            if (crop != null) { f.categoryId = cat; f.cropId = crop }
        }) { showCropDialog = false }
    }
}

@Composable
private fun StepTitle(number: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
        Text(
            number,
            color = MandiColors.GreenLight,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(MandiColors.Green).padding(horizontal = 10.dp, vertical = 2.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun BigSelector(icon: String, text: String, filled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(BorderStroke(1.5.dp, if (filled) MandiColors.Green else MandiColors.Border), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(icon, fontSize = 22.sp)
        Spacer(Modifier.width(10.dp))
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Text("▾", fontSize = 20.sp, color = MandiColors.Green)
    }
}
