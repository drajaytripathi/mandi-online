package com.mandionline.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mandionline.app.R
import com.mandionline.app.data.QtyUnit
import com.mandionline.app.ui.AppViewModel
import com.mandionline.app.ui.ListingRow
import com.mandionline.app.ui.theme.MandiColors
import com.mandionline.app.util.Geo
import java.text.NumberFormat
import java.util.Locale

fun categoryEmoji(categoryId: String?): String = when (categoryId) {
    "grains" -> "🌾"
    "pulses" -> "🌰"
    "oilseeds" -> "🌻"
    "vegetables" -> "🥕"
    "fruits" -> "🍎"
    "spices" -> "🌶️"
    "fibre" -> "🧵"
    "cash" -> "🎋"
    "dryfruits" -> "🥜"
    "fodder" -> "🌿"
    "flowers" -> "🌸"
    else -> "📦"
}

/** Indian digit grouping: 2,650 · 22,000 · 1,00,000 */
fun rupees(amount: Long): String =
    "₹" + NumberFormat.getNumberInstance(Locale("en", "IN")).format(amount)

fun quantityText(q: Double): String =
    if (q % 1.0 == 0.0) q.toLong().toString() else String.format(Locale.US, "%.1f", q)

@Composable
fun unitLabel(unit: QtyUnit): String = stringResource(
    when (unit) {
        QtyUnit.KG -> R.string.unit_kg
        QtyUnit.QUINTAL -> R.string.unit_quintal
        QtyUnit.TONNE -> R.string.unit_tonne
        QtyUnit.CRATE -> R.string.unit_crate
        QtyUnit.PIECE -> R.string.unit_piece
    }
)

@Composable
fun postedText(createdAtMillis: Long): String {
    val days = ((System.currentTimeMillis() - createdAtMillis) / (24L * 60 * 60 * 1000)).toInt()
    return if (days <= 0) stringResource(R.string.today)
    else pluralStringResource(R.plurals.days_ago, days, days)
}

/** One line of the "price board" (style C). */
@Composable
fun PriceBoardRow(vm: AppViewModel, row: ListingRow, lang: String, onClick: () -> Unit) {
    val l = row.listing
    val crop = vm.crops.crop(l.cropId)
    val place = vm.locations.tehsil(l.tehsilCode)?.names?.get(lang).orEmpty()
    val sampleLabel = stringResource(R.string.sample_tag)
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        HorizontalDivider(color = MandiColors.Border, thickness = 0.5.dp)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(categoryEmoji(crop?.categoryId), fontSize = 24.sp)
            Column(Modifier.weight(1f)) {
                val title = listOfNotNull(
                    crop?.names?.get(lang),
                    l.variety.takeIf { it.isNotBlank() },
                ).joinToString(" · ") + " · " + quantityText(l.quantity) + " " + unitLabel(l.unit)
                Text(title, fontWeight = FontWeight.Medium, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sub = buildList {
                    if (l.isSample) add(sampleLabel)
                    add(place)
                    row.distanceKm?.let { add(stringResource(R.string.km, Geo.formatKm(it))) }
                    add(postedText(l.createdAtMillis))
                }.joinToString(" · ")
                Text(sub, color = MandiColors.Gray, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(rupees(l.price), color = MandiColors.GreenDark, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(stringResource(R.string.per_unit, unitLabel(l.unit)), color = MandiColors.Gray, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

/** "Could not load listings" with a Retry button. */
@Composable
fun LoadFailed(vm: AppViewModel) {
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Text(stringResource(R.string.err_load), color = MandiColors.Coral)
        androidx.compose.material3.OutlinedButton(onClick = { vm.reloadDistrict() }) {
            Text(stringResource(R.string.retry))
        }
    }
}
