package com.mandionline.app.data

import com.mandionline.app.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.OffsetDateTime

/** Free plan photo count (Seller Premium with 3 photos arrives in v1.004). */
const val FREE_PHOTOS = 2

/** Connection to the Supabase server (login + database) and the photo worker. */
object Backend {

    /** False until the server keys are added to the build (then the app shows sample data only). */
    val configured: Boolean =
        BuildConfig.SUPABASE_URL.isNotBlank() && BuildConfig.SUPABASE_ANON_KEY.isNotBlank()

    val googleConfigured: Boolean get() = configured && BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()
    val photosConfigured: Boolean get() = BuildConfig.PHOTO_WORKER_URL.isNotBlank()

    val client: SupabaseClient by lazy {
        createSupabaseClient(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY) {
            install(Auth)
            install(Postgrest)
        }
    }

    fun photoUrl(key: String): String = BuildConfig.PHOTO_WORKER_URL + "/p/" + key

    // ---- Login ----------------------------------------------------------------------------

    suspend fun awaitSession(): String? {
        if (!configured) return null
        client.auth.awaitInitialization()
        return client.auth.currentUserOrNull()?.id
    }

    fun currentUserId(): String? = if (configured) client.auth.currentUserOrNull()?.id else null

    /** Google name from the login, used to pre-fill the profile form. */
    fun currentGoogleName(): String? = if (!configured) null else
        client.auth.currentUserOrNull()?.userMetadata?.get("full_name")?.toString()?.trim('"')

    suspend fun signInWithGoogleIdToken(idToken: String, rawNonce: String) {
        client.auth.signInWith(IDToken) {
            this.idToken = idToken
            provider = Google
            nonce = rawNonce
        }
    }

    suspend fun signOut() = client.auth.signOut()

    // ---- Profile --------------------------------------------------------------------------

    suspend fun myProfile(): Profile? {
        val uid = currentUserId() ?: return null
        return client.from("profiles").select { filter { eq("id", uid) } }
            .decodeSingleOrNull<ProfileDto>()?.toProfile()
    }

    suspend fun saveProfile(name: String, phone: String, homeDistrict: String?): Profile {
        val uid = currentUserId() ?: error("not signed in")
        val dto = ProfileDto(uid, name.trim(), phone, homeDistrict)
        client.from("profiles").upsert(dto)
        return dto.toProfile()
    }

    // ---- Listings -------------------------------------------------------------------------

    /** Active, unexpired listings in a district (the server hides expired ones). */
    suspend fun listingsInDistrict(districtCode: String): List<Listing> =
        client.from("listings").select {
            filter { eq("district_code", districtCode) }
            order("created_at", Order.DESCENDING)
            limit(500)
        }.decodeList<ListingDto>().map { it.toListing() }

    suspend fun myListings(): List<Listing> {
        val uid = currentUserId() ?: return emptyList()
        return client.from("listings").select {
            filter { eq("seller_id", uid) }
            order("created_at", Order.DESCENDING)
        }.decodeList<ListingDto>().map { it.toListing() }
    }

    suspend fun postListing(l: NewListingDto): Listing =
        client.from("listings").insert(l) { select() }.decodeSingle<ListingDto>().toListing()

    suspend fun markSold(id: String) {
        client.from("listings").update({ set("status", "sold") }) { filter { eq("id", id) } }
    }

    suspend fun renew(id: String) {
        client.postgrest.rpc("renew_listing", buildJsonObject { put("p_id", id) })
    }

    suspend fun deleteListing(l: Listing) {
        l.photos.forEach { runCatching { deletePhoto(it) } }
        client.from("listings").delete { filter { eq("id", l.id) } }
    }

    suspend fun deleteAccount() {
        if (photosConfigured) runCatching { workerRequest("DELETE", "/mine", null) }
        client.postgrest.rpc("delete_my_account")
        runCatching { client.auth.signOut() }
    }

    // ---- Photos (Cloudflare Worker + R2) ---------------------------------------------------

    /** Uploads one compressed JPEG; returns its key. */
    suspend fun uploadPhoto(jpeg: ByteArray): String {
        val body = workerRequest("PUT", "/upload", jpeg)
        return JSONObject(body).getString("key")
    }

    suspend fun deletePhoto(key: String) {
        workerRequest("DELETE", "/photo?key=" + URLEncoder.encode(key, "UTF-8"), null)
    }

    private suspend fun workerRequest(method: String, path: String, body: ByteArray?): String =
        withContext(Dispatchers.IO) {
            val token = client.auth.currentAccessTokenOrNull() ?: error("not signed in")
            val conn = URL(BuildConfig.PHOTO_WORKER_URL + path).openConnection() as HttpURLConnection
            try {
                conn.requestMethod = method
                conn.connectTimeout = 15_000
                conn.readTimeout = 30_000
                conn.setRequestProperty("Authorization", "Bearer $token")
                if (body != null) {
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "image/jpeg")
                    conn.setFixedLengthStreamingMode(body.size)
                    conn.outputStream.use { it.write(body) }
                }
                val code = conn.responseCode
                val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) error("photo server $code")
                text
            } finally {
                conn.disconnect()
            }
        }
}

// ---- Data sent to / received from the server -----------------------------------------------

@Serializable
data class ProfileDto(
    val id: String,
    val name: String,
    val phone: String,
    @SerialName("home_district") val homeDistrict: String? = null,
) {
    fun toProfile() = Profile(id, name, phone, homeDistrict)
}

@Serializable
data class NewListingDto(
    @SerialName("category_id") val categoryId: String,
    @SerialName("crop_id") val cropId: String,
    val variety: String,
    val quantity: Double,
    val unit: String,
    val price: Long,
    val negotiable: Boolean,
    @SerialName("state_code") val stateCode: String,
    @SerialName("district_code") val districtCode: String,
    @SerialName("tehsil_code") val tehsilCode: String,
    val lat: Double,
    val lng: Double,
    val photos: List<String>,
)

@Serializable
data class ListingDto(
    val id: String,
    @SerialName("seller_id") val sellerId: String,
    @SerialName("seller_name") val sellerName: String = "",
    @SerialName("crop_id") val cropId: String,
    val variety: String = "",
    val quantity: Double,
    val unit: String,
    val price: Long,
    val negotiable: Boolean = true,
    @SerialName("tehsil_code") val tehsilCode: String,
    val lat: Double,
    val lng: Double,
    val photos: List<String> = emptyList(),
    val status: String = "active",
    @SerialName("created_at") val createdAt: String,
    @SerialName("expires_at") val expiresAt: String,
) {
    fun toListing() = Listing(
        id = id,
        cropId = cropId,
        variety = variety,
        quantity = quantity,
        unit = QtyUnit.from(unit),
        price = price,
        negotiable = negotiable,
        tehsilCode = tehsilCode,
        lat = lat,
        lng = lng,
        sellerName = sellerName,
        createdAtMillis = parseTime(createdAt),
        isSample = false,
        photos = photos,
        sellerId = sellerId,
        status = status,
        expiresAtMillis = parseTime(expiresAt),
    )
}

private fun parseTime(s: String): Long =
    runCatching { OffsetDateTime.parse(s).toInstant().toEpochMilli() }.getOrDefault(System.currentTimeMillis())
