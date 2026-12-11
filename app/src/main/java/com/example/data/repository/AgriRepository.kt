package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AgriConstants
import com.example.data.model.BuyerRequirement
import com.example.data.model.CropListing
import com.example.data.model.CropStatus
import com.example.data.model.Enquiry
import com.example.data.model.EnquiryStatus
import com.example.data.model.ListingReport
import com.example.data.model.MarketPriceRecord
import com.example.data.model.NotificationItem
import com.example.data.model.PriceAlertRecord
import com.example.data.model.PricePredictionRecord
import com.example.data.model.PriceSyncLog
import com.example.data.model.PublicProfile
import com.example.data.model.SampleMarketplaceData
import com.example.data.model.SavedListing
import com.example.data.model.UserAccount
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AgriRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    private fun <T> Flow<T>.handleListenerErrors(operationType: OperationType, path: String, expectedUid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(toLog, operationType, path)
            }
            throw error
        }

    fun observeUserAccount(uid: String): Flow<UserAccount?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleListenerErrors(OperationType.GET, path, uid)
        )
    }

    fun observePublicProfiles(uid: String): Flow<List<PublicProfile>> = flow {
        val path = "public_profiles"
        emitAll(
            db.collection(path)
                .whereIn("role", listOf("farmer", "buyer"))
                .snapshots()
                .map { snap -> snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleListenerErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMarketplaceListings(uid: String): Flow<List<CropListing>> = flow {
        val path = "crop_listings"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "marketplace")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CropListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleListenerErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMyListings(uid: String): Flow<List<CropListing>> = flow {
        val path = "crop_listings"
        emitAll(
            db.collection(path)
                .whereEqualTo("farmerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CropListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleListenerErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMarketplaceRequirements(uid: String): Flow<List<BuyerRequirement>> = flow {
        val path = "buyer_requirements"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "marketplace")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BuyerRequirement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleListenerErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeBuyerEnquiries(uid: String): Flow<List<Enquiry>> = flow {
        val path = "enquiries"
        emitAll(
            db.collection(path)
                .whereEqualTo("buyerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Enquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleListenerErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeFarmerEnquiries(uid: String): Flow<List<Enquiry>> = flow {
        val path = "enquiries"
        emitAll(
            db.collection(path)
                .whereEqualTo("farmerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Enquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleListenerErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeSavedListings(uid: String): Flow<List<SavedListing>> = flow {
        val path = "users/$uid/saved_listings"
        emitAll(
            db.collection("users").document(uid).collection("saved_listings")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SavedListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleListenerErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> = flow {
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleListenerErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMarketPrices(uid: String): Flow<List<MarketPriceRecord>> = flow {
        val path = "market_prices"
        emitAll(
            db.collection(path)
                .whereIn("scope", listOf("reference", "official"))
                .snapshots()
                .map { snap ->
                    snap.toObjects(MarketPriceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleListenerErrors(OperationType.LIST, path, uid)
        )
    }

    fun observePricePredictions(uid: String): Flow<List<PricePredictionRecord>> = flow {
        val path = "price_predictions"
        emitAll(
            db.collection(path)
                .whereEqualTo("scope", "forecast")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PricePredictionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.generatedAt?.seconds ?: 0L }
                }
                .handleListenerErrors(OperationType.LIST, path, uid)
        )
    }

    fun observePriceAlerts(uid: String): Flow<List<PriceAlertRecord>> = flow {
        val path = "users/$uid/price_alerts"
        emitAll(
            db.collection("users").document(uid).collection("price_alerts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PriceAlertRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleListenerErrors(OperationType.LIST, path, uid)
        )
    }

    fun observePriceSyncLogs(uid: String): Flow<List<PriceSyncLog>> = flow {
        val path = "price_sync_logs"
        emitAll(
            db.collection(path)
                .whereEqualTo("scope", "sync_log")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PriceSyncLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastSyncTime?.seconds ?: 0L }
                }
                .handleListenerErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeAllUsersForAdmin(uid: String): Flow<List<UserAccount>> = flow {
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap -> snap.toObjects(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleListenerErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeAllReportsForAdmin(uid: String): Flow<List<ListingReport>> = flow {
        val path = "reports"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ListingReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleListenerErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeAllListingsForAdmin(uid: String): Flow<List<CropListing>> = flow {
        val path = "crop_listings"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CropListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleListenerErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun saveUserProfile(
        displayName: String,
        role: String,
        phone: String,
        state: String,
        district: String,
        town: String,
        preferredLanguage: String,
        farmOrCompanyName: String,
        requestVerification: Boolean,
        existingAccount: UserAccount?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val resolvedUid = requireUserId()
            val cleanName = displayName.trim()
            val cleanState = state.trim().ifBlank { "Andhra Pradesh" }.take(60)
            val cleanDistrict = district.trim()
            val cleanTown = town.trim()
            val cleanLang = preferredLanguage.trim().ifBlank { "en" }.take(30)
            require(cleanName.length in 2..80) { "Name must be between 2 and 80 characters." }
            require(role in listOf("farmer", "buyer")) { "Invalid role selected." }
            require(cleanDistrict.length in 2..60) { "District must be between 2 and 60 characters." }
            require(cleanTown.length in 1..60) { "Town/Village is required." }

            val userRef = db.collection("users").document(resolvedUid)
            val publicRef = db.collection("public_profiles").document(resolvedUid)
            val emailVal = (auth.currentUser?.email ?: "").take(120)
            val phoneVal = phone.trim().take(24)
            val orgVal = farmOrCompanyName.trim().take(100)

            val userSnapshot = userRef.get().await()
            if (!userSnapshot.exists()) {
                val createUserMap = mapOf(
                    "userId" to resolvedUid,
                    "displayName" to cleanName,
                    "role" to role,
                    "email" to emailVal,
                    "phone" to phoneVal,
                    "state" to cleanState,
                    "district" to cleanDistrict,
                    "town" to cleanTown,
                    "preferredLanguage" to cleanLang,
                    "farmOrCompanyName" to orgVal,
                    "verified" to false,
                    "suspended" to false,
                    "verificationRequested" to requestVerification,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(createUserMap).await()
            } else {
                userRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "role" to role,
                        "email" to emailVal,
                        "phone" to phoneVal,
                        "state" to cleanState,
                        "district" to cleanDistrict,
                        "town" to cleanTown,
                        "preferredLanguage" to cleanLang,
                        "farmOrCompanyName" to orgVal,
                        "verificationRequested" to (existingAccount?.verified == false && requestVerification),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val publicSnapshot = publicRef.get().await()
            if (!publicSnapshot.exists()) {
                publicRef.set(
                    mapOf(
                        "userId" to resolvedUid,
                        "displayName" to cleanName,
                        "role" to role,
                        "state" to cleanState,
                        "district" to cleanDistrict,
                        "town" to cleanTown,
                        "farmOrCompanyName" to orgVal,
                        "verified" to false,
                        "suspended" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                publicRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "role" to role,
                        "state" to cleanState,
                        "district" to cleanDistrict,
                        "town" to cleanTown,
                        "farmOrCompanyName" to orgVal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun publishOrUpdateCropListing(
        existingListingId: String?,
        farmerName: String,
        farmerVerified: Boolean,
        cropName: String,
        variety: String,
        category: String,
        quantity: Double,
        quantityUnit: String,
        pricePerUnit: Double,
        priceUnit: String,
        qualityGrade: String,
        harvestDate: String,
        availableFrom: String,
        district: String,
        town: String,
        description: String,
        transportAvailable: Boolean,
        status: String,
        imageTokens: List<String>,
        openRequirements: List<BuyerRequirement>
    ): Result<String> {
        var path = "crop_listings"
        return try {
            val uid = requireUserId()
            val cleanCrop = cropName.trim()
            val cleanVariety = variety.trim().ifBlank { "Standard" }
            val cleanDistrict = district.trim()
            val cleanTown = town.trim()
            val cleanDesc = description.trim()
            val cleanFarmer = farmerName.trim().ifBlank { "Seller" }
            val safeImages = imageTokens.take(4).ifEmpty { listOf("asset:${category.lowercase()}") }

            require(cleanCrop.length in 2..80) { "Crop name must be 2-80 characters." }
            require(cleanVariety.length in 1..80) { "Variety must be 1-80 characters." }
            require(quantity > 0.0 && quantity <= 1_000_000.0) { "Quantity must be greater than 0." }
            require(quantityUnit in AgriConstants.QUANTITY_UNITS) { "Invalid quantity unit." }
            require(pricePerUnit > 0.0 && pricePerUnit <= 10_000_000.0) { "Expected price must be greater than 0." }
            require(priceUnit in AgriConstants.PRICE_UNITS) { "Invalid price unit." }
            require(cleanDistrict.length in 2..60) { "District is required." }
            require(cleanTown.length in 1..60) { "Town/Village is required." }
            require(cleanDesc.length in 4..1200) { "Description must be at least 4 characters." }
            require(status in CropStatus.entries.map { it.label }) { "Invalid crop status." }

            val docRef = if (existingListingId.isNullOrBlank()) {
                db.collection("crop_listings").document()
            } else {
                db.collection("crop_listings").document(existingListingId)
            }
            path = docRef.path

            if (existingListingId.isNullOrBlank()) {
                val payload = mapOf(
                    "farmerId" to uid,
                    "farmerName" to cleanFarmer,
                    "farmerVerified" to farmerVerified,
                    "cropName" to cleanCrop,
                    "variety" to cleanVariety,
                    "category" to category,
                    "quantity" to quantity,
                    "quantityUnit" to quantityUnit,
                    "pricePerUnit" to pricePerUnit,
                    "priceUnit" to priceUnit,
                    "qualityGrade" to qualityGrade,
                    "harvestDate" to harvestDate.ifBlank { "2026-12-10" },
                    "availableFrom" to availableFrom.ifBlank { "2026-12-11" },
                    "district" to cleanDistrict,
                    "town" to cleanTown,
                    "description" to cleanDesc,
                    "transportAvailable" to transportAvailable,
                    "status" to status,
                    "visibility" to "marketplace",
                    "imageTokens" to safeImages,
                    "sampleData" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "cropName" to cleanCrop,
                        "variety" to cleanVariety,
                        "category" to category,
                        "quantity" to quantity,
                        "quantityUnit" to quantityUnit,
                        "pricePerUnit" to pricePerUnit,
                        "priceUnit" to priceUnit,
                        "qualityGrade" to qualityGrade,
                        "harvestDate" to harvestDate.ifBlank { "2026-12-10" },
                        "availableFrom" to availableFrom.ifBlank { "2026-12-11" },
                        "district" to cleanDistrict,
                        "town" to cleanTown,
                        "description" to cleanDesc,
                        "transportAvailable" to transportAvailable,
                        "status" to status,
                        "visibility" to "marketplace",
                        "imageTokens" to safeImages,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Trigger Crop Availability Alerts to matching buyers when listing is Available
            if (status == CropStatus.AVAILABLE.label) {
                val matchingBuyers = openRequirements.filter { req ->
                    req.buyerId != uid &&
                        !req.buyerId.startsWith("sample_") &&
                        req.status == "Open" &&
                        (req.cropName.contains(cleanCrop, ignoreCase = true) ||
                            cleanCrop.contains(req.cropName, ignoreCase = true) ||
                            req.category.equals(category, ignoreCase = true))
                }.distinctBy { it.buyerId }.take(5)

                for (req in matchingBuyers) {
                    runCatching {
                        val notifRef = db.collection("users").document(req.buyerId)
                            .collection("notifications").document()
                        notifRef.set(
                            mapOf(
                                "userId" to req.buyerId,
                                "senderId" to uid,
                                "title" to "Crop Available: $cleanCrop",
                                "body" to "$cleanFarmer listed $quantity $quantityUnit in $cleanTown, $cleanDistrict at Rs ${pricePerUnit.toInt()}/$priceUnit.",
                                "type" to "alert",
                                "relatedId" to docRef.id,
                                "read" to false,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateListingStatus(listingId: String, newStatus: String): Result<Unit> {
        val path = "crop_listings/$listingId"
        return try {
            requireUserId()
            require(newStatus in CropStatus.entries.map { it.label })
            db.collection("crop_listings").document(listingId)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCropListing(listingId: String): Result<Unit> {
        val path = "crop_listings/$listingId"
        return try {
            requireUserId()
            db.collection("crop_listings").document(listingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun postBuyerRequirement(
        buyerName: String,
        cropName: String,
        category: String,
        requiredQuantity: Double,
        quantityUnit: String,
        maxPricePerUnit: Double,
        priceUnit: String,
        preferredGrade: String,
        district: String,
        town: String,
        notes: String
    ): Result<String> {
        var path = "buyer_requirements"
        return try {
            val uid = requireUserId()
            val cleanCrop = cropName.trim()
            val cleanDistrict = district.trim()
            val cleanTown = town.trim().ifBlank { cleanDistrict }
            require(cleanCrop.length in 2..80) { "Crop name must be 2-80 characters." }
            require(requiredQuantity > 0.0) { "Required quantity must be positive." }
            require(maxPricePerUnit > 0.0) { "Max price must be positive." }
            require(cleanDistrict.length in 2..60) { "District is required." }

            val docRef = db.collection("buyer_requirements").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "buyerId" to uid,
                    "buyerName" to buyerName.trim().ifBlank { "Buyer" },
                    "cropName" to cleanCrop,
                    "category" to category,
                    "requiredQuantity" to requiredQuantity,
                    "quantityUnit" to quantityUnit,
                    "maxPricePerUnit" to maxPricePerUnit,
                    "priceUnit" to priceUnit,
                    "preferredGrade" to preferredGrade,
                    "district" to cleanDistrict,
                    "town" to cleanTown,
                    "notes" to notes.trim().take(600),
                    "status" to "Open",
                    "visibility" to "marketplace",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendEnquiry(
        listing: CropListing,
        buyerName: String,
        requestedQuantity: Double,
        offeredPrice: Double,
        message: String,
        buyerContactNote: String?
    ): Result<Unit> {
        var path = "enquiries"
        return try {
            val uid = requireUserId()
            require(listing.farmerId != uid) { "You cannot send an enquiry to your own listing." }
            require(requestedQuantity > 0.0) { "Requested quantity must be greater than 0." }
            require(offeredPrice > 0.0) { "Offered price must be greater than 0." }
            val cleanMessage = message.trim()
            require(cleanMessage.length in 2..800) { "Message must be 2-800 characters." }

            val listingDoc = db.collection("crop_listings").document(listing.id).get().await()
            if (!listingDoc.exists()) {
                return Result.failure(
                    IllegalStateException("This preview sample listing is not published in the cloud yet. Ask an admin to seed sample listings or enquire on a live seller listing.")
                )
            }

            val docRef = db.collection("enquiries").document()
            path = docRef.path
            val payload = mapOf(
                "listingId" to listing.id,
                "cropName" to listing.cropName,
                "farmerId" to listing.farmerId,
                "farmerName" to listing.farmerName,
                "buyerId" to uid,
                "buyerName" to buyerName.trim().ifBlank { "Buyer" },
                "requestedQuantity" to requestedQuantity,
                "quantityUnit" to listing.quantityUnit,
                "offeredPrice" to offeredPrice,
                "priceUnit" to listing.priceUnit,
                "message" to cleanMessage,
                "buyerContactNote" to buyerContactNote?.trim()?.takeIf { it.isNotBlank() },
                "status" to EnquiryStatus.PENDING.key,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()

            if (!listing.farmerId.startsWith("sample_")) {
                runCatching {
                    val notifRef = db.collection("users").document(listing.farmerId)
                        .collection("notifications").document()
                    notifRef.set(
                        mapOf(
                            "userId" to listing.farmerId,
                            "senderId" to uid,
                            "title" to "New Enquiry for ${listing.cropName}",
                            "body" to "${buyerName.ifBlank { "A buyer" }} requested $requestedQuantity ${listing.quantityUnit} at Rs ${offeredPrice.toInt()}/${listing.priceUnit}.",
                            "type" to "enquiry",
                            "relatedId" to docRef.id,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToEnquiry(
        enquiry: Enquiry,
        accept: Boolean,
        farmerPhoneToShare: String,
        replyMessage: String
    ): Result<Unit> {
        val path = "enquiries/${enquiry.id}"
        return try {
            val uid = requireUserId()
            require(enquiry.farmerId == uid) { "Only the listing seller can respond to this enquiry." }
            require(enquiry.status == EnquiryStatus.PENDING.key) { "Enquiry has already been finalized." }

            val updates = mutableMapOf<String, Any>(
                "status" to if (accept) EnquiryStatus.ACCEPTED.key else EnquiryStatus.REJECTED.key,
                "farmerReply" to replyMessage.trim().ifBlank {
                    if (accept) "Contact approved. Feel free to call to discuss transport and pickup." else "Unable to fulfill this request right now."
                },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (accept && farmerPhoneToShare.isNotBlank()) {
                updates["farmerContactPhone"] = farmerPhoneToShare.trim().take(30)
            }

            db.collection("enquiries").document(enquiry.id).update(updates).await()

            if (!enquiry.buyerId.startsWith("sample_")) {
                runCatching {
                    val notifRef = db.collection("users").document(enquiry.buyerId)
                        .collection("notifications").document()
                    notifRef.set(
                        mapOf(
                            "userId" to enquiry.buyerId,
                            "senderId" to uid,
                            "title" to if (accept) "Contact Approved: ${enquiry.cropName}" else "Enquiry Declined: ${enquiry.cropName}",
                            "body" to if (accept) "${enquiry.farmerName} approved your enquiry and shared contact details." else "${enquiry.farmerName} declined your enquiry.",
                            "type" to "enquiry",
                            "relatedId" to enquiry.id,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSaveListing(listing: CropListing, currentlySaved: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/saved_listings/${listing.id}"
        return try {
            val resolvedUid = requireUserId()
            val ref = db.collection("users").document(resolvedUid)
                .collection("saved_listings").document(listing.id)
            if (currentlySaved) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to resolvedUid,
                        "listingId" to listing.id,
                        "cropName" to listing.cropName,
                        "district" to listing.district,
                        "pricePerUnit" to listing.pricePerUnit,
                        "priceUnit" to listing.priceUnit,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/notifications/$notificationId"
        return try {
            val resolvedUid = requireUserId()
            db.collection("users").document(resolvedUid)
                .collection("notifications").document(notificationId)
                .update(
                    mapOf(
                        "read" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reportListing(
        listing: CropListing,
        reporterName: String,
        reason: String,
        details: String
    ): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val listingDoc = db.collection("crop_listings").document(listing.id).get().await()
            if (!listingDoc.exists()) {
                return Result.failure(IllegalStateException("Sample preview listings cannot be reported until seeded to Firestore."))
            }
            val docRef = db.collection("reports").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "listingId" to listing.id,
                    "listingCropName" to listing.cropName,
                    "reporterId" to uid,
                    "reporterName" to reporterName.trim().ifBlank { "User" },
                    "reason" to reason.trim().take(120),
                    "details" to details.trim().take(600),
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Actions ---

    suspend fun adminSetUserVerification(targetUserId: String, verified: Boolean): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            db.collection("users").document(targetUserId)
                .update(
                    mapOf(
                        "verified" to verified,
                        "verificationRequested" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            runCatching {
                db.collection("public_profiles").document(targetUserId)
                    .update(
                        mapOf(
                            "verified" to verified,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetUserSuspended(targetUserId: String, suspended: Boolean): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            db.collection("users").document(targetUserId)
                .update(
                    mapOf(
                        "suspended" to suspended,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            runCatching {
                db.collection("public_profiles").document(targetUserId)
                    .update(
                        mapOf(
                            "suspended" to suspended,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetListingVisibility(listingId: String, visible: Boolean): Result<Unit> {
        val path = "crop_listings/$listingId"
        return try {
            requireUserId()
            db.collection("crop_listings").document(listingId)
                .update(
                    mapOf(
                        "visibility" to if (visible) "marketplace" else "hidden",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewReport(reportId: String, newStatus: String, adminNote: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            db.collection("reports").document(reportId)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "adminNote" to adminNote.trim().take(400),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSeedSampleMarketplace(): Result<Unit> {
        return try {
            requireUserId()
            for (listing in SampleMarketplaceData.sampleListings) {
                val ref = db.collection("crop_listings").document(listing.id)
                if (!ref.get().await().exists()) {
                    ref.set(
                        mapOf(
                            "farmerId" to listing.farmerId,
                            "farmerName" to listing.farmerName,
                            "farmerVerified" to listing.farmerVerified,
                            "cropName" to listing.cropName,
                            "variety" to listing.variety,
                            "category" to listing.category,
                            "quantity" to listing.quantity,
                            "quantityUnit" to listing.quantityUnit,
                            "pricePerUnit" to listing.pricePerUnit,
                            "priceUnit" to listing.priceUnit,
                            "qualityGrade" to listing.qualityGrade,
                            "harvestDate" to listing.harvestDate,
                            "availableFrom" to listing.availableFrom,
                            "district" to listing.district,
                            "town" to listing.town,
                            "description" to listing.description,
                            "transportAvailable" to listing.transportAvailable,
                            "status" to listing.status,
                            "visibility" to "marketplace",
                            "imageTokens" to listing.imageTokens,
                            "sampleData" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            for (req in SampleMarketplaceData.sampleBuyerRequirements) {
                val ref = db.collection("buyer_requirements").document(req.id)
                if (!ref.get().await().exists()) {
                    ref.set(
                        mapOf(
                            "buyerId" to req.buyerId,
                            "buyerName" to req.buyerName,
                            "cropName" to req.cropName,
                            "category" to req.category,
                            "requiredQuantity" to req.requiredQuantity,
                            "quantityUnit" to req.quantityUnit,
                            "maxPricePerUnit" to req.maxPricePerUnit,
                            "priceUnit" to req.priceUnit,
                            "preferredGrade" to req.preferredGrade,
                            "district" to req.district,
                            "town" to req.town,
                            "notes" to req.notes,
                            "status" to req.status,
                            "visibility" to "marketplace",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            for (mp in SampleMarketplaceData.referenceMarketPrices) {
                val ref = db.collection("market_prices").document(mp.id)
                if (!ref.get().await().exists()) {
                    ref.set(
                        mapOf(
                            "cropName" to mp.cropName,
                            "variety" to mp.variety,
                            "state" to mp.state,
                            "mandi" to mp.mandi,
                            "district" to mp.district,
                            "minPricePerQuintal" to mp.minPricePerQuintal,
                            "maxPricePerQuintal" to mp.maxPricePerQuintal,
                            "modalPricePerQuintal" to mp.modalPricePerQuintal,
                            "priceUnit" to mp.priceUnit,
                            "source" to mp.source,
                            "recordedDate" to mp.recordedDate,
                            "scope" to "reference",
                            "sampleData" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed_sample_data")
            Result.failure(e)
        }
    }

    suspend fun savePricePrediction(prediction: PricePredictionRecord): Result<Unit> {
        val predId = prediction.id.ifBlank {
            val safeKey = "${prediction.commodityName}_${prediction.district}_${prediction.targetDate}"
                .lowercase().replace(Regex("[^a-z0-9]+"), "_").take(80)
            "pred_$safeKey"
        }
        val path = "price_predictions/$predId"
        return try {
            requireUserId()
            db.collection("price_predictions").document(predId).set(
                mapOf(
                    "commodityName" to prediction.commodityName.take(80),
                    "location" to prediction.location.take(120),
                    "state" to prediction.state.take(60),
                    "district" to prediction.district.take(60),
                    "targetDate" to prediction.targetDate.take(30),
                    "predictedMinimum" to prediction.predictedMinimum.coerceAtLeast(0.0),
                    "predictedMaximum" to prediction.predictedMaximum.coerceAtLeast(prediction.predictedMinimum.coerceAtLeast(0.0)),
                    "predictedModal" to prediction.predictedModal.coerceAtLeast(0.0),
                    "priceUnit" to prediction.priceUnit,
                    "confidenceLevel" to prediction.confidenceLevel,
                    "modelVersion" to prediction.modelVersion.take(60),
                    "factorsSummary" to prediction.factorsSummary.take(800),
                    "dataPointsUsed" to prediction.dataPointsUsed.coerceAtLeast(0),
                    "scope" to "forecast",
                    "generatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePriceAlert(
        commodityName: String,
        state: String,
        district: String,
        targetPrice: Double,
        priceUnit: String,
        alertCondition: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        var path = "users/${uid ?: "unauthenticated"}/price_alerts"
        return try {
            val resolvedUid = requireUserId()
            val cleanCrop = commodityName.trim().take(80)
            require(cleanCrop.length >= 2) { "Commodity name is required." }
            require(targetPrice >= 0.0) { "Target price cannot be negative." }
            val docRef = db.collection("users").document(resolvedUid).collection("price_alerts").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to resolvedUid,
                    "commodityName" to cleanCrop,
                    "state" to state.take(60),
                    "district" to district.take(60),
                    "targetPrice" to targetPrice,
                    "priceUnit" to priceUnit,
                    "alertCondition" to alertCondition,
                    "notificationEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePriceAlert(alertId: String, enabled: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/price_alerts/$alertId"
        return try {
            val resolvedUid = requireUserId()
            db.collection("users").document(resolvedUid)
                .collection("price_alerts").document(alertId)
                .update(
                    mapOf(
                        "notificationEnabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePriceAlert(alertId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/price_alerts/$alertId"
        return try {
            val resolvedUid = requireUserId()
            db.collection("users").document(resolvedUid)
                .collection("price_alerts").document(alertId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun savePriceAlertNotification(
        alertId: String,
        recordedDate: String,
        title: String,
        body: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        runCatching {
            val notifRef = db.collection("users").document(uid).collection("notifications").document()
            notifRef.set(
                mapOf(
                    "userId" to uid,
                    "senderId" to uid,
                    "title" to title.take(120),
                    "body" to body.take(500),
                    "type" to "price_alert",
                    "relatedId" to alertId,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid).collection("price_alerts").document(alertId)
                .update(
                    mapOf(
                        "lastNotifiedDate" to recordedDate.take(40),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
    }

    suspend fun adminPersistOfficialPricesAndSyncLog(
        records: List<MarketPriceRecord>,
        sourceName: String,
        syncStatus: String,
        duplicatesSkipped: Int,
        errorMessage: String,
    ): Result<Int> {
        return try {
            requireUserId()
            var persisted = 0
            for (rec in records.take(60)) {
                val ref = db.collection("market_prices").document(rec.id)
                val payload = mutableMapOf<String, Any>(
                    "cropName" to rec.cropName,
                    "variety" to rec.variety,
                    "state" to rec.state,
                    "mandi" to rec.mandi,
                    "district" to rec.district,
                    "minPricePerQuintal" to rec.minPricePerQuintal,
                    "maxPricePerQuintal" to rec.maxPricePerQuintal,
                    "modalPricePerQuintal" to rec.modalPricePerQuintal,
                    "priceUnit" to rec.priceUnit,
                    "source" to rec.source.take(140),
                    "recordedDate" to rec.recordedDate,
                    "scope" to "official",
                    "sampleData" to false,
                    "fetchedAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (rec.arrivalTonnes != null) {
                    payload["arrivalTonnes"] = rec.arrivalTonnes
                }
                ref.set(payload).await()
                persisted++
            }
            val logRef = db.collection("price_sync_logs").document("sync_${System.currentTimeMillis()}")
            logRef.set(
                mapOf(
                    "sourceName" to sourceName.take(120),
                    "syncStatus" to syncStatus,
                    "recordsRetrieved" to records.size,
                    "duplicatesSkipped" to duplicatesSkipped,
                    "lastSyncTime" to FieldValue.serverTimestamp(),
                    "errorMessage" to errorMessage.take(600),
                    "scope" to "sync_log"
                )
            ).await()
            Result.success(persisted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "market_prices")
            Result.failure(e)
        }
    }
}
