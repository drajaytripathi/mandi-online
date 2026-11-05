package com.mandionline.app.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mandionline.app.R
import com.mandionline.app.data.Backend
import com.mandionline.app.data.CropRepository
import com.mandionline.app.data.District
import com.mandionline.app.data.FREE_PHOTOS
import com.mandionline.app.data.Listing
import com.mandionline.app.data.LocationRepository
import com.mandionline.app.data.NewListingDto
import com.mandionline.app.data.PlaceSelection
import com.mandionline.app.data.Prefs
import com.mandionline.app.data.Profile
import com.mandionline.app.data.QtyUnit
import com.mandionline.app.data.SampleListingSource
import com.mandionline.app.data.SortOrder
import com.mandionline.app.util.Geo
import com.mandionline.app.util.GoogleLogin
import com.mandionline.app.util.LatLng
import com.mandionline.app.util.Photos
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/** Where to go after sign-in (and profile) is complete. */
enum class AfterLogin { SELL, ACCOUNT }

sealed interface Screen {
    data class Language(val fromSettings: Boolean) : Screen
    data object Consent : Screen
    data object Home : Screen
    data class PlacePicker(val forSelling: Boolean = false) : Screen
    data object Results : Screen
    data class Detail(val listingId: String, val returnTo: Screen = Results) : Screen
    data class SignIn(val next: AfterLogin) : Screen
    data class ProfileEdit(val next: AfterLogin) : Screen
    data object Sell : Screen
    data object MyAccount : Screen
}

/** One row on screen: a listing plus its distance from the buyer's phone (if known). */
data class ListingRow(val listing: Listing, val distanceKm: Double?)

/** Everything typed into the "Sell your crop" form; kept while the seller visits the place picker. */
class SellForm {
    var categoryId by mutableStateOf<String?>(null)
    var cropId by mutableStateOf<String?>(null)
    var variety by mutableStateOf("")
    var quantity by mutableStateOf("")
    var unit by mutableStateOf(QtyUnit.QUINTAL)
    var price by mutableStateOf("")
    var negotiable by mutableStateOf(true)
    var district by mutableStateOf<District?>(null)
    var tehsilCode by mutableStateOf<String?>(null)
    var fix by mutableStateOf<Geo.Fix?>(null)
    var findingGps by mutableStateOf(false)
    val photos = mutableStateListOf<File>()
    var addingPhoto by mutableStateOf(false)
    var posting by mutableStateOf(false)
    @StringRes var error by mutableStateOf<Int?>(null)

    fun reset() {
        categoryId = null; cropId = null; variety = ""; quantity = ""; unit = QtyUnit.QUINTAL
        price = ""; negotiable = true; tehsilCode = null; fix = null; photos.clear(); error = null
    }
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    val prefs = Prefs(app)
    val locations = LocationRepository(app)
    val crops = CropRepository(app)
    private val samples = SampleListingSource(app, locations)

    var screen by mutableStateOf<Screen>(
        when {
            !prefs.languageChosen -> Screen.Language(fromSettings = false)
            !prefs.consentAccepted -> Screen.Consent
            else -> Screen.Home
        }
    )
        private set

    // ---- Buyer side ----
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
    var loading by mutableStateOf(false)
        private set
    var loadFailed by mutableStateOf(false)
        private set

    // ---- Account and seller side ----
    var userId by mutableStateOf<String?>(null)
        private set
    var profile by mutableStateOf<Profile?>(null)
        private set
    var myListings by mutableStateOf<List<Listing>>(emptyList())
        private set
    var busy by mutableStateOf(false)
        private set
    val sell = SellForm()

    /** One-time message shown as a snackbar, then cleared by the screen. */
    @StringRes var message by mutableStateOf<Int?>(null)

    /** Category tapped before a district was chosen; open results after picking a place. */
    private var openResultsAfterPick = false

    init {
        district?.let { loadDistrict(it) }
        refreshLocation()
        if (Backend.configured) viewModelScope.launch {
            userId = runCatching { Backend.awaitSession() }.getOrNull()
            if (userId != null) profile = runCatching { Backend.myProfile() }.getOrNull()
        }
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

    fun openPlacePicker(forSelling: Boolean = false) { screen = Screen.PlacePicker(forSelling) }

    fun openResults(category: String? = categoryId, crop: String? = null) {
        categoryId = category
        cropId = crop
        if (district == null) {
            openResultsAfterPick = true
            screen = Screen.PlacePicker()
        } else {
            screen = Screen.Results
        }
    }

    fun openDetail(id: String, returnTo: Screen = Screen.Results) { screen = Screen.Detail(id, returnTo) }

    /** Returns false when the app should close (back pressed on home or first screens). */
    fun back(): Boolean {
        screen = when (val s = screen) {
            is Screen.Detail -> s.returnTo
            Screen.Results -> Screen.Home
            is Screen.PlacePicker ->
                if (s.forSelling) Screen.Sell else { openResultsAfterPick = false; Screen.Home }
            is Screen.Language -> if (s.fromSettings) Screen.Home else return false
            is Screen.SignIn -> Screen.Home
            is Screen.ProfileEdit ->
                if (s.next == AfterLogin.ACCOUNT && profile != null) Screen.MyAccount else Screen.Home
            Screen.Sell, Screen.MyAccount -> Screen.Home
            else -> return false
        }
        return true
    }

    // ---- Place, crop, sort ----------------------------------------------------------------

    fun pickPlace(sel: PlaceSelection) {
        if ((screen as? Screen.PlacePicker)?.forSelling == true) {
            sell.district = sel.district
            sell.tehsilCode = sel.tehsil?.code
            screen = Screen.Sell
            return
        }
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

    fun reloadDistrict() { district?.let { loadDistrict(it) } }

    /**
     * Real listings from the server. Sample listings are shown only when the server is not set up
     * yet or a district has no real listings.
     */
    private fun loadDistrict(d: District) {
        viewModelScope.launch {
            loading = true
            loadFailed = false
            districtListings = if (!Backend.configured) {
                samples.listingsInDistrict(d)
            } else {
                val remote = runCatching { Backend.listingsInDistrict(d.code) }
                when {
                    remote.isFailure -> { loadFailed = true; emptyList() }
                    remote.getOrThrow().isEmpty() -> samples.listingsInDistrict(d)
                    else -> remote.getOrThrow()
                }
            }
            loading = false
        }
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
        val l = districtListings.firstOrNull { it.id == id }
            ?: myListings.firstOrNull { it.id == id }
            ?: return null
        return ListingRow(l, userLocation?.let { Geo.distanceKm(it, LatLng(l.lat, l.lng)) })
    }

    // ---- Sign-in and profile --------------------------------------------------------------

    /** Sell button and My account: ask for sign-in / profile first when needed. */
    fun requireLogin(next: AfterLogin) {
        when {
            !Backend.googleConfigured -> message = R.string.server_not_ready
            userId == null -> screen = Screen.SignIn(next)
            profile == null -> screen = Screen.ProfileEdit(next)
            else -> goNext(next)
        }
    }

    /** [activityContext] must be the Activity: Google's account sheet opens over it. */
    fun signIn(activityContext: Context, next: AfterLogin) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            when (val r = GoogleLogin.signIn(activityContext)) {
                GoogleLogin.Result.Success -> {
                    userId = Backend.currentUserId()
                    profile = runCatching { Backend.myProfile() }.getOrNull()
                    if (profile == null) screen = Screen.ProfileEdit(next) else goNext(next)
                }
                GoogleLogin.Result.Cancelled -> Unit
                is GoogleLogin.Result.Failed -> message = R.string.err_login
            }
            busy = false
        }
    }

    fun openProfileEdit() { screen = Screen.ProfileEdit(AfterLogin.ACCOUNT) }

    fun googleName(): String = Backend.currentGoogleName().orEmpty()

    fun saveProfile(name: String, phoneInput: String, next: AfterLogin) {
        val phone = cleanPhone(phoneInput)
        when {
            name.trim().length < 2 -> { message = R.string.err_name; return }
            phone == null -> { message = R.string.err_phone; return }
        }
        viewModelScope.launch {
            busy = true
            runCatching { Backend.saveProfile(name, phone!!, district?.code ?: profile?.homeDistrict) }
                .onSuccess { profile = it; goNext(next) }
                .onFailure { message = R.string.err_network }
            busy = false
        }
    }

    private fun goNext(next: AfterLogin) {
        when (next) {
            AfterLogin.SELL -> {
                if (sell.district == null) {
                    sell.district = district ?: profile?.homeDistrict?.let { locations.district(it) }
                }
                screen = Screen.Sell
            }
            AfterLogin.ACCOUNT -> {
                loadMyListings()
                screen = Screen.MyAccount
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            GoogleLogin.signOut(getApplication())
            userId = null
            profile = null
            myListings = emptyList()
            sell.reset()
            screen = Screen.Home
        }
    }

    fun deleteAccount() {
        viewModelScope.launch {
            busy = true
            runCatching { Backend.deleteAccount() }
                .onSuccess {
                    GoogleLogin.signOut(getApplication())
                    userId = null; profile = null; myListings = emptyList(); sell.reset()
                    message = R.string.account_deleted
                    screen = Screen.Home
                    reloadDistrict()
                }
                .onFailure { message = R.string.err_network }
            busy = false
        }
    }

    // ---- My listings ----------------------------------------------------------------------

    fun loadMyListings() {
        viewModelScope.launch {
            runCatching { Backend.myListings() }
                .onSuccess { myListings = it }
                .onFailure { message = R.string.err_network }
        }
    }

    private fun myListingAction(action: suspend () -> Unit, @StringRes done: Int) {
        viewModelScope.launch {
            busy = true
            runCatching { action() }
                .onSuccess { message = done; loadMyListings(); reloadDistrict() }
                .onFailure { message = R.string.err_network }
            busy = false
        }
    }

    fun markSold(l: Listing) = myListingAction({ Backend.markSold(l.id) }, R.string.marked_sold)
    fun renew(l: Listing) = myListingAction({ Backend.renew(l.id) }, R.string.renewed)
    fun deleteListing(l: Listing) = myListingAction({ Backend.deleteListing(l) }, R.string.deleted)

    // ---- Sell form ------------------------------------------------------------------------

    fun captureGps() {
        if (sell.findingGps) return
        viewModelScope.launch {
            sell.findingGps = true
            val fix = Geo.preciseFix(getApplication())
            if (fix == null) message = R.string.err_gps_failed else sell.fix = fix
            sell.findingGps = false
        }
    }

    fun addPhoto(uri: Uri) {
        if (sell.photos.size >= FREE_PHOTOS) return
        viewModelScope.launch {
            sell.addingPhoto = true
            val file = Photos.compress(getApplication(), uri)
            if (file == null) message = R.string.err_photo
            else if (sell.photos.size < FREE_PHOTOS) sell.photos.add(file)
            sell.addingPhoto = false
        }
    }

    fun removePhoto(f: File) { sell.photos.remove(f); f.delete() }

    fun postListing() {
        val f = sell
        if (f.posting) return
        val crop = f.cropId?.let { crops.crop(it) }
        val qty = f.quantity.replace(',', '.').toDoubleOrNull()
        val price = f.price.filter { it.isDigit() }.toLongOrNull()
        val d = f.district
        val fix = f.fix
        f.error = when {
            crop == null -> R.string.err_pick_crop
            qty == null || qty <= 0 || qty > 1_000_000 -> R.string.err_quantity
            price == null || price <= 0 || price > 10_000_000 -> R.string.err_price
            d == null || f.tehsilCode == null -> R.string.err_pick_tehsil
            fix == null -> R.string.err_gps
            f.photos.isNotEmpty() && !Backend.photosConfigured -> R.string.err_photo_server
            else -> null
        }
        if (f.error != null) return

        viewModelScope.launch {
            f.posting = true
            val uploaded = mutableListOf<String>()
            try {
                f.photos.forEach { uploaded += Backend.uploadPhoto(it.readBytes()) }
                Backend.postListing(
                    NewListingDto(
                        categoryId = crop!!.categoryId,
                        cropId = crop.id,
                        variety = f.variety.trim().take(60),
                        quantity = qty!!,
                        unit = f.unit.key,
                        price = price!!,
                        negotiable = f.negotiable,
                        stateCode = d!!.stateCode,
                        districtCode = d.code,
                        tehsilCode = f.tehsilCode!!,
                        lat = fix!!.point.lat,
                        lng = fix.point.lng,
                        photos = uploaded,
                    )
                )
                f.photos.forEach { it.delete() }
                f.reset()
                message = R.string.posted_ok
                if (district?.code == d.code) reloadDistrict()
                loadMyListings()
                screen = Screen.MyAccount
            } catch (e: Exception) {
                uploaded.forEach { runCatching { Backend.deletePhoto(it) } }
                val text = e.message.orEmpty()
                f.error = when {
                    "LIMIT_ACTIVE" in text -> R.string.err_limit_active
                    "LIMIT_DAILY" in text -> R.string.err_limit_daily
                    else -> R.string.err_network
                }
            } finally {
                f.posting = false
            }
        }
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

        /** Indian mobile number: 10 digits starting 6–9 (a leading +91 / 0 is removed). */
        fun cleanPhone(input: String): String? {
            var digits = input.filter { it.isDigit() }
            if (digits.length == 12 && digits.startsWith("91")) digits = digits.drop(2)
            if (digits.length == 11 && digits.startsWith("0")) digits = digits.drop(1)
            return digits.takeIf { Regex("^[6-9][0-9]{9}$").matches(it) }
        }
    }
}
