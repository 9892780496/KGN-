package com.example.data.local

data class TechnicianProfile(
    val name: String,
    val phone: String,
    val specialty: String,
    val rating: Double
)

object SeedData {

    val technicians: List<TechnicianProfile> = listOf(
        TechnicianProfile(
            name = "Imran Siddiqui",
            phone = "+91 98201 44510",
            specialty = "Automatic & Chronograph Master",
            rating = 4.9
        ),
        TechnicianProfile(
            name = "Meera Kulkarni",
            phone = "+91 98450 21983",
            specialty = "Antique & Pendulum Wall Clocks",
            rating = 4.8
        ),
        TechnicianProfile(
            name = "Rohan Sharma",
            phone = "+91 97112 63045",
            specialty = "Crystal, Gasket & Water Sealing",
            rating = 4.9
        ),
        TechnicianProfile(
            name = "Priya Nair",
            phone = "+91 98860 77214",
            specialty = "Quartz Battery & Strap Sizing",
            rating = 4.8
        )
    )

    fun technicianForCategory(category: String): TechnicianProfile {
        return when (category) {
            "Wristwatches" -> technicians[0]
            "Wall Clocks" -> technicians[1]
            "Straps & Care" -> technicians[2]
            else -> technicians[3]
        }
    }

    val products: List<ProductEntity> = listOf(
        ProductEntity(
            id = "w01",
            name = "Meridian Navy Leather Wristwatch",
            brand = "ChronoCraft",
            modelCode = "CC-MN-40",
            category = "Wristwatches",
            description = "Brushed 316L stainless steel case paired with a deep sunburst navy dial, copper baton indices, sapphire crystal, and hand-stitched cognac Italian leather strap.",
            price = 3499.0,
            originalPrice = 4299.0,
            rating = 4.9,
            reviewCount = 342,
            stockCount = 12,
            warrantyMonths = 24,
            installationEligible = true,
            installationFee = 199.0,
            imageKey = "wrist",
            badge = "Best Seller",
            specsPacked = "Case Size|40 mm Steel;Crystal|Anti-Reflective Sapphire;Movement|Japanese Miyota Quartz;Water Rating|5 ATM / 50m;Strap|20 mm Cognac Leather"
        ),
        ProductEntity(
            id = "w02",
            name = "Atelier Brushed Brass Wall Clock",
            brand = "HorologyHome",
            modelCode = "HH-BR-14",
            category = "Wall Clocks",
            description = "Architectural 14-inch silent-sweep wall clock with a brushed antique brass bezel, crisp matte ivory dial, and dark slate hands. Zero ticking noise for bedrooms and offices.",
            price = 1899.0,
            originalPrice = 2399.0,
            rating = 4.9,
            reviewCount = 264,
            stockCount = 18,
            warrantyMonths = 24,
            installationEligible = true,
            installationFee = 249.0,
            imageKey = "wall",
            badge = "Top Rated",
            specsPacked = "Diameter|14 in / 35.5 cm;Frame|Brushed Solid Brass;Movement|Silent Sweep Quartz;Power|1× AA Battery (Incl.);Mount|Recessed Keyhole"
        ),
        ProductEntity(
            id = "w03",
            name = "Sovereign Steel Chronograph Watch",
            brand = "ChronoCraft",
            modelCode = "CC-CH-42",
            category = "Wristwatches",
            description = "Precision tri-register silver dial chronograph with brushed steel bracelet, tachymeter inner track, luminous hands, and screw-down crown for daily durability.",
            price = 5999.0,
            originalPrice = 7499.0,
            rating = 4.8,
            reviewCount = 198,
            stockCount = 8,
            warrantyMonths = 36,
            installationEligible = true,
            installationFee = 199.0,
            imageKey = "hero",
            badge = "Save 20%",
            specsPacked = "Case Size|42 mm Stainless;Functions|60m Chronograph + Date;Movement|Hybrid Meca-Quartz;Water Rating|10 ATM / 100m;Bracelet|Solid Link Steel"
        ),
        ProductEntity(
            id = "w04",
            name = "Nordic Matte Ivory Wall Clock",
            brand = "HorologyHome",
            modelCode = "HH-NV-12",
            category = "Wall Clocks",
            description = "Clean 12-inch minimalist wall timepiece crafted for sunlit living spaces, studios, and conference rooms with high-contrast raised baton markers.",
            price = 1299.0,
            originalPrice = 1599.0,
            rating = 4.7,
            reviewCount = 143,
            stockCount = 25,
            warrantyMonths = 18,
            installationEligible = true,
            installationFee = 249.0,
            imageKey = "wall",
            badge = "Silent Sweep",
            specsPacked = "Diameter|12 in / 30 cm;Dial|Matte Warm Ivory;Glass|Low-Glare Mineral;Movement|Continuous Sweep;Weight|1.1 kg"
        ),
        ProductEntity(
            id = "w05",
            name = "Heritage Automatic Dress Watch",
            brand = "Valmont",
            modelCode = "VM-AD-39",
            category = "Wristwatches",
            description = "Slim exhibition-back mechanical automatic watch featuring a 42-hour power reserve, domed crystal, and refined midnight-blue dial.",
            price = 8999.0,
            originalPrice = 10499.0,
            rating = 4.9,
            reviewCount = 127,
            stockCount = 6,
            warrantyMonths = 36,
            installationEligible = true,
            installationFee = 249.0,
            imageKey = "wrist",
            badge = "3-Yr Warranty",
            specsPacked = "Movement|21-Jewel Automatic;Power Reserve|42 Hours;Case Back|Exhibition Glass;Diameter|39 mm;Strap|Quick-Release Leather"
        ),
        ProductEntity(
            id = "w06",
            name = "Grand Gallery Brass Wall Clock",
            brand = "HorologyHome",
            modelCode = "HH-GG-18",
            category = "Wall Clocks",
            description = "Oversized 18-inch statement wall clock built with a weighted brass frame and reinforced hanging bracket for foyers, showrooms, and lounges.",
            price = 3199.0,
            originalPrice = 3899.0,
            rating = 4.8,
            reviewCount = 92,
            stockCount = 9,
            warrantyMonths = 24,
            installationEligible = true,
            installationFee = 299.0,
            imageKey = "wall",
            badge = "Statement",
            specsPacked = "Diameter|18 in / 45 cm;Bezel|Hand-Brushed Brass;Movement|High-Torque Quartz;Bracket|Heavy-Duty Steel;Warranty|2 Years"
        ),
        ProductEntity(
            id = "w07",
            name = "Quick-Release Leather Strap Trio",
            brand = "StrapWorks",
            modelCode = "SW-TR-20",
            category = "Straps & Care",
            description = "Set of three full-grain 20 mm watch straps in Espresso Brown, Midnight Navy, and Warm Suede with stainless steel buckles and spring bars.",
            price = 1199.0,
            originalPrice = 1499.0,
            rating = 4.8,
            reviewCount = 214,
            stockCount = 31,
            warrantyMonths = 12,
            installationEligible = true,
            installationFee = 149.0,
            imageKey = "hero",
            badge = "Bundle",
            specsPacked = "Lug Width|20 mm (Also 22 mm);Material|Full-Grain Calf Leather;Pins|Quick-Release Spring Bars;Buckle|Brushed 316L Steel;Set|3 Straps"
        ),
        ProductEntity(
            id = "w08",
            name = "Master Watchmaker Care & Tool Kit",
            brand = "StrapWorks",
            modelCode = "SW-TK-16",
            category = "Tools & Batteries",
            description = "Complete bench kit with case-back opener, link pin remover, anti-magnetic tweezers, jeweler loupe, and microfiber polishing cloth.",
            price = 949.0,
            originalPrice = 1199.0,
            rating = 4.8,
            reviewCount = 176,
            stockCount = 24,
            warrantyMonths = 12,
            installationEligible = false,
            installationFee = 0.0,
            imageKey = "service",
            badge = "Essential",
            specsPacked = "Tools|16 Precision Pieces;Tweezers|Anti-Magnetic Steel;Loupe|10× Jeweler Magnifier;Openers|Adjustable Case Wrench;Cloth|Lint-Free Microfiber"
        ),
        ProductEntity(
            id = "w09",
            name = "Swiss Silver-Oxide Battery Pack",
            brand = "RenataPro",
            modelCode = "RP-BT-10",
            category = "Tools & Batteries",
            description = "Fresh zero-mercury silver-oxide watch battery assortment covering SR626SW, SR621SW, and SR920SW movements with silicone seal grease.",
            price = 499.0,
            originalPrice = 649.0,
            rating = 4.7,
            reviewCount = 309,
            stockCount = 60,
            warrantyMonths = 12,
            installationEligible = true,
            installationFee = 99.0,
            imageKey = "service",
            badge = "Fresh Stock",
            specsPacked = "Count|10 Cells + Gasket Grease;Chemistry|Silver Oxide 1.55V;Shelf Life|5 Years;Sizes|377 / 364 / 371;Safety|Leak-Proof Seal"
        ),
        ProductEntity(
            id = "w10",
            name = "Sapphire Polish & Gasket Seal Kit",
            brand = "Valmont",
            modelCode = "VM-CK-05",
            category = "Straps & Care",
            description = "Gentle case & bracelet cleaning foam, soft bristle brush, waterproof silicone O-ring grease, and anti-scratch cloth for wristwatches and clocks.",
            price = 549.0,
            originalPrice = 699.0,
            rating = 4.7,
            reviewCount = 118,
            stockCount = 38,
            warrantyMonths = 12,
            installationEligible = false,
            installationFee = 0.0,
            imageKey = "wrist",
            badge = null,
            specsPacked = "Formula|Ammonia-Free Gentle Foam;Brush|Ultra-Soft Horsehair;Sealant|Silicone Gasket Grease;Cloth|Dual-Weave Microfiber;Use|Steel, Gold & Titanium"
        )
    )
}
