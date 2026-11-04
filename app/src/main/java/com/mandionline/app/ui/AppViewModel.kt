package com.mandionline.app.ui

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mandionline.app.data.CropRepository
import com.mandionline.app.data.District
import com.mandionline.app.data.Listing
import com.mandionline.app.data.ListingSource
import com.mandionline.app.data.LocationRepository
import com.mandionline.app.data.PlaceSelection
import com.mandionline.app.data.Prefs
import com.mandionline.app.data.SampleListingSource
import com.mandionline.app.data.SortOrder
import com.mandionline.app.util.Geo
import com.mandionline.app.util.LatLng
import kotlinx.coroutines.launch
import java.util.Locale

sealed interface Screen {
    data class Language(val fromSettings: Boolean) : Screen
    data object Consent : Screen
    data object Home : Screen
    data object PlacePicker : Screen
    data object Results : Screen
    data class Detail(val listingId: String) : Screen
}

/** One row on screen: a listing plus its distance from the buyer's phone (if known). */
data class ListingRow(val listing: Listing, val distanceKm: Double?)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    val prefs = Prefs(app)
    val locations = LocationRepository(app)
    val crops = CropRepository(app)
    private val source: ListingSource = SampleListingSource(app, locations)

    var screen by mutableStateOf<Screen>(
        when {
            !prefs.languageChosen -> Screen.Language(fromSettings = false)
            !prefs.consentAccepted -> Screen.Consent
            else -> Screen.Home
        }
    )
        private set

    var district by mutableStateOf<District?>(prefs.lastDistrictCode?.let { locations.district(it) })
        private set
    var tehsilCode by mutableStateOf<String?>(null)
        private set
    var categoryId by mutableStateOf<String?>(null)
        private set
    var cropId by mutableStateOf<String?>(null)
        private set
    var sort by mutableStateOf(SortOrder.NEAREST)
    var userLocation by mutableStateOf<LatLng?>(null)
        private set
    var districtListings by mutableStateOf<List<Listing>>(emptyList())
        private set

    /** Category tapped before a district was chosen; open results after picking a place. */
    private var openResultsAfterPick = false

    init {
        district?.let { loadDistrict(it) }
        refreshLocation()
    }

    // ---- Language -------------------------------------------------------------------------

    fun currentLanguage(): String {
        val tag = AppCompatDelegate.getApplicationLocales()[0]?.language
            ?: Locale.getDefault().language
        return if (tag in LANGUAGES.map { it.code }) tag else "en"
    }

    fun chooseLanguage(code: String, fromSettings: Boolean) {
        prefs.languageChosen = true
        screen = if (fromSettings || prefs.consentAccepted) Screen.Home else Screen.Consent
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code))
    }

    fun openLanguage() { screen = Screen.Language(fromSettings = true) }

    fun acceptConsent() {
        prefs.consentAccepted = true
        screen = Screen.Home
    }

    // ---- Navigation -----------------------------------------------------------------------

    fun openPlacePicker() { screen = Screen.PlacePicker }

    fun openResults(category: String? = categoryId, crop: String? = null) {
        categoryId = category
        cropId = crop
        if (district == null) {
            openResultsAfterPick = true
            screen = Screen.PlacePicker
        } else {
            screen = Screen.Results
        }
    }

    fun openDetail(id: String) { screen = Screen.Detail(id) }

    /** Returns false when the app should close (back pressed on home or first screens). */
    fun back(): Boolean {
        screen = when (val s = screen) {
            is Screen.Detail -> Screen.Results
            Screen.Results -> Screen.Home
            Screen.PlacePicker -> { openResultsAfterPick = false; Screen.Home }
            is Screen.Language -> if (s.fromSettings) Screen.Home else return false
            else -> return false
        }
        return true
    }

    // ---- Place, crop, sort ----------------------------------------------------------------

    fun pickPlace(sel: PlaceSelection) {
        district = sel.district
        tehsilCode = sel.tehsil?.code
        prefs.lastDistrictCode = sel.district.code
        loadDistrict(sel.district)
        screen = if (openResultsAfterPick || sel.tehsil != null) Screen.Results else Screen.Home
        openResultsAfterPick = false
    }

    fun pickTehsil(code: String?) { tehsilCode = code }

    fun pickCrop(category: String?, crop: String?) {
        categoryId = category
        cropId = crop
    }

    private fun loadDistrict(d: District) {
        viewModelScope.launch { districtListings = source.listingsInDistrict(d) }
    }

    fun refreshLocation() {
        viewModelScope.launch { Geo.currentLocation(getApplication())?.let { userLocation = it } }
    }

    // ---- What the results screen shows -----------------------------------------------------

    fun rows(limitToFilters: Boolean = true): List<ListingRow> {
        val here = userLocation
        val filtered = districtListings.filter { l ->
            !limitToFilters || (
                (tehsilCode == null || l.tehsilCode == tehsilCode) &&
                    (cropId == null || l.cropId == cropId) &&
                    (categoryId == null || crops.crop(l.cropId)?.categoryId == categoryId)
                )
        }
        val rows = filtered.map { l ->
            ListingRow(l, here?.let { Geo.distanceKm(it, LatLng(l.lat, l.lng)) })
        }
        return when (sort) {
            SortOrder.NEAREST ->
                if (here == null) rows.sortedByDescending { it.listing.createdAtMillis }
                else rows.sortedBy { it.distanceKm }
            SortOrder.NEWEST -> rows.sortedByDescending { it.listing.createdAtMillis }
            SortOrder.PRICE_LOW -> rows.sortedBy { it.listing.price }
            SortOrder.PRICE_HIGH -> rows.sortedByDescending { it.listing.price }
            SortOrder.QUANTITY -> rows.sortedByDescending { it.listing.quantity }
        }
    }

    fun row(id: String): ListingRow? {
        val l = districtListings.firstOrNull { it.id == id } ?: return null
        return ListingRow(l, userLocation?.let { Geo.distanceKm(it, LatLng(l.lat, l.lng)) })
    }

    companion object {
        data class AppLanguage(val code: String, val nativeName: String, val englishName: String)

        val LANGUAGES = listOf(
            AppLanguage("hi", "हिन्दी", "Hindi"),
            AppLanguage("en", "English", "English"),
            AppLanguage("mr", "मराठी", "Marathi"),
            AppLanguage("gu", "ગુજરાતી", "Gujarati"),
            AppLanguage("pa", "ਪੰਜਾਬੀ", "Punjabi"),
            AppLanguage("bn", "বাংলা", "Bengali"),
            AppLanguage("ta", "தமிழ்", "Tamil"),
            AppLanguage("te", "తెలుగు", "Telugu"),
            AppLanguage("kn", "ಕನ್ನಡ", "Kannada"),
            AppLanguage("ml", "മലയാളം", "Malayalam"),
        )

        /** Languages whose app text is fully translated in this version. */
        val TRANSLATED = setOf("en", "hi")
    }
}
