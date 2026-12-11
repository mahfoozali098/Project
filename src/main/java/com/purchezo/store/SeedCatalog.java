package com.purchezo.store;

import com.purchezo.model.*;
import com.purchezo.util.SecurityUtil;

import java.time.Instant;
import java.util.List;

/**
 * Provides initial seed data when Purchezo starts with an empty database.
 */
final class SeedCatalog {

    private SeedCatalog() {}

    static void populate(DataStore store) {
        seedProducts(store);
        seedCoupons(store);
        seedUsers(store);
        seedReviews(store);
        seedOrders(store);
    }

    private static void seedProducts(DataStore store) {
        List<Product> items = List.of(
            // ELECTRONICS
            new Product(1, "PRZ-EL-101", "AuraWave Pro Wireless Headphones", "Electronics",
                189.99, 249.99, 4.9, 2, 28, "Bestseller",
                "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=700&auto=format&fit=crop&q=80",
                "Studio-grade hybrid active noise cancellation with 45-hour battery life, plush memory foam earcups, and spatial audio.",
                List.of("Hybrid Active Noise Cancellation", "45-Hour Playtime", "Fast USB-C Charging (10m = 5h)", "Bluetooth 5.3 Multi-point"), true),

            new Product(2, "PRZ-EL-102", "PulseFit Horizon Smartwatch", "Electronics",
                149.50, 189.00, 4.7, 1, 34, "Popular",
                "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=700&auto=format&fit=crop&q=80",
                "Edge-to-edge AMOLED smartwatch featuring dual-band GPS, continuous SpO2 & heart rate tracking, and 50m water resistance.",
                List.of("Always-on AMOLED Display", "Dual-Band GPS", "Heart Rate & SpO2 Sensor", "7-Day Battery Life"), true),

            new Product(3, "PRZ-EL-103", "Zenith Flow Mechanical Keyboard", "Electronics",
                124.00, 155.00, 4.8, 1, 19, "New",
                "https://images.unsplash.com/photo-1587829741301-dc798b83add3?w=700&auto=format&fit=crop&q=80",
                "Compact 75% hot-swappable mechanical keyboard with factory-lubed linear switches, frosted acoustic case, and tri-mode wireless.",
                List.of("Hot-Swappable Switches", "Frosted Acrylic Dampening", "Tri-Mode 2.4G / BT / USB-C", "PBT Double-Shot Keycaps"), true),

            new Product(4, "PRZ-EL-104", "SonicOrb Spatial Smart Speaker", "Electronics",
                94.00, 119.00, 4.6, 0, 22, "Trending",
                "https://images.unsplash.com/photo-1608043152269-423dbba4e7e1?w=700&auto=format&fit=crop&q=80",
                "360-degree omnidirectional acoustic driver wrapped in recycled acoustic knit fabric with multi-room Wi-Fi streaming.",
                List.of("360° Omnidirectional Audio", "AirPlay 2 & Chromecast", "Room-Tuning Microphone", "Recycled Acoustic Fabric"), false),

            new Product(5, "PRZ-EL-105", "LumenView 4K USB-C Webcam", "Electronics",
                89.00, 115.00, 4.7, 0, 15, "",
                "https://images.unsplash.com/photo-1587826080692-f439cd0b70da?w=700&auto=format&fit=crop&q=80",
                "Sony STARVIS 4K sensor with dual studio beamforming mics, magnetic privacy shutter, and auto-framing HDR.",
                List.of("True 4K 30fps / 1080p 60fps", "Dual Noise-Cancelling Mics", "Magnetic Privacy Cover", "Plug-and-Play USB-C"), false),

            new Product(6, "PRZ-EL-106", "VoltCore 140W GaN Charging Hub", "Electronics",
                64.99, 84.99, 4.9, 0, 45, "Bestseller",
                "https://images.unsplash.com/photo-1583863788434-e58a36330cf0?w=700&auto=format&fit=crop&q=80",
                "Palm-sized 4-port GaN fast charger capable of powering two laptops and two mobile devices simultaneously.",
                List.of("140W PD 3.1 Output", "3x USB-C + 1x USB-A", "Active Thermal Guard", "Foldable Travel Prongs"), false),

            // FASHION
            new Product(7, "PRZ-FA-201", "AeroLinen Relaxed Overshirt", "Fashion",
                78.00, 98.00, 4.8, 1, 24, "New",
                "https://images.unsplash.com/photo-1591047139829-d91aecb6caea?w=700&auto=format&fit=crop&q=80",
                "Breathable European flax-linen overshirt tailored with concealed corozo buttons and a clean architectural drape.",
                List.of("100% European Flax Linen", "Corozo Nut Buttons", "Pre-Washed Soft Finish", "Relaxed Tailored Fit"), true),

            new Product(8, "PRZ-FA-202", "Veloce Runner Knit Sneakers", "Fashion",
                118.00, 145.00, 4.8, 0, 31, "Trending",
                "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=700&auto=format&fit=crop&q=80",
                "Featherlight engineered mesh upper paired with a dual-density bio-EVA cushioned sole for effortless all-day stride.",
                List.of("Breathable 3D Knit Upper", "Bio-EVA Cushion Midsole", "Anti-Slip Gum Outsole", "Machine Washable"), true),

            new Product(9, "PRZ-FA-203", "Nordic Merino Crewneck Sweater", "Fashion",
                112.00, 140.00, 4.9, 0, 16, "Popular",
                "https://images.unsplash.com/photo-1576566588028-4147f3842f27?w=700&auto=format&fit=crop&q=80",
                "Ultra-fine 19.5-micron ethically sourced Australian merino wool knit that regulates warmth without bulk.",
                List.of("100% Extra-Fine Merino Wool", "Naturally Odor-Resistant", "Reinforced Ribbed Cuffs", "Responsible Wool Certified"), false),

            new Product(10, "PRZ-FA-204", "Solstice Polarized Aviators", "Fashion",
                69.00, 95.00, 4.6, 0, 38, "",
                "https://images.unsplash.com/photo-1511499767150-a48a237f0083?w=700&auto=format&fit=crop&q=80",
                "Japanese titanium frame sunglasses fitted with anti-reflective CR-39 polarized lenses and 100% UVA/UVB protection.",
                List.of("Featherweight Titanium Frame", "UV400 Polarized Lenses", "Anti-Smudge Oleophobic Coat", "Hard Vegan Case Included"), false),

            new Product(11, "PRZ-FA-205", "Urbanite Weatherproof Trench", "Fashion",
                195.00, 245.00, 4.9, 0, 11, "Limited",
                "https://images.unsplash.com/photo-1539533018447-63fcce2678e3?w=700&auto=format&fit=crop&q=80",
                "Three-layer seam-sealed matte shell trench coat engineered to shed rain while remaining crisp and breathable.",
                List.of("20,000mm Waterproof Rating", "Sealed Interior Seams", "Hidden Magnetic Placket", "Detachable Storm Hood"), false),

            // BEAUTY
            new Product(12, "PRZ-BE-301", "Lagoon Dew Hyaluronic Serum", "Beauty",
                46.00, 58.00, 4.9, 1, 52, "Bestseller",
                "https://images.unsplash.com/photo-1620916566398-39f1143ab7be?w=700&auto=format&fit=crop&q=80",
                "Multi-molecular hyaluronic acid complex infused with marine kelp bio-ferment and niacinamide for glass-skin hydration.",
                List.of("Triple-Weight Hyaluronic Acid", "Marine Kelp Bio-Ferment", "Fragrance-Free & Vegan", "Dermatologist Tested"), true),

            new Product(13, "PRZ-BE-302", "Botanica Velvet Barrier Cream", "Beauty",
                54.00, 68.00, 4.8, 0, 40, "Popular",
                "https://images.unsplash.com/photo-1556228720-195a672e8a03?w=700&auto=format&fit=crop&q=80",
                "Ceramide-rich whipped moisture cream formulated with squalane and centella asiatica to calm and lock in radiance.",
                List.of("5-Ceramide Lipid Complex", "Sugarcane Squalane", "Refillable Frosted Glass Jar", "Non-Comedogenic"), true),

            new Product(14, "PRZ-BE-303", "Solaris Sheer Mineral SPF 50", "Beauty",
                36.00, 44.00, 4.7, 0, 60, "New",
                "https://images.unsplash.com/photo-1571781926291-c477ebfd024b?w=700&auto=format&fit=crop&q=80",
                "Zero-white-cast fluid zinc oxide sunscreen with antioxidant green tea extract and a satin skin-like finish.",
                List.of("Broad Spectrum SPF 50 PA++++", "100% Non-Nano Zinc", "Zero White Cast", "Reef-Safe Formula"), false),

            new Product(15, "PRZ-BE-304", "Noir Amber Eau de Parfum", "Beauty",
                98.00, 125.00, 4.9, 0, 21, "Trending",
                "https://images.unsplash.com/photo-1541643600914-78b084683601?w=700&auto=format&fit=crop&q=80",
                "Warm, modern unisex fragrance layering bergamot zest, smoked cedarwood, white vetiver, and velvety ambergris.",
                List.of("22% Parfum Concentration", "50ml Artisanal Atomizer", "10-Hour Skin Longevity", "Clean Phthalate-Free"), false),

            new Product(16, "PRZ-BE-305", "SilkPulse Sonic Facial Brush", "Beauty",
                72.00, 92.00, 4.6, 0, 18, "",
                "https://images.unsplash.com/photo-1596462502278-27bfdc403348?w=700&auto=format&fit=crop&q=80",
                "Medical-grade silicone cleansing wand with 8,000 T-sonic pulsations per minute and warming rose-gold massage plate.",
                List.of("8,000 T-Sonic Pulses/Min", "IPX7 Fully Waterproof", "Heated Massage Side", "60-Day Battery Per Charge"), false),

            // HOME
            new Product(17, "PRZ-HM-401", "Kyoto Ceramic Pour-Over Set", "Home",
                68.00, 85.00, 4.9, 1, 27, "Bestseller",
                "https://images.unsplash.com/photo-1514432324607-a09d9b4aefdd?w=700&auto=format&fit=crop&q=80",
                "Hand-glazed stoneware dripper and carafe engineered with spiral ribs for sweet, balanced single-origin extraction.",
                List.of("High-Fired Matte Stoneware", "600ml Carafe + Dripper", "Includes 40 Paper Filters", "Dishwasher Safe"), true),

            new Product(18, "PRZ-HM-402", "Halo Ambient Glass Table Lamp", "Home",
                114.00, 139.00, 4.8, 0, 17, "Trending",
                "https://images.unsplash.com/photo-1507473885765-e6ed057f782c?w=700&auto=format&fit=crop&q=80",
                "Mouth-blown opal glass diffuser atop a brushed anodized base with stepless touch dimming from 2200K candle to 4000K daylight.",
                List.of("Cordless 24-Hour Battery", "Touch Stepless Dimmer", "USB-C Rechargeable", "Opal Mouth-Blown Glass"), true),

            new Product(19, "PRZ-HM-403", "MistFlow Ultrasonic Diffuser", "Home",
                58.00, 74.00, 4.7, 0, 33, "",
                "https://images.unsplash.com/photo-1602928321679-560bb453f190?w=700&auto=format&fit=crop&q=80",
                "Whisper-quiet stone-textured aroma diffuser with 300ml reservoir, timer presets, and soft lagoon ambient glow.",
                List.of("Whisper-Quiet <22dB", "8-Hour Continuous Mist", "Auto Shut-Off Safety", "BPA-Free Stoneware Shell"), false),

            new Product(20, "PRZ-HM-404", "CloudWeave Organic Throw Blanket", "Home",
                84.00, 108.00, 4.9, 0, 25, "Eco",
                "https://images.unsplash.com/photo-1580301762395-21ce84d00bc6?w=700&auto=format&fit=crop&q=80",
                "Four-layer GOTS-certified organic Turkish cotton gauze throw woven for cloud-soft weight and year-round comfort.",
                List.of("100% Organic Turkish Cotton", "Generous 55x75 Inch Size", "OEKO-TEX Standard 100", "Hand-Knotted Fringe"), false),

            new Product(21, "PRZ-HM-405", "AeroPure Smart HEPA Purifier", "Home",
                165.00, 210.00, 4.8, 0, 14, "Popular",
                "https://images.unsplash.com/photo-1585771724684-38269d6639fd?w=700&auto=format&fit=crop&q=80",
                "True H13 medical-grade HEPA air purifier with laser PM2.5 air quality ring and ultra-quiet sleep mode.",
                List.of("99.97% H13 HEPA Filtration", "Covers Up To 450 sq ft", "Real-Time Laser PM2.5 Sensor", "21dB Night Mode"), false),

            // SPORTS
            new Product(22, "PRZ-SP-501", "TerraGrip Cork & Rubber Yoga Mat", "Sports",
                76.00, 96.00, 4.9, 1, 30, "Eco",
                "https://images.unsplash.com/photo-1592432678016-e910b452f9a2?w=700&auto=format&fit=crop&q=80",
                "Antimicrobial Portuguese cork top layer bonded to 5mm natural tree rubber for unbeatable grip even during hot yoga.",
                List.of("Sustainable Portuguese Cork", "5mm Joint-Cushioning Rubber", "Zero PVC or Toxic Glues", "Includes Cotton Carry Strap"), true),

            new Product(23, "PRZ-SP-502", "HydroPeak Insulated Titanium Bottle", "Sports",
                42.00, 54.00, 4.8, 0, 58, "Bestseller",
                "https://images.unsplash.com/photo-1602143407151-7111542de6e8?w=700&auto=format&fit=crop&q=80",
                "Triple-wall vacuum-insulated 24oz flask that keeps water ice-cold for 36 hours or coffee piping hot for 14 hours.",
                List.of("36h Cold / 14h Hot", "18/8 Surgical Stainless Core", "Leakproof Chug & Sip Cap", "Powder-Coat Matte Grip"), false),

            new Product(24, "PRZ-SP-503", "Kinetix Deep Tissue Massage Gun", "Sports",
                134.00, 175.00, 4.7, 0, 20, "Popular",
                "https://images.unsplash.com/photo-1571019613454-1cb2f99b2d8b?w=700&auto=format&fit=crop&q=80",
                "Brushless high-torque percussion massager with 5 speed levels, 6 precision attachments, and OLED pressure meter.",
                List.of("Brushless Quiet Motor", "5 Speeds (1400-3200 RPM)", "6 Interchangeable Heads", "4-Hour Battery + Travel Case"), true),

            new Product(25, "PRZ-SP-504", "StridePro Carbon Jump Rope", "Sports",
                34.00, 45.00, 4.7, 0, 42, "",
                "https://images.unsplash.com/photo-1517836357463-d25dfeac3438?w=700&auto=format&fit=crop&q=80",
                "Dual ball-bearing aircraft aluminum handles with quick-adjust coated steel cables for effortless double-unders.",
                List.of("Dual Japanese Ball Bearings", "Knurled Aluminum Grips", "2 Coated Steel Cables", "Tool-Free Length Lock"), false),

            new Product(26, "PRZ-SP-505", "Summit 28L Waterproof Trail Pack", "Sports",
                128.00, 159.00, 4.8, 0, 15, "New",
                "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?w=700&auto=format&fit=crop&q=80",
                "Ripstop recycled nylon daypack with suspended ventilated back panel, hydration sleeve, and deployable rain fly.",
                List.of("28L Ripstop Recycled Nylon", "3L Hydration Bladder Ready", "Breathable Trampoline Back", "YKK AquaGuard Zippers"), false),

            // ACCESSORIES
            new Product(27, "PRZ-AC-601", "Nomad Tech Organizer Folio", "Accessories",
                48.00, 62.00, 4.8, 0, 39, "Bestseller",
                "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?w=700&auto=format&fit=crop&q=80",
                "Origami-opening water-resistant tech pouch with elastic loops for SSDs, GaN chargers, cables, and styluses.",
                List.of("180° Lay-Flat Origami Design", "Water-Repellent Ballistic Weave", "Microfiber Apple Pencil Slot", "Hidden AirTag Pocket"), true),

            new Product(28, "PRZ-AC-602", "Chronos Minimalist Steel Watch", "Accessories",
                158.00, 199.00, 4.9, 1, 13, "Limited",
                "https://images.unsplash.com/photo-1524805444758-089113d48a6d?w=700&auto=format&fit=crop&q=80",
                "Sapphire crystal 40mm timepiece powered by Japanese Miyota movement with quick-release Italian calfskin strap.",
                List.of("Scratchproof Sapphire Glass", "316L Brushed Surgical Steel", "5 ATM Water Resistance", "Quick-Release Strap Pins"), true),

            new Product(29, "PRZ-AC-603", "MagVault Slim Carbon Wallet", "Accessories",
                52.00, 68.00, 4.7, 0, 44, "Popular",
                "https://images.unsplash.com/photo-1627123424574-724758594e93?w=700&auto=format&fit=crop&q=80",
                "CNC-machined RFID-blocking cardholder with smooth thumb-eject trigger holding up to 8 cards and folded bills.",
                List.of("RFID/NFC Signal Shielding", "Aerospace Carbon & Aluminum", "Instant Thumb-Eject Access", "Detachable Cash Strap"), false),

            new Product(30, "PRZ-AC-604", "Vanguard Laptop Sleeve 16\"", "Accessories",
                56.00, 72.00, 4.8, 0, 29, "New",
                "https://images.unsplash.com/photo-1548036328-c9fa89d128fa?w=700&auto=format&fit=crop&q=80",
                "Corner-armored recycled felt & vegan leather laptop sleeve with magnetic flap closure and front accessory gusset.",
                List.of("Fits 14\" to 16\" Laptops", "360° Corner Impact Bumper", "Magnetic Flap (No Scratches)", "Plush Micro-Suede Lining"), false)
        );

        for (Product p : items) {
            store.putSeedProduct(p);
        }
    }

    private static void seedCoupons(DataStore store) {
        store.putSeedCoupon(new Coupon("FLOW10", 10.0, 0.0, true, "10% off any order — Purchezo Flow Club"));
        store.putSeedCoupon(new Coupon("WELCOME15", 15.0, 75.0, true, "15% off orders $75+ for new customers"));
        store.putSeedCoupon(new Coupon("PURCHEZO20", 20.0, 180.0, true, "20% off orders $180+ storewide"));
    }

    private static void seedUsers(DataStore store) {
        String adminSalt = SecurityUtil.generateSalt();
        store.putSeedUser(new User(
            1, "Purchezo Admin", "admin@purchezo.com",
            adminSalt, SecurityUtil.hashPassword("admin123", adminSalt),
            "ADMIN", Instant.now().toString()
        ));

        String userSalt = SecurityUtil.generateSalt();
        store.putSeedUser(new User(
            2, "Alex Mercer", "alex@purchezo.com",
            userSalt, SecurityUtil.hashPassword("flow123", userSalt),
            "CUSTOMER", Instant.now().toString()
        ));
    }

    private static void seedReviews(DataStore store) {
        store.putSeedReview(new Review(1, 1, "Elena R.", 5,
            "The ANC blocks out my entire morning train commute and the earcups stay cool for hours.", "2026-11-18T10:15:00Z"));
        store.putSeedReview(new Review(2, 1, "Marcus T.", 5,
            "Multipoint Bluetooth switching between my laptop and phone is seamless. Best headphones I have owned.", "2026-11-24T14:40:00Z"));
        store.putSeedReview(new Review(3, 2, "Priya S.", 5,
            "Bright screen even outdoors and battery comfortably lasts a full week with GPS runs.", "2026-11-20T08:12:00Z"));
        store.putSeedReview(new Review(4, 3, "Devon K.", 5,
            "Deep thocky sound straight out of the box. The frosted acrylic glow looks incredible on my desk.", "2026-11-27T19:05:00Z"));
        store.putSeedReview(new Review(5, 7, "Sofia M.", 5,
            "Crisp linen drape and zero itchiness. Works effortlessly over a tee or buttoned up.", "2026-11-29T11:20:00Z"));
        store.putSeedReview(new Review(6, 12, "Hannah L.", 5,
            "Absorbs in seconds with zero stickiness. My skin barrier feels noticeably calmer.", "2026-12-01T09:50:00Z"));
        store.putSeedReview(new Review(7, 17, "Liam C.", 5,
            "Holds brew temperature well and the matte glaze feels artisanal in hand.", "2026-12-02T16:30:00Z"));
        store.putSeedReview(new Review(8, 22, "Nadia P.", 5,
            "The cork surface actually gets grippier during hot vinyasa. Love that it lies completely flat.", "2026-12-04T07:45:00Z"));
        store.putSeedReview(new Review(9, 28, "Julian W.", 5,
            "Clean dial proportions and the sapphire crystal still looks brand new after daily wear.", "2026-12-05T18:10:00Z"));
    }

    private static void seedOrders(DataStore store) {
        Order o1 = new Order();
        o1.setId("PRZ-1001");
        o1.setCustomerName("Alex Mercer");
        o1.setEmail("alex@purchezo.com");
        o1.setPhone("+1 (555) 234-8910");
        o1.setAddress("420 Lagoon Boulevard, Suite 4B");
        o1.setCity("San Francisco");
        o1.setPostalCode("94107");
        o1.setCountry("United States");
        o1.setPaymentMethod("Card •••• 4242");
        o1.setItems(List.of(
            new OrderItem(1, "AuraWave Pro Wireless Headphones", 189.99, 1,
                "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=700&auto=format&fit=crop&q=80"),
            new OrderItem(12, "Lagoon Dew Hyaluronic Serum", 46.00, 1,
                "https://images.unsplash.com/photo-1620916566398-39f1143ab7be?w=700&auto=format&fit=crop&q=80")
        ));
        o1.setSubtotal(235.99);
        o1.setDiscount(23.60);
        o1.setShippingFee(0.0);
        o1.setTax(16.99);
        o1.setTotal(229.38);
        o1.setCouponCode("FLOW10");
        o1.setStatus("SHIPPED");
        o1.setCreatedAt("2026-12-08T14:22:00Z");
        store.putSeedOrder(o1);

        Order o2 = new Order();
        o2.setId("PRZ-1002");
        o2.setCustomerName("Elena Rostova");
        o2.setEmail("elena@example.com");
        o2.setPhone("+1 (555) 890-3321");
        o2.setAddress("88 Harbor View Lane");
        o2.setCity("Seattle");
        o2.setPostalCode("98101");
        o2.setCountry("United States");
        o2.setPaymentMethod("Purchezo Pay");
        o2.setItems(List.of(
            new OrderItem(17, "Kyoto Ceramic Pour-Over Set", 68.00, 1,
                "https://images.unsplash.com/photo-1514432324607-a09d9b4aefdd?w=700&auto=format&fit=crop&q=80")
        ));
        o2.setSubtotal(68.00);
        o2.setDiscount(0.0);
        o2.setShippingFee(7.99);
        o2.setTax(5.44);
        o2.setTotal(81.43);
        o2.setCouponCode("");
        o2.setStatus("DELIVERED");
        o2.setCreatedAt("2026-12-05T09:10:00Z");
        store.putSeedOrder(o2);
    }
}
