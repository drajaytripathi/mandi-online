package com.mandionline.app.data

import android.content.Context
import org.json.JSONObject

private fun Context.readAsset(name: String): String =
    assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }

private fun JSONObject.localNames(): LocalNames {
    val o = getJSONObject("names")
    return LocalNames(o.keys().asSequence().associateWith { o.getString(it) })
}

/** States, districts and tehsils bundled inside the app (no server needed). */
class LocationRepository(context: Context) {

    val states: List<StateArea>
    private val districtsByCode: Map<String, District>
    private val tehsilsByCode: Map<String, Tehsil>

    init {
        val root = JSONObject(context.readAsset("locations.json"))
        val arr = root.getJSONArray("states")
        states = (0 until arr.length()).map { i ->
            val s = arr.getJSONObject(i)
            val stateCode = s.getString("code")
            val dArr = s.getJSONArray("districts")
            val districts = (0 until dArr.length()).map { j ->
                val d = dArr.getJSONObject(j)
                val dCode = d.getString("code")
                val tArr = d.getJSONArray("tehsils")
                val tehsils = (0 until tArr.length()).map { k ->
                    val t = tArr.getJSONObject(k)
                    Tehsil(t.getString("code"), t.localNames(), dCode)
                }
                District(dCode, d.localNames(), stateCode, tehsils)
            }
            StateArea(stateCode, s.localNames(), districts)
        }
        districtsByCode = states.flatMap { it.districts }.associateBy { it.code }
        tehsilsByCode = districtsByCode.values.flatMap { it.tehsils }.associateBy { it.code }
    }

    fun district(code: String): District? = districtsByCode[code]
    fun tehsil(code: String): Tehsil? = tehsilsByCode[code]
    fun state(code: String): StateArea? = states.firstOrNull { it.code == code }

    /** Search districts and tehsils by any of their names (English or local script). */
    fun search(query: String): List<PlaceSelection> {
        val q = query.trim().lowercase()
        if (q.length < 2) return emptyList()
        fun matches(n: LocalNames) = n.all().any { it.lowercase().contains(q) }
        val districtHits = districtsByCode.values
            .filter { matches(it.names) }
            .map { PlaceSelection(it, null) }
        val tehsilHits = tehsilsByCode.values
            .filter { matches(it.names) }
            .mapNotNull { t -> districtsByCode[t.districtCode]?.let { PlaceSelection(it, t) } }
        return (districtHits + tehsilHits).take(30)
    }
}

/** Crop categories and crops bundled inside the app. */
class CropRepository(context: Context) {

    val categories: List<CropCategory>
    private val cropsById: Map<String, Crop>

    init {
        val arr = JSONObject(context.readAsset("crops.json")).getJSONArray("categories")
        categories = (0 until arr.length()).map { i ->
            val c = arr.getJSONObject(i)
            val catId = c.getString("id")
            val cArr = c.getJSONArray("crops")
            val crops = (0 until cArr.length()).map { j ->
                val cr = cArr.getJSONObject(j)
                Crop(cr.getString("id"), cr.localNames(), catId)
            }
            CropCategory(catId, c.localNames(), c.getBoolean("perishable"), crops)
        }
        cropsById = categories.flatMap { it.crops }.associateBy { it.id }
    }

    fun crop(id: String): Crop? = cropsById[id]
    fun category(id: String): CropCategory? = categories.firstOrNull { it.id == id }
}

/**
 * Source of listings. v1.000 reads bundled sample listings; v1.001 swaps in the Supabase server
 * behind this same interface, so screens do not change.
 */
interface ListingSource {
    suspend fun listingsInDistrict(district: District): List<Listing>
    suspend fun listing(id: String): Listing?
}

class SampleListingSource(context: Context, private val locations: LocationRepository) : ListingSource {

    private val all: List<Listing> by lazy {
        val now = System.currentTimeMillis()
        val day = 24L * 60 * 60 * 1000
        val arr = JSONObject(context.readAsset("sample_listings.json")).getJSONArray("listings")
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Listing(
                id = o.getString("id"),
                cropId = o.getString("crop"),
                variety = o.optString("variety"),
                quantity = o.getDouble("qty"),
                unit = QtyUnit.from(o.getString("unit")),
                price = o.getLong("price"),
                negotiable = o.getBoolean("negotiable"),
                tehsilCode = o.getString("tehsil"),
                lat = o.getDouble("lat"),
                lng = o.getDouble("lng"),
                sellerName = o.getString("seller"),
                createdAtMillis = now - o.getInt("daysAgo") * day - i * 60_000L,
                isSample = true,
            )
        }
    }

    override suspend fun listingsInDistrict(district: District): List<Listing> =
        all.filter { locations.tehsil(it.tehsilCode)?.districtCode == district.code }

    override suspend fun listing(id: String): Listing? = all.firstOrNull { it.id == id }
}
