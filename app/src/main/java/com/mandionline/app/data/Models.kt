package com.mandionline.app.data

/** Names in several languages, e.g. {"en": "Sagar", "hi": "सागर"}. Falls back to English. */
data class LocalNames(val map: Map<String, String>) {
    fun get(lang: String): String = map[lang] ?: map["en"] ?: map.values.firstOrNull().orEmpty()
    fun all(): Collection<String> = map.values
}

data class Tehsil(val code: String, val names: LocalNames, val districtCode: String)

data class District(
    val code: String,
    val names: LocalNames,
    val stateCode: String,
    val tehsils: List<Tehsil>,
)

data class StateArea(val code: String, val names: LocalNames, val districts: List<District>)

data class CropCategory(
    val id: String,
    val names: LocalNames,
    val perishable: Boolean,
    val crops: List<Crop>,
)

data class Crop(val id: String, val names: LocalNames, val categoryId: String)

enum class QtyUnit(val key: String) {
    KG("kg"), QUINTAL("quintal"), TONNE("tonne"), CRATE("crate"), PIECE("piece");

    companion object {
        fun from(key: String): QtyUnit = entries.firstOrNull { it.key == key } ?: QUINTAL
    }
}

data class Listing(
    val id: String,
    val cropId: String,
    val variety: String,
    val quantity: Double,
    val unit: QtyUnit,
    /** Price per [unit], in rupees. */
    val price: Long,
    val negotiable: Boolean,
    val tehsilCode: String,
    val lat: Double,
    val lng: Double,
    val sellerName: String,
    val createdAtMillis: Long,
    val isSample: Boolean,
    /** Photo keys on the photo server (empty for sample listings). */
    val photos: List<String> = emptyList(),
    val sellerId: String? = null,
    /** "active", "sold" or "removed". */
    val status: String = "active",
    val expiresAtMillis: Long? = null,
)

enum class SortOrder { NEAREST, NEWEST, PRICE_LOW, PRICE_HIGH, QUANTITY }

/** A place picked by the buyer: whole district (tehsil == null) or one tehsil. */
data class PlaceSelection(val district: District, val tehsil: Tehsil?)

/** The signed-in user's own profile. */
data class Profile(val id: String, val name: String, val phone: String, val homeDistrict: String?)
