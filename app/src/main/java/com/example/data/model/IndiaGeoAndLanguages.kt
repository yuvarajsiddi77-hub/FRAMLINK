package com.example.data.model

data class AppLanguage(
    val code: String,
    val englishName: String,
    val nativeName: String,
    val speechLocale: String,
)

object IndiaGeoAndLanguages {
    val ALL_LANGUAGES: List<AppLanguage> = listOf(
        AppLanguage("en", "English", "English", "en-IN"),
        AppLanguage("te", "Telugu", "తెలుగు", "te-IN"),
        AppLanguage("hi", "Hindi", "हिन्दी", "hi-IN"),
        AppLanguage("ta", "Tamil", "தமிழ்", "ta-IN"),
        AppLanguage("kn", "Kannada", "ಕನ್ನಡ", "kn-IN"),
        AppLanguage("ml", "Malayalam", "മലയാളം", "ml-IN"),
        AppLanguage("mr", "Marathi", "मराठी", "mr-IN"),
        AppLanguage("gu", "Gujarati", "ગુજરાતી", "gu-IN"),
        AppLanguage("bn", "Bengali", "বাংলা", "bn-IN"),
        AppLanguage("pa", "Punjabi", "ਪੰਜਾਬੀ", "pa-IN"),
        AppLanguage("or", "Odia", "ଓଡ଼ିଆ", "or-IN"),
        AppLanguage("as", "Assamese", "অসমীয়া", "as-IN"),
        AppLanguage("ur", "Urdu", "اردو", "ur-IN"),
        AppLanguage("kok", "Konkani", "कोंकणी", "kok-IN"),
        AppLanguage("ne", "Nepali", "नेपाली", "ne-IN"),
        AppLanguage("sa", "Sanskrit", "संस्कृतम्", "sa-IN"),
        AppLanguage("mai", "Maithili", "मैथिली", "mai-IN"),
        AppLanguage("doi", "Dogri", "डोगरी", "doi-IN"),
        AppLanguage("mni", "Manipuri", "মৈতৈলোন্", "mni-IN"),
        AppLanguage("brx", "Bodo", "बड़ो", "brx-IN"),
        AppLanguage("sat", "Santali", "संताली", "sat-IN"),
        AppLanguage("ks", "Kashmiri", "کأشُر", "ks-IN")
    )

    fun findLanguage(codeOrName: String?): AppLanguage {
        if (codeOrName.isNullOrBlank()) return ALL_LANGUAGES.first()
        return ALL_LANGUAGES.firstOrNull {
            it.code.equals(codeOrName, ignoreCase = true) ||
                it.englishName.equals(codeOrName, ignoreCase = true) ||
                it.nativeName.equals(codeOrName, ignoreCase = true)
        } ?: ALL_LANGUAGES.first()
    }

    val STATES_AND_DISTRICTS: LinkedHashMap<String, List<String>> = linkedMapOf(
        "Andhra Pradesh" to listOf(
            "Guntur", "Krishna", "Kurnool", "Chittoor", "Prakasam", "East Godavari", "West Godavari",
            "Anantapur", "Visakhapatnam", "Nellore", "Kadapa", "Srikakulam", "Vizianagaram",
            "Palnadu", "NTR", "Bapatla", "Eluru", "Kakinada", "Konaseema", "Nandyal",
            "Sri Sathya Sai", "Tirupati", "Annamayya", "Anakapalli", "Parvathipuram Manyam", "Alluri Sitharama Raju"
        ),
        "Telangana" to listOf(
            "Warangal", "Nizamabad", "Khammam", "Nalgonda", "Karimnagar", "Rangareddy",
            "Adilabad", "Medak", "Mahabubnagar", "Siddipet", "Suryapet", "Sangareddy",
            "Hanamkonda", "Jagtial", "Jangaon", "Jayashankar Bhupalpally", "Kamareddy",
            "Kumuram Bheem", "Mahabubabad", "Mancherial", "Medchal-Malkajgiri", "Mulugu",
            "Nagarkurnool", "Narayanpet", "Nirmal", "Peddapalli", "Rajanna Sircilla",
            "Vikarabad", "Wanaparthy", "Yadadri Bhuvanagiri", "Bhadradri Kothagudem", "Jogulamba Gadwal"
        ),
        "Maharashtra" to listOf(
            "Nashik", "Pune", "Nagpur", "Ahmednagar", "Solapur", "Kolhapur", "Satara",
            "Sangli", "Jalgaon", "Aurangabad", "Amravati", "Latur", "Nanded", "Akola",
            "Yavatmal", "Dhule", "Buldhana", "Parbhani", "Beed", "Wardha"
        ),
        "Karnataka" to listOf(
            "Bengaluru Rural", "Mysuru", "Belagavi", "Hubballi-Dharwad", "Ballari", "Kolar",
            "Mandya", "Shivamogga", "Vijayapura", "Davangere", "Kalaburagi", "Hassan",
            "Raichur", "Tumakuru", "Chikkamagaluru", "Chitradurga", "Bagalkot", "Gadag", "Haveri", "Bidar"
        ),
        "Tamil Nadu" to listOf(
            "Coimbatore", "Madurai", "Thanjavur", "Salem", "Erode", "Tiruchirappalli",
            "Dindigul", "Vellore", "Tirunelveli", "Krishnagiri", "Theni", "Cuddalore",
            "Villupuram", "Namakkal", "Karur", "Thoothukudi", "Kanyakumari", "Virudhunagar"
        ),
        "Kerala" to listOf(
            "Idukki", "Palakkad", "Wayanad", "Ernakulam", "Thrissur", "Kottayam",
            "Kozhikode", "Alappuzha", "Kannur", "Kollam", "Malappuram", "Pathanamthitta", "Kasaragod", "Thiruvananthapuram"
        ),
        "Punjab" to listOf(
            "Ludhiana", "Amritsar", "Jalandhar", "Patiala", "Bathinda", "Moga",
            "Sangrur", "Ferozepur", "Hoshiarpur", "Gurdaspur", "Fazilka", "Mansa", "Kapurthala", "Barnala"
        ),
        "Haryana" to listOf(
            "Karnal", "Hisar", "Sirsa", "Kurukshetra", "Ambala", "Rohtak",
            "Panipat", "Sonipat", "Gurugram", "Bhiwani", "Jind", "Kaithal", "Fatehabad", "Yamunanagar"
        ),
        "Uttar Pradesh" to listOf(
            "Lucknow", "Agra", "Varanasi", "Kanpur", "Meerut", "Prayagraj", "Bareilly",
            "Aligarh", "Gorakhpur", "Jhansi", "Mathura", "Moradabad", "Saharanpur", "Muzaffarnagar",
            "Barabanki", "Ayodhya", "Sitapur", "Lakhimpur Kheri"
        ),
        "Madhya Pradesh" to listOf(
            "Indore", "Bhopal", "Ujjain", "Jabalpur", "Gwalior", "Sagar", "Dewas",
            "Sehore", "Neemuch", "Ratlam", "Mandsaur", "Hoshangabad", "Vidisha", "Chhindwara", "Rewa"
        ),
        "Gujarat" to listOf(
            "Ahmedabad", "Rajkot", "Surat", "Vadodara", "Junagadh", "Mehsana", "Anand",
            "Banaskantha", "Bhavnagar", "Kutch", "Amreli", "Sabarkantha", "Jamnagar", "Kheda", "Bharuch"
        ),
        "Rajasthan" to listOf(
            "Jaipur", "Jodhpur", "Kota", "Udaipur", "Bikaner", "Alwar", "Sikar",
            "Sri Ganganagar", "Ajmer", "Nagaur", "Hanumangarh", "Bharatpur", "Barmer", "Jhalawar"
        ),
        "West Bengal" to listOf(
            "Hooghly", "Bardhaman", "Murshidabad", "Nadia", "Midnapore", "Jalpaiguri",
            "Malda", "North 24 Parganas", "Birbhum", "Bankura", "Cooch Behar", "Siliguri"
        ),
        "Bihar" to listOf(
            "Patna", "Muzaffarpur", "Bhagalpur", "Gaya", "Purnia", "Darbhanga",
            "Begusarai", "Samastipur", "Nalanda", "Rohtas", "Vaishali", "Katihar"
        ),
        "Odisha" to listOf(
            "Cuttack", "Bhubaneswar", "Sambalpur", "Bargarh", "Ganjam", "Balasore",
            "Puri", "Koraput", "Kalahandi", "Bolangir", "Mayurbhanj", "Khordha"
        ),
        "Assam" to listOf("Kamrup", "Nagaon", "Jorhat", "Dibrugarh", "Barpeta", "Sonitpur", "Cachar", "Tinsukia"),
        "Chhattisgarh" to listOf("Raipur", "Bilaspur", "Durg", "Rajnandgaon", "Dhamtari", "Jagdalpur", "Korba", "Mahasamund"),
        "Jharkhand" to listOf("Ranchi", "Hazaribagh", "Dhanbad", "East Singhbhum", "Deoghar", "Dumka", "Giridih", "Bokaro"),
        "Himachal Pradesh" to listOf("Shimla", "Solan", "Kangra", "Mandi", "Kullu", "Sirmaur", "Una", "Hamirpur"),
        "Uttarakhand" to listOf("Dehradun", "Haridwar", "Udham Singh Nagar", "Nainital", "Almora", "Haldwani", "Tehri Garhwal"),
        "Jammu & Kashmir" to listOf("Srinagar", "Jammu", "Anantnag", "Baramulla", "Pulwama", "Kathua", "Udhampur", "Shopian"),
        "Goa" to listOf("North Goa", "South Goa"),
        "Tripura" to listOf("West Tripura", "Gomati", "Dhalai", "South Tripura"),
        "Manipur" to listOf("Imphal West", "Imphal East", "Thoubal", "Bishnupur"),
        "Meghalaya" to listOf("East Khasi Hills", "West Garo Hills", "Ri-Bhoi"),
        "Nagaland" to listOf("Kohima", "Dimapur", "Mokokchung"),
        "Arunachal Pradesh" to listOf("Papum Pare", "East Siang", "Lower Subansiri"),
        "Mizoram" to listOf("Aizawl", "Lunglei", "Champhai"),
        "Sikkim" to listOf("Gangtok", "Namchi", "Gyalshing"),
        "Delhi" to listOf("Azadpur Mandi", "Najafgarh", "Narela", "South Delhi", "Okhla"),
        "Puducherry" to listOf("Puducherry", "Karaikal", "Yanam"),
        "Chandigarh" to listOf("Chandigarh"),
        "Ladakh" to listOf("Leh", "Kargil"),
        "Andaman & Nicobar" to listOf("South Andaman", "Nicobar"),
        "Dadra & Nagar Haveli and Daman & Diu" to listOf("Silvassa", "Daman", "Diu"),
        "Lakshadweep" to listOf("Kavaratti")
    )

    val ALL_STATES: List<String> = STATES_AND_DISTRICTS.keys.toList()

    val ALL_DISTRICTS: List<String> = STATES_AND_DISTRICTS.values
        .flatten()
        .distinct()
        .sorted()

    val DISTRICT_TO_TOWNS: Map<String, List<String>> = mapOf(
        "Guntur" to listOf("Tenali", "Guntur", "Mangalagiri", "Ponnur", "Duggirala", "Tadikonda", "Prattipadu", "Pedakakani", "Chebrolu", "Kollipara", "Vemuru", "Bhattiprolu"),
        "Palnadu" to listOf("Sattenapalli", "Narasaraopet", "Piduguralla", "Chilakaluripet", "Macherla", "Vinukonda", "Gurazala", "Amaravathi", "Dachepalli"),
        "Bapatla" to listOf("Bapatla", "Repalle", "Chirala", "Addanki", "Inkollu", "Parchur", "Martur"),
        "Krishna" to listOf("Machilipatnam", "Gudivada", "Vuyyuru", "Avanigadda", "Pamarru", "Kankipadu", "Challapalli", "Kaikaluru", "Gannavaram"),
        "NTR" to listOf("Vijayawada", "Nandigama", "Jaggaiahpet", "Mylavaram", "Tiruvuru", "Ibrahimpatnam", "Kanchikacherla", "G.Konduru"),
        "Kurnool" to listOf("Kurnool", "Adoni", "Yemmiganur", "Pattikonda", "Mantralayam", "Kodumur", "Alur", "Kosigi"),
        "Nandyal" to listOf("Nandyal", "Allagadda", "Atmakur", "Nandikotkur", "Banaganapalle", "Dhone", "Koilkuntla", "Srisailam"),
        "Chittoor" to listOf("Chittoor", "Palamaner", "Kuppam", "Nagari", "Punganur", "Bangarupalyam", "Gangadhara Nellore", "V.Kota"),
        "Tirupati" to listOf("Tirupati", "Srikalahasti", "Gudur", "Sullurpeta", "Naidupeta", "Chandragiri", "Venkatagiri", "Renigunta"),
        "Annamayya" to listOf("Madanapalle", "Rayachoti", "Rajampet", "Pileru", "Kodur", "B.Kothakota", "Valmikipuram"),
        "Prakasam" to listOf("Ongole", "Markapur", "Kandukur", "Giddalur", "Podili", "Darsi", "Kanigiri", "Singarayakonda"),
        "East Godavari" to listOf("Rajahmundry", "Kovvur", "Nidadavole", "Kadiam", "Anaparthi", "Korukonda", "Gokavaram"),
        "Kakinada" to listOf("Kakinada", "Pithapuram", "Tuni", "Peddapuram", "Samalkot", "Prathipadu", "Gollaprolu"),
        "Konaseema" to listOf("Amalapuram", "Ravulapalem", "Mandapeta", "Ramachandrapuram", "Razole", "Kothapeta", "Mummidivaram"),
        "West Godavari" to listOf("Bhimavaram", "Tanuku", "Tadepalligudem", "Narasapuram", "Palakollu", "Akividu", "Attili"),
        "Eluru" to listOf("Eluru", "Jangareddygudem", "Nuzvid", "Chintalapudi", "Kaikalur", "Kamavarapukota", "Koyyalagudem"),
        "Anantapur" to listOf("Anantapur", "Guntakal", "Tadipatri", "Uravakonda", "Kalyandurg", "Rayadurg", "Gooty"),
        "Sri Sathya Sai" to listOf("Hindupur", "Dharmavaram", "Kadiri", "Penukonda", "Puttaparthi", "Madakasira"),
        "Nellore" to listOf("Nellore", "Kavali", "Atmakur", "Kovur", "Buchireddypalem", "Udayagiri", "Allur"),
        "Kadapa" to listOf("Kadapa", "Proddatur", "Jammalamadugu", "Pulivendula", "Badvel", "Mydukur", "Kamalapuram"),
        "Visakhapatnam" to listOf("Visakhapatnam", "Bheemunipatnam", "Pendurthi", "Anandapuram"),
        "Anakapalli" to listOf("Anakapalli", "Narsipatnam", "Yelamanchili", "Chodavaram", "Payakaraopeta", "Madugula"),
        "Vizianagaram" to listOf("Vizianagaram", "Bobbili", "Cheepurupalli", "Gajapathinagaram", "Srungavarapukota"),
        "Srikakulam" to listOf("Srikakulam", "Amadalavalasa", "Narasannapeta", "Palasa", "Tekkali", "Ichchapuram", "Rajam"),
        "Warangal" to listOf("Warangal", "Narsampet", "Wardhannapet", "Parvathagiri", "Sangem", "Geesugonda"),
        "Hanamkonda" to listOf("Hanamkonda", "Kazipet", "Parkal", "Hasanparthy", "Elkathurthy"),
        "Nizamabad" to listOf("Nizamabad", "Armoor", "Bodhan", "Balkonda", "Bheemgal", "Dichpally", "Varni"),
        "Kamareddy" to listOf("Kamareddy", "Banswada", "Yellareddy", "Bichkunda", "Domakonda"),
        "Khammam" to listOf("Khammam", "Sathupalli", "Madhira", "Wyra", "Kalluru", "Nelakondapalli", "Kusumanchi"),
        "Karimnagar" to listOf("Karimnagar", "Jammikunta", "Huzurabad", "Choppadandi", "Manakondur", "Chigurumamidi"),
        "Nalgonda" to listOf("Nalgonda", "Miryalaguda", "Devarakonda", "Nakrekal", "Halia", "Narketpally"),
        "Suryapet" to listOf("Suryapet", "Kodad", "Huzurnagar", "Tungaturthi", "Mothey"),
        "Rangareddy" to listOf("Shamshabad", "Shadnagar", "Chevella", "Ibrahimpatnam", "Maheshwaram", "Moinabad"),
        "Siddipet" to listOf("Siddipet", "Gajwel", "Husnabad", "Dubbak", "Cheriyal"),
        "Mahabubnagar" to listOf("Mahabubnagar", "Jadcherla", "Devarkadra", "Bhoothpur", "Makthal"),
        "Adilabad" to listOf("Adilabad", "Boath", "Utnoor", "Ichoda", "Jainath"),
        "Medak" to listOf("Medak", "Toopran", "Narsapur", "Ramayampet", "Chegunta"),
        "Sangareddy" to listOf("Sangareddy", "Zaheerabad", "Sadasivpet", "Patancheru", "Narayankhed", "Jogipet"),
        "Nashik" to listOf("Lasalgaon", "Pimpalgaon Baswant", "Nashik", "Malegaon", "Sinnar", "Niphad", "Yeola", "Kalwan", "Dindori"),
        "Pune" to listOf("Pune", "Baramati", "Junnar", "Manchar", "Indapur", "Daund", "Shirur", "Khed"),
        "Nagpur" to listOf("Nagpur", "Kamptee", "Katol", "Narkhed", "Kalmeshwar", "Ramtek", "Umred"),
        "Ahmednagar" to listOf("Ahmednagar", "Rahata", "Shrirampur", "Sangamner", "Kopargaon", "Rahuri", "Newasa"),
        "Solapur" to listOf("Solapur", "Pandharpur", "Barshi", "Akluj", "Akkalkot", "Sangola"),
        "Kolhapur" to listOf("Kolhapur", "Ichalkaranji", "Jaysingpur", "Gadhinglaj", "Kagal", "Panhala"),
        "Bengaluru Rural" to listOf("Doddaballapura", "Devanahalli", "Hoskote", "Nelamangala", "Vijayapura"),
        "Mysuru" to listOf("Mysuru", "Nanjangud", "Hunsur", "K.R. Nagar", "T. Narasipura", "Periyapatna"),
        "Belagavi" to listOf("Belagavi", "Gokak", "Athani", "Chikkodi", "Bailhongal", "Saundatti"),
        "Kolar" to listOf("Kolar", "Bangarapet", "Malur", "Mulbagal", "Srinivaspur"),
        "Coimbatore" to listOf("Coimbatore", "Pollachi", "Mettupalayam", "Kinathukadavu", "Sulur", "Annur"),
        "Madurai" to listOf("Madurai", "Melur", "Usilampatti", "Thirumangalam", "Vadipatti"),
        "Erode" to listOf("Erode", "Gobichettipalayam", "Sathyamangalam", "Perundurai", "Bhavani", "Modakurichi"),
        "Thanjavur" to listOf("Thanjavur", "Kumbakonam", "Pattukkottai", "Orathanadu", "Papanasam"),
        "Idukki" to listOf("Kattappana", "Thodupuzha", "Nedumkandam", "Adimali", "Kumily", "Munnar"),
        "Palakkad" to listOf("Palakkad", "Ottapalam", "Chittur", "Alathur", "Mannarkkad", "Pattambi"),
        "Wayanad" to listOf("Kalpetta", "Sulthan Bathery", "Mananthavady", "Pulpally"),
        "Ludhiana" to listOf("Ludhiana", "Khanna", "Jagraon", "Samrala", "Raikot", "Payal"),
        "Amritsar" to listOf("Amritsar", "Ajnala", "Baba Bakala", "Rayya", "Majitha"),
        "Karnal" to listOf("Karnal", "Gharaunda", "Assandh", "Indri", "Nilokheri", "Taraori"),
        "Indore" to listOf("Indore", "Mhow", "Sanwer", "Depalpur", "Gautampura"),
        "Neemuch" to listOf("Neemuch", "Manasa", "Jawad", "Jeeran"),
        "Rajkot" to listOf("Rajkot", "Gondal", "Jetpur", "Jasdan", "Dhoraji", "Upleta"),
        "Jaipur" to listOf("Jaipur", "Chomu", "Shahpura", "Kotputli", "Bassi", "Chaksu"),
        "Azadpur Mandi" to listOf("Azadpur", "Adarsh Nagar", "Model Town", "Jahangirpuri")
    )

    val ALL_TOWNS: List<String> = DISTRICT_TO_TOWNS.values
        .flatten()
        .distinct()
        .sorted()

    fun districtsForState(state: String): List<String> {
        return STATES_AND_DISTRICTS[state]
            ?: STATES_AND_DISTRICTS.entries.firstOrNull { it.key.equals(state, ignoreCase = true) }?.value
            ?: listOf("Central District")
    }

    fun districtsPrioritizedForState(state: String): List<String> {
        return (districtsForState(state) + ALL_DISTRICTS).distinct()
    }

    fun townsForDistrict(district: String, state: String = ""): List<String> {
        val exact = DISTRICT_TO_TOWNS[district]
            ?: DISTRICT_TO_TOWNS.entries.firstOrNull { it.key.equals(district, ignoreCase = true) }?.value
        val stateDistrictTowns = if (state.isNotBlank()) {
            districtsForState(state).flatMap { DISTRICT_TO_TOWNS[it].orEmpty() }
        } else emptyList()

        val generatedFallbacks = if (district.isNotBlank() && district != "All Districts") {
            listOf(
                district,
                "$district Town",
                "$district APMC Mandi",
                "$district Rural",
                "$district Market Yard"
            )
        } else emptyList()

        return ((exact ?: emptyList()) + generatedFallbacks + stateDistrictTowns + ALL_TOWNS)
            .distinct()
    }
}

data class LocalizedUiStrings(
    val navHome: String,
    val navExplore: String,
    val navSeller: String,
    val navBuyer: String,
    val navAdmin: String,
    val navProfile: String,
    val heroTitle: String,
    val heroSubtitle: String,
    val sellerCta: String,
    val buyerCta: String,
    val searchPlaceholder: String,
    val exploreSearchPlaceholder: String,
    val marketLivePrice: String,
    val sellerDashboardTitle: String,
    val buyerHubTitle: String,
    val myCropsTab: String,
    val enquiriesTab: String,
    val buyersTab: String,
    val smartMatchTab: String,
    val savedTab: String,
    val sellCropButton: String,
    val postNeedButton: String,
    val viewDetailsButton: String,
    val speakToSearchHint: String,
    val stateLabel: String,
    val districtLabel: String,
    val townLabel: String,
    val languageLabel: String,
    val saveProfileButton: String,
)

object AppStrings {
    private val english = LocalizedUiStrings(
        navHome = "Home",
        navExplore = "Explore",
        navSeller = "Seller",
        navBuyer = "Buyer",
        navAdmin = "Admin",
        navProfile = "Profile",
        heroTitle = "Sell Your Crops Directly. Find the Right Buyers.",
        heroSubtitle = "Direct seller-to-buyer marketplace with live government market prices & AI price intelligence.",
        sellerCta = "I'm a Seller – Sell My Crops",
        buyerCta = "I'm a Buyer – Find Crops",
        searchPlaceholder = "Search crop or tap mic to speak...",
        exploreSearchPlaceholder = "Search crop or tap mic to speak...",
        marketLivePrice = "Market Live Price",
        sellerDashboardTitle = "Seller Dashboard",
        buyerHubTitle = "Buyer Hub",
        myCropsTab = "My Crops",
        enquiriesTab = "Enquiries",
        buyersTab = "Buyers",
        smartMatchTab = "Smart Match",
        savedTab = "Saved",
        sellCropButton = "Sell Crop",
        postNeedButton = "Post Need",
        viewDetailsButton = "View Details",
        speakToSearchHint = "Listening in",
        stateLabel = "State *",
        districtLabel = "District *",
        townLabel = "Village / Town *",
        languageLabel = "Preferred Language *",
        saveProfileButton = "Save & Continue"
    )

    private val telugu = LocalizedUiStrings(
        navHome = "హోమ్",
        navExplore = "అన్వేషించు",
        navSeller = "విక్రేత",
        navBuyer = "కొనుగోలుదారు",
        navAdmin = "అడ్మిన్",
        navProfile = "ప్రొఫైల్",
        heroTitle = "మీ పంటలను నేరుగా అమ్మండి. సరైన కొనుగోలుదారులను కనుగొనండి.",
        heroSubtitle = "ప్రభుత్వ మార్కెట్ ధరలు మరియు AI ధర విశ్లేషణతో నేరుగా విక్రేత-కొనుగోలుదారు వేదిక.",
        sellerCta = "నేను విక్రేతను – పంటలు అమ్ముతాను",
        buyerCta = "నేను కొనుగోలుదారుని – పంటలు కొనండి",
        searchPlaceholder = "పంట వెతకండి లేదా మైక్ నొక్కి మాట్లాడండి...",
        exploreSearchPlaceholder = "పంట పేరు వెతకండి లేదా మైక్ నొక్కి మాట్లాడండి...",
        marketLivePrice = "మార్కెట్ లైవ్ ధర",
        sellerDashboardTitle = "విక్రేత డ్యాష్‌బోర్డ్",
        buyerHubTitle = "కొనుగోలుదారు కేంద్రం",
        myCropsTab = "నా పంటలు",
        enquiriesTab = "విచారణలు",
        buyersTab = "కొనుగోలుదారులు",
        smartMatchTab = "స్మార్ట్ మ్యాచ్",
        savedTab = "సేవ్ చేసినవి",
        sellCropButton = "పంట అమ్మండి",
        postNeedButton = "అవసరం పోస్ట్",
        viewDetailsButton = "వివరాలు చూడండి",
        speakToSearchHint = "వినబడుతోంది:",
        stateLabel = "రాష్ట్రం *",
        districtLabel = "జిల్లా *",
        townLabel = "గ్రామం / పట్టణం *",
        languageLabel = "ఇష్టమైన భాష *",
        saveProfileButton = "సేవ్ చేసి కొనసాగండి"
    )

    private val hindi = LocalizedUiStrings(
        navHome = "होम",
        navExplore = "खोजें",
        navSeller = "विक्रेता",
        navBuyer = "खरीदार",
        navAdmin = "एडमिन",
        navProfile = "प्रोफ़ाइल",
        heroTitle = "अपनी फसलें सीधे बेचें। सही खरीदार खोजें।",
        heroSubtitle = "सरकारी मंडी भाव और AI मूल्य विश्लेषण के साथ सीधा विक्रेता-खरीदार मंच।",
        sellerCta = "मैं विक्रेता हूँ – फसल बेचें",
        buyerCta = "मैं खरीदार हूँ – फसल खरीदें",
        searchPlaceholder = "फसल खोजें या बोलने के लिए माइक दबाएं...",
        exploreSearchPlaceholder = "फसल खोजें या बोलने के लिए माइक दबाएं...",
        marketLivePrice = "मार्केट लाइव भाव",
        sellerDashboardTitle = "विक्रेता डैशबोर्ड",
        buyerHubTitle = "खरीदार केंद्र",
        myCropsTab = "मेरी फसलें",
        enquiriesTab = "पूछताछ",
        buyersTab = "खरीदार",
        smartMatchTab = "स्मार्ट मैच",
        savedTab = "सहेजे गए",
        sellCropButton = "फसल बेचें",
        postNeedButton = "मांग पोस्ट करें",
        viewDetailsButton = "विवरण देखें",
        speakToSearchHint = "सुन रहा हूँ:",
        stateLabel = "राज्य *",
        districtLabel = "ज़िला *",
        townLabel = "गाँव / शहर *",
        languageLabel = "पसंदीदा भाषा *",
        saveProfileButton = "सहेजें और आगे बढ़ें"
    )

    private val tamil = english.copy(
        navHome = "முகப்பு",
        navExplore = "தேடு",
        navSeller = "விற்பனையாளர்",
        navBuyer = "வாங்குபவர்",
        navProfile = "சுயவிவரம்",
        heroTitle = "உங்கள் பயிர்களை நேரடியாக விற்கவும். சரியான வாங்குபவர்களை கண்டறியவும்.",
        sellerCta = "நான் விற்பனையாளர் – பயிர்கள் விற்க",
        buyerCta = "நான் வாங்குபவர் – பயிர்கள் வாங்க",
        marketLivePrice = "சந்தை நேரடி விலை",
        sellerDashboardTitle = "விற்பனையாளர் பலகை",
        buyerHubTitle = "வாங்குபவர் மையம்",
        myCropsTab = "என் பயிர்கள்",
        enquiriesTab = "விசாரணைகள்",
        buyersTab = "வாங்குபவர்கள்"
    )

    private val kannada = english.copy(
        navHome = "ಮುಖಪುಟ",
        navExplore = "ಹುಡುಕಿ",
        navSeller = "ಮಾರಾಟಗಾರ",
        navBuyer = "ಖರೀದಿದಾರ",
        navProfile = "ಪ್ರೊಫೈಲ್",
        heroTitle = "ನಿಮ್ಮ ಬೆಳೆಗಳನ್ನು ನೇರವಾಗಿ ಮಾರಾಟ ಮಾಡಿ. ಸರಿಯಾದ ಖರೀದಿದಾರರನ್ನು ಹುಡುಕಿ.",
        sellerCta = "ನಾನು ಮಾರಾಟಗಾರ – ಬೆಳೆ ಮಾರಾಟ",
        buyerCta = "ನಾನು ಖರೀದಿದಾರ – ಬೆಳೆ ಹುಡುಕಿ",
        marketLivePrice = "ಮಾರುಕಟ್ಟೆ ನೇರ ದರ",
        sellerDashboardTitle = "ಮಾರಾಟಗಾರರ ಡ್ಯಾಶ್‌ಬೋರ್ಡ್",
        buyerHubTitle = "ಖರೀದಿದಾರರ ಕೇಂದ್ರ",
        myCropsTab = "ನನ್ನ ಬೆಳೆಗಳು",
        enquiriesTab = "ವಿಚಾರಣೆಗಳು",
        buyersTab = "ಖರೀದಿದಾರರು"
    )

    private val malayalam = english.copy(
        navHome = "ഹോം",
        navExplore = "തിരയുക",
        navSeller = "വിൽപ്പനക്കാരൻ",
        navBuyer = "വാങ്ങുന്നയാൾ",
        navProfile = "പ്രൊഫൈൽ",
        marketLivePrice = "വിപണി തത്സമയ വില",
        sellerDashboardTitle = "വിൽപ്പനക്കാരൻ ഡാഷ്ബോർഡ്",
        buyerHubTitle = "വാങ്ങുന്നയാൾ ഹബ്"
    )

    private val marathi = english.copy(
        navHome = "मुख्यपृष्ठ",
        navExplore = "शोध",
        navSeller = "विक्रेता",
        navBuyer = "खरेदीदार",
        navProfile = "प्रोफाइल",
        heroTitle = "तुमची पिके थेट विका. योग्य खरेदीदार शोधा.",
        marketLivePrice = "बाजार थेट भाव",
        sellerDashboardTitle = "विक्रेता डॅशबोर्ड",
        buyerHubTitle = "खरेदीदार केंद्र",
        myCropsTab = "माझी पिके",
        enquiriesTab = "चौकशी",
        buyersTab = "खरेदीदार"
    )

    private val gujarati = english.copy(
        navHome = "હોમ",
        navExplore = "શોધો",
        navSeller = "વેચનાર",
        navBuyer = "ખરીદનાર",
        navProfile = "પ્રોફાઇલ",
        marketLivePrice = "માર્કેટ લાઇવ ભાવ",
        sellerDashboardTitle = "વેચનાર ડેશબોર્ડ",
        buyerHubTitle = "ખરીદનાર હબ"
    )

    private val bengali = english.copy(
        navHome = "হোম",
        navExplore = "খুঁজুন",
        navSeller = "বিক্রেতা",
        navBuyer = "ক্রেতা",
        navProfile = "প্রোফাইল",
        marketLivePrice = "বাজারের লাইভ দাম",
        sellerDashboardTitle = "বিক্রেতা ড্যাশবোর্ড",
        buyerHubTitle = "ক্রেতা হাব"
    )

    private val punjabi = english.copy(
        navHome = "ਹੋਮ",
        navExplore = "ਖੋਜੋ",
        navSeller = "ਵਿਕਰੇਤਾ",
        navBuyer = "ਖਰੀਦਦਾਰ",
        navProfile = "ਪ੍ਰੋਫਾਈਲ",
        marketLivePrice = "ਮਾਰਕੀਟ ਲਾਈਵ ਭਾਅ",
        sellerDashboardTitle = "ਵਿਕਰੇਤਾ ਡੈਸ਼ਬੋਰਡ",
        buyerHubTitle = "ਖਰੀਦਦਾਰ ਹੱਬ"
    )

    private val odia = english.copy(
        navHome = "ହୋମ୍",
        navExplore = "ଖୋଜନ୍ତୁ",
        navSeller = "ବିକ୍ରେତା",
        navBuyer = "କ୍ରେତା",
        navProfile = "ପ୍ରୋଫାଇଲ୍",
        marketLivePrice = "ବଜାର ଲାଇଭ୍ ଦର"
    )

    fun forLang(code: String?): LocalizedUiStrings {
        return when (code?.lowercase()) {
            "te" -> telugu
            "hi" -> hindi
            "ta" -> tamil
            "kn" -> kannada
            "ml" -> malayalam
            "mr" -> marathi
            "gu" -> gujarati
            "bn" -> bengali
            "pa" -> punjabi
            "or" -> odia
            else -> english
        }
    }
}
