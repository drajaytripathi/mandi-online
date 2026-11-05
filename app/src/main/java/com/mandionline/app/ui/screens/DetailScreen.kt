package com.mandionline.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mandionline.app.R
import com.mandionline.app.data.Backend
import com.mandionline.app.ui.AppViewModel
import com.mandionline.app.ui.theme.MandiColors
import com.mandionline.app.util.Geo
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(vm: AppViewModel, listingId: String, snackbar: SnackbarHostState) {
    val lang = vm.currentLanguage()
    val row = vm.row(listingId) ?: run {
        LaunchedEffect(listingId) { vm.back() }
        return
    }
    val l = row.listing
    val crop = vm.crops.crop(l.cropId)
    val tehsil = vm.locations.tehsil(l.tehsilCode)
    val district = tehsil?.let { vm.locations.district(it.districtCode) }
    val state = district?.let { vm.locations.state(it.stateCode) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val loginMsg = stringResource(R.string.login_coming)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(crop?.names?.get(lang).orEmpty()) },
                navigationIcon = { TextButton(onClick = { vm.back() }) { Text("←", fontSize = 22.sp) } },
            )
        },
        bottomBar = {
            Column(Modifier.navigationBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${l.lat},${l.lng}")
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("🧭  " + stringResource(R.string.navigate), fontSize = 17.sp) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { scope.launch { snackbar.showSnackbar(loginMsg) } },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("📞  " + stringResource(R.string.call), fontSize = 16.sp) }
                    OutlinedButton(
                        onClick = { scope.launch { snackbar.showSnackbar(loginMsg) } },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("💬  " + stringResource(R.string.whatsapp), fontSize = 16.sp) }
                }
            }
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState())) {
            if (l.isSample) {
                Text(
                    stringResource(R.string.sample_banner),
                    color = MandiColors.Brown,
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth().background(MandiColors.AmberLight).padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            if (l.photos.isNotEmpty() && Backend.photosConfigured) {
                val pager = rememberPagerState { l.photos.size }
                Box(Modifier.padding(16.dp).fillMaxWidth().height(260.dp).clip(RoundedCornerShape(14.dp)).background(MandiColors.GreenLight)) {
                    HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                        AsyncImage(
                            model = Backend.photoUrl(l.photos[page]),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (l.photos.size > 1) {
                        Text(
                            "${pager.currentPage + 1} / ${l.photos.size}",
                            color = MandiColors.GreenLight,
                            fontSize = 13.sp,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                                .clip(RoundedCornerShape(50)).background(MandiColors.Brown)
                                .padding(horizontal = 10.dp, vertical = 2.dp),
                        )
                    }
                }
            } else {
                Box(
                    Modifier.padding(16.dp).fillMaxWidth().height(180.dp)
                        .clip(RoundedCornerShape(14.dp)).background(MandiColors.GreenLight),
                    contentAlignment = Alignment.Center,
                ) { Text(categoryEmoji(crop?.categoryId), fontSize = 72.sp) }
            }

            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(
                    listOfNotNull(crop?.names?.get(lang), l.variety.takeIf { it.isNotBlank() }).joinToString(" · "),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(rupees(l.price), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MandiColors.GreenDark)
                    Text(" " + stringResource(R.string.per_unit, unitLabel(l.unit)), fontSize = 16.sp, color = MandiColors.Gray)
                }
                Text(
                    stringResource(if (l.negotiable) R.string.negotiable else R.string.fixed_price),
                    color = if (l.negotiable) MandiColors.Green else MandiColors.Brown,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(12.dp))
                InfoRow(stringResource(R.string.quantity), quantityText(l.quantity) + " " + unitLabel(l.unit))
                InfoRow(
                    stringResource(R.string.location),
                    listOfNotNull(tehsil?.names?.get(lang), district?.names?.get(lang), state?.names?.get(lang)).joinToString(", "),
                )
                row.distanceKm?.let { InfoRow(stringResource(R.string.distance), stringResource(R.string.km, Geo.formatKm(it))) }
                InfoRow(stringResource(R.string.posted), postedText(l.createdAtMillis))
                InfoRow(stringResource(R.string.seller), l.sellerName)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        HorizontalDivider(color = MandiColors.Border, thickness = 0.5.dp)
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            Text(label, color = MandiColors.Gray, modifier = Modifier.weight(0.4f))
            Text(value, fontWeight = FontWeight.Medium, modifier = Modifier.weight(0.6f))
        }
    }
}
