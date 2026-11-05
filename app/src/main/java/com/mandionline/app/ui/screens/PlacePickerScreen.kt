package com.mandionline.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mandionline.app.R
import com.mandionline.app.data.PlaceSelection
import com.mandionline.app.ui.AppViewModel
import com.mandionline.app.ui.theme.MandiColors

/** Pick a district or tehsil: type its name (any language) or browse state → district. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlacePickerScreen(vm: AppViewModel, forSelling: Boolean = false) {
    val lang = vm.currentLanguage()
    var query by remember { mutableStateOf("") }
    var openState by remember { mutableStateOf<String?>((if (forSelling) vm.sell.district else vm.district)?.stateCode) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (forSelling) R.string.where_is_crop else R.string.choose_district)) },
                navigationIcon = { TextButton(onClick = { vm.back() }) { Text("←", fontSize = 22.sp) } },
            )
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.search_place_hint)) },
                leadingIcon = { Text("🔍") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            if (query.trim().length >= 2) {
                val hits = remember(query) { vm.locations.search(query) }
                LazyColumn {
                    if (hits.isEmpty()) item {
                        Text(stringResource(R.string.no_place_found), color = MandiColors.Gray, modifier = Modifier.padding(16.dp))
                    }
                    items(hits, key = { it.district.code + "/" + (it.tehsil?.code ?: "") }) { hit ->
                        PlaceRow(vm, hit, lang)
                    }
                }
            } else {
                Text(
                    stringResource(R.string.browse_by_state),
                    color = MandiColors.Gray,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                LazyColumn {
                    vm.locations.states.forEach { st ->
                        item(key = "s" + st.code) {
                            Row(
                                Modifier.fillMaxWidth()
                                    .clickable { openState = if (openState == st.code) null else st.code }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(st.names.get(lang), fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                Text(if (openState == st.code) "▴" else "▾", color = MandiColors.Green)
                            }
                            HorizontalDivider(color = MandiColors.Border, thickness = 0.5.dp)
                        }
                        if (openState == st.code) {
                            items(st.districts, key = { "d" + it.code }) { d ->
                                Text(
                                    d.names.get(lang),
                                    fontSize = 16.sp,
                                    modifier = Modifier.fillMaxWidth()
                                        .clickable { vm.pickPlace(PlaceSelection(d, null)) }
                                        .padding(start = 36.dp, top = 14.dp, bottom = 14.dp, end = 16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceRow(vm: AppViewModel, sel: PlaceSelection, lang: String) {
    val stateName = vm.locations.state(sel.district.stateCode)?.names?.get(lang).orEmpty()
    Column(
        Modifier.fillMaxWidth().clickable { vm.pickPlace(sel) }.padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        if (sel.tehsil == null) {
            Text(stringResource(R.string.district_label, sel.district.names.get(lang)), fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Text(stateName, color = MandiColors.Gray, fontSize = 13.sp)
        } else {
            Text(sel.tehsil.names.get(lang), fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Text(stringResource(R.string.tehsil_of, sel.district.names.get(lang)) + " · " + stateName, color = MandiColors.Gray, fontSize = 13.sp)
        }
    }
    HorizontalDivider(color = MandiColors.Border, thickness = 0.5.dp)
}
