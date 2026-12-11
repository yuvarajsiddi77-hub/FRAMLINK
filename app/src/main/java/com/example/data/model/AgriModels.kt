package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val key: String, val label: String) {
    FARMER("farmer", "Seller"),
    BUYER("buyer", "Buyer");

    companion object {
        fun fromKey(raw: String?): UserRole =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: BUYER
    }
}

enum class CropStatus(val label: String) {
    AVAILABLE("Available"),
    RESERVED("Reserved"),
    SOLD("Sold");

    companion object {
        fun fromLabel(raw: String?): CropStatus =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: AVAILABLE
    }
}

enum class EnquiryStatus(val key: String, val label: String) {
    PENDING("pending", "Pending"),
    ACCEPTED("accepted", "Accepted"),
    REJECTED("rejected", "Declined");

    companion object {
        fun fromKey(raw: String?): EnquiryStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = UserRole.FARMER.key,
    val email: String = "",
    val phone: String = "",
    val state: String = "Andhra Pradesh",
    val district: String = "",
    val town: String = "",
    val preferredLanguage: String = "en",
    val farmOrCompanyName: String = "",
    val verified: Boolean = false,
    val suspended: Boolean = false,
    val verificationRequested: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = UserRole.FARMER.key,
    val state: String = "Andhra Pradesh",
    val district: String = "",
    val town: String = "",
    val farmOrCompanyName: String = "",
    val verified: Boolean = false,
    val suspended: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CropListing(
    @DocumentId val id: String = "",
    val farmerId: String = "",
    val farmerName: String = "",
    val farmerVerified: Boolean = false,
    val cropName: String = "",
    val variety: String = "",
    val category: String = "Grains",
    val quantity: Double = 0.0,
    val quantityUnit: String = "quintals",
    val pricePerUnit: Double = 0.0,
    val priceUnit: String = "quintal",
    val qualityGrade: String = "Grade A (Premium)",
    val harvestDate: String = "",
    val availableFrom: String = "",
    val district: String = "",
    val town: String = "",
    val description: String = "",
    val transportAvailable: Boolean = false,
    val status: String = CropStatus.AVAILABLE.label,
    val visibility: String = "marketplace",
    val imageTokens: List<String> = emptyList(),
    val sampleData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BuyerRequirement(
    @DocumentId val id: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val cropName: String = "",
    val category: String = "Grains",
    val requiredQuantity: Double = 0.0,
    val quantityUnit: String = "quintals",
    val maxPricePerUnit: Double = 0.0,
    val priceUnit: String = "quintal",
    val preferredGrade: String = "Grade A (Premium)",
    val district: String = "",
    val town: String = "",
    val notes: String = "",
    val status: String = "Open",
    val visibility: String = "marketplace",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Enquiry(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val cropName: String = "",
    val farmerId: String = "",
    val farmerName: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val requestedQuantity: Double = 0.0,
    val quantityUnit: String = "quintals",
    val offeredPrice: Double = 0.0,
    val priceUnit: String = "quintal",
    val message: String = "",
    val buyerContactNote: String? = null,
    val status: String = EnquiryStatus.PENDING.key,
    val farmerContactPhone: String? = null,
    val farmerReply: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavedListing(
    @DocumentId val id: String = "",
    val userId: String = "",
    val listingId: String = "",
    val cropName: String = "",
    val district: String = "",
    val pricePerUnit: Double = 0.0,
    val priceUnit: String = "quintal",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "alert",
    val relatedId: String? = null,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ListingReport(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingCropName: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "pending",
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MarketPriceRecord(
    @DocumentId val id: String = "",
    val cropName: String = "",
    val variety: String = "",
    val state: String = "Andhra Pradesh",
    val mandi: String = "",
    val district: String = "",
    val minPricePerQuintal: Double = 0.0,
    val maxPricePerQuintal: Double = 0.0,
    val modalPricePerQuintal: Double = 0.0,
    val priceUnit: String = "quintal",
    val arrivalTonnes: Double? = null,
    val source: String = "",
    val recordedDate: String = "",
    val scope: String = "reference", // "official" or "reference"
    val sampleData: Boolean = false,
    @ServerTimestamp val fetchedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PricePredictionRecord(
    @DocumentId val id: String = "",
    val commodityName: String = "",
    val location: String = "",
    val state: String = "",
    val district: String = "",
    val targetDate: String = "",
    val predictedMinimum: Double = 0.0,
    val predictedMaximum: Double = 0.0,
    val predictedModal: Double = 0.0,
    val priceUnit: String = "quintal",
    val confidenceLevel: String = "Insufficient Data",
    val modelVersion: String = "FarmLink-EWMA-OLS-v1.0",
    val factorsSummary: String = "",
    val dataPointsUsed: Int = 0,
    val scope: String = "forecast",
    @ServerTimestamp val generatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PriceAlertRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val commodityName: String = "",
    val state: String = "",
    val district: String = "",
    val targetPrice: Double = 0.0,
    val priceUnit: String = "quintal",
    val alertCondition: String = "ABOVE_TARGET", // ABOVE_TARGET, BELOW_TARGET, PRICE_INCREASE, PRICE_DECREASE, NEW_DATA
    val notificationEnabled: Boolean = true,
    val lastNotifiedDate: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PriceSyncLog(
    @DocumentId val id: String = "",
    val sourceName: String = "",
    val syncStatus: String = "KEY_MISSING", // SUCCESS, PARTIAL, FAILED, KEY_MISSING
    val recordsRetrieved: Int = 0,
    val duplicatesSkipped: Int = 0,
    @ServerTimestamp val lastSyncTime: Timestamp? = null,
    val errorMessage: String = "",
    val scope: String = "sync_log",
)

data class SmartMatchResult(
    val listing: CropListing,
    val scorePercent: Int,
    val reasons: List<String>,
)

data class DistrictLocation(
    val name: String,
    val state: String,
    val lat: Double,
    val lon: Double,
    val mapXFraction: Float,
    val mapYFraction: Float,
)

data class CropCategoryGroup(
    val name: String,
    val products: List<String>,
    val subGroups: List<Pair<String, List<String>>> = emptyList(),
)

object AgriConstants {
    const val ADMIN_EMAIL = "yuvarajsiddi77@gmail.com"

    val COMMON_FRUITS_LIST = listOf(
        "Mango", "Banana", "Apple", "Orange", "Papaya", "Guava", "Grapes",
        "Pomegranate", "Watermelon", "Muskmelon", "Pineapple", "Sapota",
        "Jackfruit", "Custard Apple", "Sweet Lime", "Lemon", "Dragon Fruit",
        "Kiwi", "Coconut", "Avocado"
    )

    val SEASONAL_FRUITS_LIST = listOf(
        "Strawberry", "Blueberry", "Blackberry", "Raspberry", "Pear", "Peach",
        "Plum", "Cherry", "Apricot", "Dates", "Fig", "Jamun", "Amla", "Ber",
        "Litchi", "Passion Fruit", "Star Fruit", "Wood Apple", "Tamarind",
        "Indian Gooseberry", "Persimmon", "Mulberry", "Mangosteen", "Longan", "Rambutan"
    )

    val CROP_CATEGORY_CATALOG: List<CropCategoryGroup> = listOf(
        CropCategoryGroup(
            name = "Leafy Vegetables",
            products = listOf(
                "Spinach", "Amaranth", "Coriander Leaves", "Fenugreek Leaves",
                "Mint Leaves", "Curry Leaves", "Lettuce", "Gongura",
                "Drumstick Leaves", "Dill Leaves"
            )
        ),
        CropCategoryGroup(
            name = "Common Vegetables",
            products = listOf(
                "Tomato", "Potato", "Onion", "Brinjal", "Green Chilli", "Capsicum",
                "Cabbage", "Cauliflower", "Carrot", "Beetroot", "Radish", "Cucumber",
                "Bottle Gourd", "Bitter Gourd", "Ridge Gourd", "Snake Gourd", "Pumpkin",
                "Ash Gourd", "Drumstick", "Ladies Finger (Okra)", "Green Peas",
                "French Beans", "Cluster Beans", "Broad Beans", "Sweet Corn", "Broccoli",
                "Mushroom", "Turnip", "Ivy Gourd", "Chayote", "Spring Onion", "Zucchini",
                "Knol Khol", "Raw Banana", "Raw Papaya", "Tinda"
            )
        ),
        CropCategoryGroup(
            name = "Root and Tuber Vegetables",
            products = listOf(
                "Sweet Potato", "Tapioca", "Yam", "Elephant Foot Yam", "Colocasia",
                "Ginger", "Garlic", "Turmeric", "Potato", "Carrot", "Radish", "Beetroot"
            )
        ),
        CropCategoryGroup(
            name = "Common Fruits",
            products = COMMON_FRUITS_LIST + SEASONAL_FRUITS_LIST,
            subGroups = listOf(
                "Common Fruits" to COMMON_FRUITS_LIST,
                "Seasonal and Other Fruits" to SEASONAL_FRUITS_LIST
            )
        ),
        CropCategoryGroup(
            name = "Grains and Cereals",
            products = listOf(
                "Paddy", "Rice", "Wheat", "Maize", "Barley", "Jowar", "Bajra",
                "Ragi", "Foxtail Millet", "Little Millet", "Kodo Millet",
                "Barnyard Millet", "Proso Millet", "Oats"
            )
        ),
        CropCategoryGroup(
            name = "Pulses",
            products = listOf(
                "Red Gram (Toor Dal)", "Green Gram (Moong)", "Black Gram (Urad)",
                "Bengal Gram (Chana)", "Chickpeas", "Cowpea", "Horse Gram",
                "Masoor Dal", "Peas", "Field Beans"
            )
        ),
        CropCategoryGroup(
            name = "Oilseeds",
            products = listOf(
                "Groundnut", "Sunflower", "Sesame", "Mustard", "Soybean",
                "Castor", "Flaxseed", "Safflower", "Niger Seed", "Coconut"
            )
        ),
        CropCategoryGroup(
            name = "Spices",
            products = listOf(
                "Red Chilli", "Black Pepper", "Cardamom", "Cloves", "Cumin",
                "Coriander Seeds", "Turmeric", "Fenugreek Seeds", "Mustard Seeds",
                "Fennel Seeds", "Cinnamon", "Nutmeg", "Tamarind"
            )
        ),
        CropCategoryGroup(
            name = "Flowers",
            products = listOf(
                "Rose", "Jasmine", "Marigold", "Chrysanthemum", "Lotus",
                "Hibiscus", "Tuberose", "Sunflower", "Crossandra", "Kanakambara"
            )
        )
    )

    val MAIN_CROP_CATEGORY_NAMES: List<String> = CROP_CATEGORY_CATALOG.map { it.name }

    val ALL_CROP_PRODUCTS: List<String> = CROP_CATEGORY_CATALOG
        .flatMap { it.products }
        .distinct()

    fun productsForCategory(categoryName: String): List<String> {
        return CROP_CATEGORY_CATALOG.firstOrNull { it.name.equals(categoryName, ignoreCase = true) }?.products
            ?: ALL_CROP_PRODUCTS
    }

    fun groupForCategory(categoryName: String): CropCategoryGroup? {
        return CROP_CATEGORY_CATALOG.firstOrNull { it.name.equals(categoryName, ignoreCase = true) }
    }

    fun matchesCategory(itemCategory: String, selectedCategory: String, itemCropName: String = ""): Boolean {
        if (selectedCategory.equals("All", ignoreCase = true)) return true
        if (itemCategory.equals(selectedCategory, ignoreCase = true)) return true

        val legacyMatch = when (selectedCategory) {
            "Grains and Cereals" -> itemCategory.equals("Grains", ignoreCase = true)
            "Common Vegetables", "Leafy Vegetables", "Root and Tuber Vegetables" ->
                itemCategory.equals("Vegetables", ignoreCase = true)
            "Common Fruits" -> itemCategory.equals("Fruits", ignoreCase = true)
            else -> false
        }
        val groupProducts = productsForCategory(selectedCategory)
        val cropInGroup = itemCropName.isNotBlank() && groupProducts.any { prod ->
            itemCropName.contains(prod, ignoreCase = true) || prod.contains(itemCropName, ignoreCase = true)
        }
        return cropInGroup || (legacyMatch && itemCropName.isBlank()) ||
            (selectedCategory == "Grains and Cereals" && itemCategory.equals("Grains", ignoreCase = true)) ||
            (selectedCategory == "Common Fruits" && itemCategory.equals("Fruits", ignoreCase = true)) ||
            (selectedCategory == "Common Vegetables" && itemCategory.equals("Vegetables", ignoreCase = true))
    }

    val CATEGORIES = listOf("All") + MAIN_CROP_CATEGORY_NAMES

    val LISTING_CATEGORIES = MAIN_CROP_CATEGORY_NAMES

    val QUALITY_GRADES = listOf(
        "Grade A (Premium)",
        "Grade B (Standard)",
        "Organic Certified",
        "FAQ (Fair Average)"
    )

    val QUANTITY_UNITS = listOf("kg", "quintals", "tonnes")
    val PRICE_UNITS = listOf("kg", "quintal")
    val MARKET_DISPLAY_UNITS = listOf("kg", "quintal", "tonne")

    val ALERT_CONDITIONS = listOf(
        "ABOVE_TARGET" to "Price rises above target",
        "BELOW_TARGET" to "Price drops below target",
        "PRICE_INCREASE" to "Any market price increase",
        "PRICE_DECREASE" to "Any market price decrease",
        "NEW_DATA" to "New official data available"
    )

    // Multilingual search keyword aliases so voice/text search in Indian languages matches English crop names cleanly
    val CROP_SEARCH_ALIASES: Map<String, List<String>> = mapOf(
        "paddy" to listOf("వరి", "ధాన్యం", "సోనా మసూరి", "धान", "चावल", "நெல்", "அரிசி", "ಭತ್ತ", "भात", "तांदूळ"),
        "rice" to listOf("బియ్యం", "चावल", "அரிசி", "ಅಕ್ಕಿ", "അരി", "तांदूळ"),
        "wheat" to listOf("గోధుమలు", "गेहूं", "கோதுமை", "ಗೋಧಿ", "ഗോതമ്പ്", "गहू"),
        "tomato" to listOf("టమాటా", "టొమాటో", "टमाटर", "தக்காளி", "ಟೊಮೇಟೊ", "തക്കാളി", "टोमॅटो", "ટમેટા"),
        "onion" to listOf("ఉల్లి", "ఉల్లిపాయ", "प्याज", "வெங்காயம்", "ಈರುಳ್ಳಿ", "സവാള", "कांदा", "ડુંગળી"),
        "chilli" to listOf("మిర్చి", "మిరప", "మిరపకాయ", "मिर्च", "लाल मिर्च", "மிளகாய்", "ಮೆಣಸಿನಕಾಯಿ", "മുളക്", "मिरची"),
        "turmeric" to listOf("పసుపు", "हल्दी", "மஞ்சள்", "ಅರಿಶಿನ", "മഞ്ഞൾ", "हळद", "હળદર"),
        "spinach" to listOf("పాలకూర", "पालक", "பசலைக்கீரை", "ಪಾಲಕ್", "ചീര", "पालक"),
        "gongura" to listOf("గోంగూర", "अंबाडी", "పుளிச்சக்கீரை", "पुंडी पल्ले"),
        "coriander" to listOf("కొత్తిమీర", "ధనియాలు", "धनिया", "கொத்தமல்லி", "ಕೊತ್ತಂಬರಿ", "മല്ലിയില"),
        "ginger" to listOf("అల్లం", "अदरक", "இஞ்சி", "ಶುಂಠಿ", "ഇഞ്ചಿ", "आले"),
        "garlic" to listOf("వెల్లుల్లి", "लहसुन", "பூண்டு", "ಬೆಳ್ಳುಳ್ಳಿ", "വെളുത്തുള്ളಿ", "लसूण"),
        "brinjal" to listOf("వంకాయ", "बैंगन", "கத்திரிக்காய்", "ಬದನೆಕಾಯಿ", "വഴുതനങ്ങ", "वांगी"),
        "okra" to listOf("బెండకాయ", "भिंडी", "வெண்டைக்காய்", "ಬೆಂಡೆಕಾಯಿ", "വെണ്ടയ്ക്ക", "भेंडी"),
        "toor" to listOf("కంది", "కందులు", "अरहर", "तूर", "துவரம்", "ತೊಗರಿ", "तूरडाळ"),
        "black gram" to listOf("మినుము", "మినుములు", "उड़द", "उदड़", "உளுந்து", "ಉದ್ದು", "उडीद"),
        "green gram" to listOf("పెసలు", "పెసరపప్పు", "मूंग", "பாசிப்பயறு", "ಹೆಸರುಕಾಳು"),
        "bengal gram" to listOf("శనగ", "శనగలు", "चना", "கொண்டைக்கடலை", "ಕಡಲೆ", "हरभरा"),
        "mango" to listOf("మామిడి", "आम", "மாம்பழம்", "ಮಾವಿನಹಣ್ಣು", "മാങ്ങ", "आंबा", "કેરી"),
        "banana" to listOf("అరటి", "केला", "வாழைப்பழம்", "ಬಾಳೆಹಣ್ಣು", "വാഴപ്പഴം", "केळी"),
        "apple" to listOf("ఆపిల్", "सेब", "ஆப்பிள்", "ಸೇಬು"),
        "groundnut" to listOf("వేరుశెనగ", "పల్లీ", "मूंगफली", "நிலக்கடலை", "ಕಡಲೆಕಾಯಿ", "भुईमूग", "મગફળી"),
        "maize" to listOf("మొక్కజొన్న", "मक्का", "சோளம்", "ಮೆಕ್ಕೆಜೋಳ", "मका"),
        "potato" to listOf("బంగాళాదుంప", "ఆలూ", "आलू", "உருளைக்கிழங்கு", "ಆಲೂಗಡ್ಡೆ", "बटाटा"),
        "rose" to listOf("గులాబీ", "गुलाब", "ரோஜா", "ಗುಲಾಬಿ"),
        "jasmine" to listOf("మల్లె", "మల్లెపూలు", "चमेली", "మల్లి", "ಮಲ್ಲಿಗೆ"),
        "marigold" to listOf("బంతిపూలు", "गेंदा", "సామந்தி", "சாமந்தி", "ಚೆಂಡು ಹೂ")
    )

    val DISTRICTS = listOf(
        DistrictLocation("Guntur", "Andhra Pradesh", 16.3067, 80.4365, 0.56f, 0.54f),
        DistrictLocation("Krishna", "Andhra Pradesh", 16.6100, 80.7214, 0.65f, 0.50f),
        DistrictLocation("Kurnool", "Andhra Pradesh", 15.8281, 78.0373, 0.34f, 0.62f),
        DistrictLocation("Chittoor", "Andhra Pradesh", 13.2172, 79.1003, 0.44f, 0.85f),
        DistrictLocation("Prakasam", "Andhra Pradesh", 15.5057, 79.9000, 0.52f, 0.68f),
        DistrictLocation("East Godavari", "Andhra Pradesh", 17.0005, 81.8040, 0.78f, 0.43f),
        DistrictLocation("Warangal", "Telangana", 17.9689, 79.5941, 0.53f, 0.29f),
        DistrictLocation("Nizamabad", "Telangana", 18.6725, 78.0941, 0.35f, 0.20f),
        DistrictLocation("Khammam", "Telangana", 17.2473, 80.1514, 0.60f, 0.37f),
        DistrictLocation("Nalgonda", "Telangana", 17.0575, 79.2684, 0.47f, 0.40f),
        DistrictLocation("Karimnagar", "Telangana", 18.4386, 79.1288, 0.46f, 0.22f),
        DistrictLocation("Rangareddy", "Telangana", 17.3850, 78.4867, 0.38f, 0.36f)
    )

    val DISTRICT_NAMES = DISTRICTS.map { it.name }
}

object SampleMarketplaceData {
    val sampleListings = listOf(
        CropListing(
            id = "sample_spinach_guntur",
            farmerId = "sample_farmer_padma",
            farmerName = "Padma Devi",
            farmerVerified = true,
            cropName = "Spinach",
            variety = "Green Palak Fresh",
            category = "Leafy Vegetables",
            quantity = 450.0,
            quantityUnit = "kg",
            pricePerUnit = 24.0,
            priceUnit = "kg",
            qualityGrade = "Grade A (Premium)",
            harvestDate = "2026-12-10",
            availableFrom = "2026-12-11",
            district = "Guntur",
            town = "Mangalagiri",
            description = "Early morning farm-fresh spinach bundles tied cleanly without roots, ready for local mandi and retail hubs.",
            transportAvailable = true,
            status = CropStatus.AVAILABLE.label,
            visibility = "marketplace",
            imageTokens = listOf("asset:vegetables"),
            sampleData = true
        ),
        CropListing(
            id = "sample_gongura_krishna",
            farmerId = "sample_farmer_murali",
            farmerName = "Murali Krishna",
            farmerVerified = true,
            cropName = "Gongura",
            variety = "Red Stem Sorrel",
            category = "Leafy Vegetables",
            quantity = 300.0,
            quantityUnit = "kg",
            pricePerUnit = 32.0,
            priceUnit = "kg",
            qualityGrade = "Organic Certified",
            harvestDate = "2026-12-10",
            availableFrom = "2026-12-11",
            district = "Krishna",
            town = "Vuyyuru",
            description = "Naturally grown tender red-stem Gongura leaves suitable for pickle makers and city markets.",
            transportAvailable = false,
            status = CropStatus.AVAILABLE.label,
            visibility = "marketplace",
            imageTokens = listOf("asset:vegetables"),
            sampleData = true
        ),
        CropListing(
            id = "sample_paddy_guntur",
            farmerId = "sample_farmer_ramesh",
            farmerName = "Ramesh Babu Korrapati",
            farmerVerified = true,
            cropName = "Paddy",
            variety = "Sona Masoori BPT 5204",
            category = "Grains and Cereals",
            quantity = 85.0,
            quantityUnit = "quintals",
            pricePerUnit = 2480.0,
            priceUnit = "quintal",
            qualityGrade = "Grade A (Premium)",
            harvestDate = "2026-11-28",
            availableFrom = "2026-12-06",
            district = "Guntur",
            town = "Tenali",
            description = "Sun-dried clean BPT 5204 Sona Masoori paddy with 13% moisture. Direct farm loading available near Tenali canal road.",
            transportAvailable = true,
            status = CropStatus.AVAILABLE.label,
            visibility = "marketplace",
            imageTokens = listOf("asset:paddy"),
            sampleData = true
        ),
        CropListing(
            id = "sample_maize_karimnagar",
            farmerId = "sample_farmer_srinivas",
            farmerName = "Srinivas Goud",
            farmerVerified = true,
            cropName = "Maize",
            variety = "Yellow Hybrid DKC 9108",
            category = "Grains and Cereals",
            quantity = 60.0,
            quantityUnit = "quintals",
            pricePerUnit = 2190.0,
            priceUnit = "quintal",
            qualityGrade = "Grade A (Premium)",
            harvestDate = "2026-12-01",
            availableFrom = "2026-12-07",
            district = "Karimnagar",
            town = "Jammikunta",
            description = "Machine-shelled yellow feed maize, dry and ready for bulk poultry and starch mill buyers.",
            transportAvailable = true,
            status = CropStatus.AVAILABLE.label,
            visibility = "marketplace",
            imageTokens = listOf("asset:paddy"),
            sampleData = true
        ),
        CropListing(
            id = "sample_tomato_chittoor",
            farmerId = "sample_farmer_lakshmi",
            farmerName = "Lakshmi Narayana",
            farmerVerified = true,
            cropName = "Tomato",
            variety = "Madanapalle Hybrid",
            category = "Common Vegetables",
            quantity = 2400.0,
            quantityUnit = "kg",
            pricePerUnit = 26.0,
            priceUnit = "kg",
            qualityGrade = "Grade A (Premium)",
            harvestDate = "2026-12-09",
            availableFrom = "2026-12-11",
            district = "Chittoor",
            town = "Madanapalle",
            description = "Freshly picked firm red tomatoes packed in 25kg ventilated plastic crates. Suitable for wholesale city markets.",
            transportAvailable = false,
            status = CropStatus.AVAILABLE.label,
            visibility = "marketplace",
            imageTokens = listOf("asset:vegetables"),
            sampleData = true
        ),
        CropListing(
            id = "sample_onion_kurnool",
            farmerId = "sample_farmer_prakash",
            farmerName = "Prakash Reddy",
            farmerVerified = true,
            cropName = "Onion",
            variety = "Kurnool Bellary Red",
            category = "Common Vegetables",
            quantity = 55.0,
            quantityUnit = "quintals",
            pricePerUnit = 2650.0,
            priceUnit = "quintal",
            qualityGrade = "Grade A (Premium)",
            harvestDate = "2026-12-04",
            availableFrom = "2026-12-09",
            district = "Kurnool",
            town = "Adoni",
            description = "Cured medium-large red onions packed in 50kg mesh bags with good shelf life.",
            transportAvailable = true,
            status = CropStatus.AVAILABLE.label,
            visibility = "marketplace",
            imageTokens = listOf("asset:vegetables"),
            sampleData = true
        ),
        CropListing(
            id = "sample_ginger_rangareddy",
            farmerId = "sample_farmer_mahesh",
            farmerName = "Mahesh Yadav",
            farmerVerified = true,
            cropName = "Ginger",
            variety = "Maran Fresh Rhizome",
            category = "Root and Tuber Vegetables",
            quantity = 18.0,
            quantityUnit = "quintals",
            pricePerUnit = 6800.0,
            priceUnit = "quintal",
            qualityGrade = "Grade A (Premium)",
            harvestDate = "2026-12-02",
            availableFrom = "2026-12-08",
            district = "Rangareddy",
            town = "Chevella",
            description = "Washed, soil-free bold fresh ginger rhizomes packed in 40kg gunny bags.",
            transportAvailable = true,
            status = CropStatus.AVAILABLE.label,
            visibility = "marketplace",
            imageTokens = listOf("asset:turmeric"),
            sampleData = true
        ),
        CropListing(
            id = "sample_turmeric_nizamabad",
            farmerId = "sample_farmer_venkat",
            farmerName = "Venkateshwar Rao",
            farmerVerified = true,
            cropName = "Turmeric",
            variety = "Salem / Armoor Fingers",
            category = "Spices",
            quantity = 40.0,
            quantityUnit = "quintals",
            pricePerUnit = 13800.0,
            priceUnit = "quintal",
            qualityGrade = "Organic Certified",
            harvestDate = "2026-11-20",
            availableFrom = "2026-12-01",
            district = "Nizamabad",
            town = "Armoor",
            description = "Boiled, polished golden turmeric fingers grown with natural farm manure. Lab moisture tested and stored in dry jute bags.",
            transportAvailable = true,
            status = CropStatus.AVAILABLE.label,
            visibility = "marketplace",
            imageTokens = listOf("asset:turmeric"),
            sampleData = true
        ),
        CropListing(
            id = "sample_chilli_guntur",
            farmerId = "sample_farmer_ramesh",
            farmerName = "Ramesh Babu Korrapati",
            farmerVerified = true,
            cropName = "Red Chilli",
            variety = "S17 Teja Stemless",
            category = "Spices",
            quantity = 30.0,
            quantityUnit = "quintals",
            pricePerUnit = 17900.0,
            priceUnit = "quintal",
            qualityGrade = "Grade A (Premium)",
            harvestDate = "2026-11-25",
            availableFrom = "2026-12-05",
            district = "Guntur",
            town = "Sattenapalli",
            description = "Deep crimson high-pungency Teja dry chilli stored cleanly in cold storage. Export-grade color value.",
            transportAvailable = false,
            status = CropStatus.AVAILABLE.label,
            visibility = "marketplace",
            imageTokens = listOf("asset:turmeric"),
            sampleData = true
        ),
        CropListing(
            id = "sample_toordal_prakasam",
            farmerId = "sample_farmer_anitha",
            farmerName = "Anitha Kumari",
            farmerVerified = true,
            cropName = "Red Gram (Toor Dal)",
            variety = "LRG 52 Bold",
            category = "Pulses",
            quantity = 35.0,
            quantityUnit = "quintals",
            pricePerUnit = 9450.0,
            priceUnit = "quintal",
            qualityGrade = "Grade A (Premium)",
            harvestDate = "2026-11-30",
            availableFrom = "2026-12-07",
            district = "Prakasam",
            town = "Ongole",
            description = "Well-cleaned bold red gram pulses with zero stones and uniform grain size for dal mills.",
            transportAvailable = true,
            status = CropStatus.AVAILABLE.label,
            visibility = "marketplace",
            imageTokens = listOf("asset:paddy"),
            sampleData = true
        ),
        CropListing(
            id = "sample_urad_khammam",
            farmerId = "sample_farmer_madhav",
            farmerName = "Madhav Rao",
            farmerVerified = true,
            cropName = "Black Gram (Urad)",
            variety = "LBG 752",
            category = "Pulses",
            quantity = 28.0,
            quantityUnit = "quintals",
            pricePerUnit = 7850.0,
            priceUnit = "quintal",
            qualityGrade = "Grade A (Premium)",
            harvestDate = "2026-12-03",
            availableFrom = "2026-12-08",
            district = "Khammam",
            town = "Sathupalli",
            description = "Cleaned LBG 752 black gram suitable for wholesale dal processors.",
            transportAvailable = false,
            status = CropStatus.AVAILABLE.label,
            visibility = "marketplace",
            imageTokens = listOf("asset:paddy"),
            sampleData = true
        ),
        CropListing(
            id = "sample_banana_krishna",
            farmerId = "sample_farmer_gopal",
            farmerName = "Gopalakrishna Murthy",
            farmerVerified = true,
            cropName = "Banana",
            variety = "Grand Naine G9 Export",
            category = "Common Fruits",
            quantity = 5.0,
            quantityUnit = "tonnes",
            pricePerUnit = 19.0,
            priceUnit = "kg",
            qualityGrade = "Grade A (Premium)",
            harvestDate = "2026-12-10",
            availableFrom = "2026-12-11",
            district = "Krishna",
            town = "Vuyyuru",
            description = "Uniform green mature G9 banana bunches ready for ripening chambers and metro fruit traders.",
            transportAvailable = true,
            status = CropStatus.AVAILABLE.label,
            visibility = "marketplace",
            imageTokens = listOf("asset:vegetables"),
            sampleData = true
        ),
        CropListing(
            id = "sample_groundnut_kurnool",
            farmerId = "sample_farmer_subba",
            farmerName = "Subbaiah Chetty",
            farmerVerified = true,
            cropName = "Groundnut",
            variety = "Kadiri-6 (K6) Pods",
            category = "Oilseeds",
            quantity = 42.0,
            quantityUnit = "quintals",
            pricePerUnit = 6420.0,
            priceUnit = "quintal",
            qualityGrade = "Grade A (Premium)",
            harvestDate = "2026-11-29",
            availableFrom = "2026-12-06",
            district = "Kurnool",
            town = "Nandyal",
            description = "High oil-content K6 groundnut pods dried thoroughly to 8% moisture.",
            transportAvailable = true,
            status = CropStatus.AVAILABLE.label,
            visibility = "marketplace",
            imageTokens = listOf("asset:turmeric"),
            sampleData = true
        ),
        CropListing(
            id = "sample_jasmine_chittoor",
            farmerId = "sample_farmer_kavitha",
            farmerName = "Kavitha Devi",
            farmerVerified = true,
            cropName = "Jasmine",
            variety = "Gundumalli Fresh Buds",
            category = "Flowers",
            quantity = 180.0,
            quantityUnit = "kg",
            pricePerUnit = 420.0,
            priceUnit = "kg",
            qualityGrade = "Grade A (Premium)",
            harvestDate = "2026-12-11",
            availableFrom = "2026-12-11",
            district = "Chittoor",
            town = "Palamaner",
            description = "Morning-picked fragrant jasmine buds packed in ventilated bamboo baskets for temple & city floral markets.",
            transportAvailable = true,
            status = CropStatus.AVAILABLE.label,
            visibility = "marketplace",
            imageTokens = listOf("asset:vegetables"),
            sampleData = true
        )
    )

    val sampleBuyerRequirements = listOf(
        BuyerRequirement(
            id = "sample_req_paddy",
            buyerId = "sample_buyer_annapurna",
            buyerName = "Annapurna Rice Mills",
            cropName = "Sona Masoori Paddy",
            category = "Grains",
            requiredQuantity = 60.0,
            quantityUnit = "quintals",
            maxPricePerUnit = 2550.0,
            priceUnit = "quintal",
            preferredGrade = "Grade A (Premium)",
            district = "Guntur",
            town = "Tenali",
            notes = "Looking for dry BPT 5204 paddy batches above 40 quintals with moisture below 14%.",
            status = "Open",
            visibility = "marketplace"
        ),
        BuyerRequirement(
            id = "sample_req_turmeric",
            buyerId = "sample_buyer_deccan",
            buyerName = "Deccan Spice Exports",
            cropName = "Turmeric Fingers",
            category = "Spices",
            requiredQuantity = 25.0,
            quantityUnit = "quintals",
            maxPricePerUnit = 14200.0,
            priceUnit = "quintal",
            preferredGrade = "Organic Certified",
            district = "Nizamabad",
            town = "Armoor",
            notes = "Prefer single-polish Salem or Armoor turmeric with curcumin certificate.",
            status = "Open",
            visibility = "marketplace"
        ),
        BuyerRequirement(
            id = "sample_req_tomato",
            buyerId = "sample_buyer_freshmart",
            buyerName = "Metro Fresh Procurement",
            cropName = "Tomato",
            category = "Vegetables",
            requiredQuantity = 1500.0,
            quantityUnit = "kg",
            maxPricePerUnit = 30.0,
            priceUnit = "kg",
            preferredGrade = "Grade A (Premium)",
            district = "Chittoor",
            town = "Madanapalle",
            notes = "Daily crate pickup required for Bengaluru and Tirupati retail hubs.",
            status = "Open",
            visibility = "marketplace"
        )
    )

    // Clearly labeled sample reference records (never presented as live government telemetry)
    val referenceMarketPrices = listOf(
        MarketPriceRecord(
            id = "mp_paddy_guntur",
            cropName = "Sona Masoori Paddy",
            variety = "BPT 5204",
            state = "Andhra Pradesh",
            mandi = "Tenali Agricultural Market Yard",
            district = "Guntur",
            minPricePerQuintal = 2280.0,
            maxPricePerQuintal = 2590.0,
            modalPricePerQuintal = 2440.0,
            priceUnit = "quintal",
            arrivalTonnes = 310.0,
            source = "Sample Reference (Agmarknet-style Benchmark)",
            recordedDate = "2026-12-10",
            scope = "reference",
            sampleData = true
        ),
        MarketPriceRecord(
            id = "mp_chilli_guntur",
            cropName = "Red Chilli",
            variety = "Teja S17",
            state = "Andhra Pradesh",
            mandi = "Guntur Mirchi Yard",
            district = "Guntur",
            minPricePerQuintal = 15500.0,
            maxPricePerQuintal = 18800.0,
            modalPricePerQuintal = 17400.0,
            priceUnit = "quintal",
            arrivalTonnes = 145.0,
            source = "Sample Reference (Agmarknet-style Benchmark)",
            recordedDate = "2026-12-10",
            scope = "reference",
            sampleData = true
        ),
        MarketPriceRecord(
            id = "mp_turmeric_nizamabad",
            cropName = "Turmeric Fingers",
            variety = "Salem / Armoor",
            state = "Telangana",
            mandi = "Nizamabad Regulated Market",
            district = "Nizamabad",
            minPricePerQuintal = 12400.0,
            maxPricePerQuintal = 14500.0,
            modalPricePerQuintal = 13600.0,
            priceUnit = "quintal",
            arrivalTonnes = 92.0,
            source = "Sample Reference (Agmarknet-style Benchmark)",
            recordedDate = "2026-12-09",
            scope = "reference",
            sampleData = true
        ),
        MarketPriceRecord(
            id = "mp_cotton_warangal",
            cropName = "Cotton",
            variety = "Long Staple FAQ",
            state = "Telangana",
            mandi = "Enumamula Market Yard",
            district = "Warangal",
            minPricePerQuintal = 6900.0,
            maxPricePerQuintal = 7580.0,
            modalPricePerQuintal = 7250.0,
            priceUnit = "quintal",
            arrivalTonnes = 260.0,
            source = "Sample Reference (Agmarknet-style Benchmark)",
            recordedDate = "2026-12-10",
            scope = "reference",
            sampleData = true
        ),
        MarketPriceRecord(
            id = "mp_tomato_madanapalle",
            cropName = "Tomato",
            variety = "Desi / Hybrid",
            state = "Andhra Pradesh",
            mandi = "Madanapalle Tomato Mandi",
            district = "Chittoor",
            minPricePerQuintal = 1900.0,
            maxPricePerQuintal = 2800.0,
            modalPricePerQuintal = 2400.0,
            priceUnit = "quintal",
            arrivalTonnes = 180.0,
            source = "Sample Reference (Agmarknet-style Benchmark)",
            recordedDate = "2026-12-10",
            scope = "reference",
            sampleData = true
        ),
        MarketPriceRecord(
            id = "mp_blackgram_khammam",
            cropName = "Black Gram (Urad)",
            variety = "LBG 752",
            state = "Telangana",
            mandi = "Khammam AMC Yard",
            district = "Khammam",
            minPricePerQuintal = 7400.0,
            maxPricePerQuintal = 8200.0,
            modalPricePerQuintal = 7850.0,
            priceUnit = "quintal",
            arrivalTonnes = 58.0,
            source = "Sample Reference (Agmarknet-style Benchmark)",
            recordedDate = "2026-12-08",
            scope = "reference",
            sampleData = true
        )
    )
}
