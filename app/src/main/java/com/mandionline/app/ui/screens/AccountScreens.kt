package com.mandionline.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mandionline.app.R
import com.mandionline.app.data.Listing
import com.mandionline.app.ui.AfterLogin
import com.mandionline.app.ui.AppViewModel
import com.mandionline.app.ui.Screen
import com.mandionline.app.ui.theme.MandiColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleTopBar(vm: AppViewModel, title: String) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = { TextButton(onClick = { vm.back() }) { Text("←", fontSize = 22.sp) } },
    )
}

/** Explains why sign-in is needed, then opens Google's account sheet. */
@Composable
fun SignInScreen(vm: AppViewModel, next: AfterLogin, snackbar: SnackbarHostState) {
    val context = LocalContext.current
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { SimpleTopBar(vm, stringResource(R.string.sign_in)) },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("🌾", fontSize = 48.sp)
            Text(
                stringResource(if (next == AfterLogin.SELL) R.string.sign_in_why_sell else R.string.sign_in_why_account),
                fontSize = 18.sp,
                lineHeight = 26.sp,
            )
            Text(stringResource(R.string.sign_in_privacy), color = MandiColors.Gray, fontSize = 14.sp, lineHeight = 20.sp)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { vm.signIn(context, next) },
                enabled = !vm.busy,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                if (vm.busy) CircularProgressIndicator(Modifier.height(24.dp), color = MandiColors.GreenLight)
                else Text("G   " + stringResource(R.string.continue_google), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** First-time profile (or edit): name and mobile number. */
@Composable
fun ProfileScreen(vm: AppViewModel, next: AfterLogin, snackbar: SnackbarHostState) {
    val existing = vm.profile
    var name by remember { mutableStateOf(existing?.name ?: vm.googleName()) }
    var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { SimpleTopBar(vm, stringResource(R.string.your_profile)) },
        bottomBar = {
            Button(
                onClick = { vm.saveProfile(name, phone, next) },
                enabled = !vm.busy,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(16.dp).height(52.dp),
                shape = RoundedCornerShape(12.dp),
            ) { Text(stringResource(R.string.save), fontSize = 17.sp) }
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                label = { Text(stringResource(R.string.your_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(16) },
                label = { Text(stringResource(R.string.mobile_number)) },
                prefix = { Text("+91 ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(stringResource(R.string.phone_note), color = MandiColors.Gray, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

/** Profile summary, my listings with actions, sign out and delete account. */
@Composable
fun MyAccountScreen(vm: AppViewModel, snackbar: SnackbarHostState) {
    val lang = vm.currentLanguage()
    var confirmDelete by remember { mutableStateOf<Listing?>(null) }
    var confirmAccountDelete by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { SimpleTopBar(vm, stringResource(R.string.my_account)) },
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad)) {
            item {
                val p = vm.profile
                Row(
                    Modifier.fillMaxWidth().background(MandiColors.GreenLight).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(p?.name.orEmpty(), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text("+91 " + p?.phone.orEmpty(), color = MandiColors.Gray)
                    }
                    TextButton(onClick = { vm.openProfileEdit() }) { Text(stringResource(R.string.edit)) }
                }
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle(stringResource(R.string.my_listings), Modifier.weight(1f))
                    Button(onClick = { vm.requireLogin(AfterLogin.SELL) }, shape = RoundedCornerShape(10.dp)) {
                        Text("＋ " + stringResource(R.string.sell_your_crop))
                    }
                }
                if (vm.myListings.isEmpty()) {
                    Text(stringResource(R.string.no_my_listings), color = MandiColors.Gray, modifier = Modifier.padding(16.dp))
                }
            }
            items(vm.myListings, key = { it.id }) { l ->
                MyListingCard(
                    vm, l, lang,
                    onOpen = { vm.openDetail(l.id, returnTo = Screen.MyAccount) },
                    onSold = { vm.markSold(l) },
                    onRenew = { vm.renew(l) },
                    onDelete = { confirmDelete = l },
                )
            }
            item {
                Column(Modifier.padding(16.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(onClick = { vm.signOut() }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.sign_out))
                    }
                    TextButton(onClick = { confirmAccountDelete = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.delete_account), color = MandiColors.Coral)
                    }
                }
            }
        }
    }

    confirmDelete?.let { l ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text(stringResource(R.string.delete_listing_q)) },
            confirmButton = {
                TextButton(onClick = { vm.deleteListing(l); confirmDelete = null }) {
                    Text(stringResource(R.string.delete), color = MandiColors.Coral)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (confirmAccountDelete) {
        AlertDialog(
            onDismissRequest = { confirmAccountDelete = false },
            title = { Text(stringResource(R.string.delete_account_q)) },
            text = { Text(stringResource(R.string.delete_account_detail)) },
            confirmButton = {
                TextButton(onClick = { vm.deleteAccount(); confirmAccountDelete = false }) {
                    Text(stringResource(R.string.delete_account), color = MandiColors.Coral)
                }
            },
            dismissButton = { TextButton(onClick = { confirmAccountDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun MyListingCard(
    vm: AppViewModel,
    l: Listing,
    lang: String,
    onOpen: () -> Unit,
    onSold: () -> Unit,
    onRenew: () -> Unit,
    onDelete: () -> Unit,
) {
    val crop = vm.crops.crop(l.cropId)
    val now = System.currentTimeMillis()
    val expired = (l.expiresAtMillis ?: Long.MAX_VALUE) <= now
    Column(Modifier.fillMaxWidth()) {
        HorizontalDivider(color = MandiColors.Border, thickness = 0.5.dp)
        TextButton(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(categoryEmoji(crop?.categoryId), fontSize = 24.sp)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        listOfNotNull(crop?.names?.get(lang), l.variety.takeIf { it.isNotBlank() }).joinToString(" · ") +
                            " · " + quantityText(l.quantity) + " " + unitLabel(l.unit),
                        fontWeight = FontWeight.Medium,
                        color = MandiColors.GreenDark,
                    )
                    val status = when {
                        l.status == "sold" -> stringResource(R.string.status_sold)
                        expired -> stringResource(R.string.status_expired)
                        else -> {
                            val days = (((l.expiresAtMillis ?: now) - now) / (24L * 60 * 60 * 1000)).toInt()
                            if (days <= 0) stringResource(R.string.expires_today)
                            else pluralStringResource(R.plurals.days_left, days, days)
                        }
                    }
                    Text(status, color = if (l.status == "active" && !expired) MandiColors.Green else MandiColors.Gray, fontSize = 13.sp)
                }
                Text(rupees(l.price) + stringResource(R.string.per_unit, unitLabel(l.unit)), color = MandiColors.GreenDark, fontWeight = FontWeight.Bold)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (l.status == "active" && !expired) {
                OutlinedButton(onClick = onSold, enabled = !vm.busy, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.mark_sold)) }
            }
            if (l.status != "sold") {
                OutlinedButton(onClick = onRenew, enabled = !vm.busy, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.renew)) }
            }
            OutlinedButton(
                onClick = onDelete,
                enabled = !vm.busy,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MandiColors.Coral),
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.delete)) }
        }
    }
}
