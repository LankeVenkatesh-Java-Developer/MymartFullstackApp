package com.mymart.product.config;

import com.mymart.category.entity.Category;
import com.mymart.category.repository.CategoryRepository;
import com.mymart.common.utils.SlugUtil;
import com.mymart.product.entity.Product;
import com.mymart.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Idempotent sample-data seeder. Creates any missing catalog categories and inserts
 * 5 realistic products per category (125 total). Products are skipped when their
 * SKU already exists, so restarts never duplicate or overwrite data.
 * Disable with app.data-seed.products.enabled=false.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SampleProductDataInitializer implements ApplicationRunner {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Value("${app.data-seed.products.enabled:true}")
    private boolean enabled;

    private record CatSeed(String name, String phrase, String[] specKeys,
                           String[][] specOptions, String[] products) {
    }

    private static final CatSeed[] CATALOG = {
            new CatSeed("Electronics", "premium gadgets and electronics",
                    new String[]{"RAM", "Storage", "Display", "Processor", "Warranty"},
                    new String[][]{{"4 GB", "8 GB", "16 GB"}, {"64 GB", "128 GB", "256 GB"},
                            {"5.5 inch", "6.1 inch", "6.5 inch"}, {"Snapdragon 695", "Intel i5", "Dimensity 7050"},
                            {"1 year", "2 years"}},
                    new String[]{
                            "Samsung Galaxy M35 5G|Samsung|18999|21999|45",
                            "Dell Inspiron 15 Laptop|Dell|52490|59990|18",
                            "Sony WH-1000XM4 Headphones|Sony|24990|29990|32",
                            "boAt Airdopes 141 TWS Earbuds|boAt|1299|1990|120",
                            "Lenovo IdeaPad Slim 3 Ryzen 5|Lenovo|46990|52990|25"}),
            new CatSeed("Fashion & Apparel", "trendy clothing and apparel",
                    new String[]{"Material", "Fit", "Size", "Care", "Occasion"},
                    new String[][]{{"100% Cotton", "Polyester blend", "Rayon"}, {"Regular", "Slim", "Relaxed"},
                            {"S", "M", "L", "XL"}, {"Machine wash", "Dry clean"}, {"Casual", "Formal", "Party"}},
                    new String[]{
                            "Men's Cotton Kurta|FabIndia|899|1299|80",
                            "Women's Floral Kurti|Biba|749|1099|65",
                            "Men's Slim Fit Jeans|Levi's|2499|3299|40",
                            "Women's Printed Cotton Saree|Kalini|1599|2199|30",
                            "Kids' Graphic T-Shirt|Pantaloons|399|599|95"}),
            new CatSeed("Home & Kitchen", "kitchen and home essentials",
                    new String[]{"Material", "Capacity", "Power", "Warranty", "Country of Origin"},
                    new String[][]{{"Stainless steel", "Aluminium", "Glass"}, {"1 L", "3 L", "5 L"},
                            {"750 W", "1000 W", "2000 W"}, {"1 year", "2 years"}, {"India"}},
                    new String[]{
                            "Prestige Pressure Cooker 5L|Prestige|1899|2499|35",
                            "Borosil Mixing Bowl Set 3pc|Borosil|899|1299|70",
                            "Hawkins Non-Stick Frying Pan 24cm|Hawkins|799|1099|55",
                            "Milton Water Bottle 1L|Milton|349|499|110",
                            "Butterfly Mixer Grinder 750W|Butterfly|2899|3599|22"}),
            new CatSeed("Grocery & Food", "everyday grocery and food staples",
                    new String[]{"Net Quantity", "Shelf Life", "Ingredients", "Storage", "Brand"},
                    new String[][]{{"500 g", "1 kg", "5 kg"}, {"6 months", "12 months"},
                            {"100% natural", "No added preservatives"}, {"Cool dry place", "Refrigerate"}, {"Tata", "Aashirvaad"}},
                    new String[]{
                            "Tata Sampann Basmati Rice 1kg|Tata Sampann|145|165|200",
                            "Fortune Sunlite Cooking Oil 1L|Fortune|175|195|180",
                            "Organic Almonds 500g|Happilo|549|649|90",
                            "Tata Salt Iodised 1kg|Tata Salt|28|32|400",
                            "Tata Tea Green Tea 100 Bags|Tata Tea|135|155|150"}),
            new CatSeed("Beauty & Personal Care", "skincare and personal care products",
                    new String[]{"Volume", "Skin Type", "Key Ingredient", "SPF", "Cruelty Free"},
                    new String[][]{{"50 ml", "100 ml", "200 ml"}, {"All skin types", "Oily", "Dry"},
                            {"Vitamin C", "Neem", "Aloe Vera"}, {"SPF 30", "SPF 50", "No SPF"}, {"Yes", "No"}},
                    new String[]{
                            "Himalaya Purifying Neem Face Wash 100ml|Himalaya|145|185|150",
                            "Lakme Vitamin C Face Serum 30ml|Lakme|499|699|60",
                            "Nivea Soft Light Moisturiser 200ml|Nivea|249|299|85",
                            "Clinic Plus Shampoo 340ml|Clinic Plus|189|229|120",
                            "Biotique Sunscreen SPF50 120ml|Biotique|299|399|70"}),
            new CatSeed("Sports & Fitness", "sports gear and fitness equipment",
                    new String[]{"Material", "Size", "Weight", "Usage", "Warranty"},
                    new String[][]{{"PU", "Leather", "Mesh"}, {"S", "M", "L"}, {"200 g", "500 g", "1 kg"},
                            {"Indoor", "Outdoor", "All surfaces"}, {"6 months", "1 year"}},
                    new String[]{
                            "Nivia Football Size 5|Nivia|899|1299|75",
                            "Yonex Astrox Badminton Racket|Yonex|3499|4299|25",
                            "Wildcraft Pro Yoga Mat 6mm|Wildcraft|799|1099|60",
                            "Cosco Rubber Dumbbell Set 10kg|Cosco|1499|1999|30",
                            "Nivia Kashmir Willow Cricket Bat|Nivia|1899|2499|20"}),
            new CatSeed("Books & Stationery", "books, notebooks and stationery",
                    new String[]{"Class/Level", "Pages", "Binding", "Language", "Publisher"},
                    new String[][]{{"Class 6", "Class 10", "Class 12"}, {"100", "200", "500"},
                            {"Spiral", "Hardcover", "Paperback"}, {"English", "Hindi"}, {"NCERT", "MyMart Books"}},
                    new String[]{
                            "Class 10 Mathematics Guide Set of 2|MyMart Books|349|499|120",
                            "Class 12 Physics NCERT Textbook|NCERT|425|450|80",
                            "Class 6 English Reader Book|Ratna Sagar|210|260|95",
                            "Pilot G2 Premium Pens 10 Pack|Pilot|399|499|140",
                            "Classmate 200pg Notebook 5 Pack|Classmate|299|399|160"}),
            new CatSeed("Toys & Baby Products", "toys and baby essentials",
                    new String[]{"Age Group", "Material", "Pieces", "Safety", "Theme"},
                    new String[][]{{"0-12 months", "1-3 years", "3+"}, {"BPA-free plastic", "Fabric", "Wood"},
                            {"10", "50", "120"}, {"CE certified", "Non-toxic"}, {"Educational", "Action", "Soft"}},
                    new String[]{
                            "FunBlast Building Blocks 120 pcs|FunBlast|799|1099|90",
                            "Babyhug Soft Toy Elephant 12 inch|Babyhug|349|499|110",
                            "Hot Wheels Track Builder Set|Hot Wheels|1299|1699|45",
                            "Lego City Police Station 60316|LEGO|4999|5499|15",
                            "Fisher-Price Activity Gym|Fisher-Price|2499|2999|25"}),
            new CatSeed("Furniture & Decor", "furniture and home decor",
                    new String[]{"Material", "Dimensions", "Weight Capacity", "Assembly", "Warranty"},
                    new String[][]{{"Engineered wood", "Sheesham", "Steel"}, {"Single", "Queen", "King"},
                            {"100 kg", "150 kg"}, {"Tool-free", "Professional"}, {"1 year", "5 years"}},
                    new String[]{
                            "Wakefit Memory Foam Mattress Queen|Wakefit|6999|9999|20",
                            "Nilkamal Study Table 1.2m|Nilkamal|3499|4499|30",
                            "Godrej 3-Door Wardrobe|Godrej|18999|22999|10",
                            "Sheesham Coffee Table 4-Seater|Furniture Bazaar|7999|9999|15",
                            "Boho Macrame Wall Hanging|Decor Villa|599|899|50"}),
            new CatSeed("Watches & Accessories", "watches and fashion accessories",
                    new String[]{"Case Size", "Strap Material", "Water Resistance", "Movement", "Warranty"},
                    new String[][]{{"40 mm", "42 mm", "44 mm"}, {"Silicone", "Leather", "Steel"},
                            {"30 m", "50 m", "100 m"}, {"Quartz", "Automatic"}, {"1 year", "2 years"}},
                    new String[]{
                            "Fossil Gen 6 Smartwatch|Fossil|24995|29995|12",
                            "Titan Analog Men's Watch|Titan|5495|6495|25",
                            "Fastrack Reflex Active Band|Fastrack|1995|2495|40",
                            "Casio G-Shock GA-2100|Casio|8990|9990|18",
                            "Noise ColorFit Smartwatch Pro|Noise|2499|3299|70"}),
            new CatSeed("Automotive Accessories", "car and bike accessories",
                    new String[]{"Compatibility", "Material", "Warranty", "Installation", "Brand"},
                    new String[][]{{"Universal", "Maruti", "Honda"}, {"ABS plastic", "Aluminium", "Rubber"},
                            {"6 months", "1 year"}, {"DIY", "Professional"}, {"Bosch", "3M"}},
                    new String[]{
                            "Michelin Tyre Tube 90/90-17|Michelin|450|550|60",
                            "3M Full HD Dash Cam|3M|5999|6999|22",
                            "Philips H7 Car Headlamp Bulb|Philips|899|1099|80",
                            "Rinspeed Universal Seat Covers|Rinspeed|1299|1599|35",
                            "Bosch Iridium Spark Plug|Bosch|649|799|50"}),
            new CatSeed("Pet Supplies", "food and accessories for pets",
                    new String[]{"Pet Type", "Net Weight", "Flavor", "Age", "Type"},
                    new String[][]{{"Dog", "Cat", "Both"}, {"500 g", "1 kg", "3 kg"},
                            {"Chicken", "Fish", "Beef"}, {"Adult", "Puppy", "Kitten"}, {"Dry food", "Wet food", "Accessory"}},
                    new String[]{
                            "Pedigree Adult Dog Food 3kg|Pedigree|899|999|70",
                            "Whiskas Adult Cat Food 1.2kg|Whiskas|445|495|90",
                            "Trixie Dog Leash 1.5m|Trixie|349|449|55",
                            "Catit Jumbo Litter Box|Catit|699|849|30",
                            "Petoneer Automatic Pet Feeder|Petoneer|2499|2999|18"}),
            new CatSeed("Travel & Luggage", "bags and luggage for travel",
                    new String[]{"Capacity", "Material", "Wheels", "Warranty", "Size"},
                    new String[][]{{"20 L", "40 L", "70 L"}, {"Polycarbonate", "Nylon", "ABS"},
                            {"2-wheel", "4-wheel", "No wheels"}, {"1 year", "5 years"}, {"Cabin", "Check-in", "Backpack"}},
                    new String[]{
                            "American Tourister Cabin Bag 55cm|American Tourister|3499|4499|35",
                            "Safari Trolley Bag 28 inch|Safari|4999|5999|20",
                            "Wildcraft Laptop Backpack 15.6 inch|Wildcraft|1899|2299|45",
                            "Skybags Expandable Suitcase 24 inch|Skybags|3999|4999|28",
                            "VIP Suitcase 24 inch Hardside|VIP|3299|3999|32"}),
            new CatSeed("Garden & Outdoors", "gardening tools and outdoor essentials",
                    new String[]{"Material", "Size", "Capacity", "Usage", "Warranty"},
                    new String[][]{{"Stainless steel", "Plastic", "Bamboo"}, {"Small", "Medium", "Large"},
                            {"1 L", "5 L", "10 L"}, {"Indoor", "Outdoor"}, {"6 months", "1 year"}},
                    new String[]{
                            "Fiskars Steel Pruning Shears|Fiskars|899|1099|40",
                            "Kisan Compost Bin 15L|Kisan|1499|1899|15",
                            "Metal Watering Can 2L|Garden Pro|549|699|50",
                            "Garden Trellis Net 3x10ft|GreenLeaf|399|499|60",
                            "Bird Feeder House Wooden|NatureNest|799|999|25"}),
            new CatSeed("Jewelry", "gold, silver and diamond jewelry",
                    new String[]{"Metal", "Purity", "Weight", "Occasion", "Hallmark"},
                    new String[][]{{"Gold", "Silver", "Diamond"}, {"22K", "18K", "925"},
                            {"2 g", "5 g", "10 g"}, {"Wedding", "Daily wear", "Festive"}, {"BIS Hallmarked", "IGI Certified"}},
                    new String[]{
                            "Tanishq Gold Stud Earrings|Tanishq|4999|5999|30",
                            "Malabar Gold Necklace 22K|Malabar Gold|24999|29999|8",
                            "GRT Diamond Solitaire Ring|GRT|15999|19999|12",
                            "Silver Jhumka Earrings Oxidised|Silver Palace|799|999|45",
                            "Kalyan Jewellers Gold Bangle|Kalyan Jewellers|34999|39999|6"}),
            new CatSeed("Cleaning & Household", "cleaning and household supplies",
                    new String[]{"Volume", "Surface", "Scent", "Type", "Pack Size"},
                    new String[][]{{"250 ml", "500 ml", "1 L"}, {"Floor", "Kitchen", "Bathroom"},
                            {"Lemon", "Lavender", "Unscented"}, {"Liquid", "Gel", "Powder"}, {"1", "2", "6"}},
                    new String[]{
                            "Vim Dishwash Gel 750ml Lemon|Vim|145|175|160",
                            "Harpic Original Toilet Cleaner 500ml|Harpic|99|129|140",
                            "Cif Floor Cleaner Lemon 1L|Cif|199|249|80",
                            "Dettol Antiseptic Liquid 550ml|Dettol|189|229|110",
                            "Scotch-Brite Scrub Pad 10 Pack|Scotch-Brite|149|199|95"}),
            new CatSeed("Baby Care", "diapers, wipes and baby care essentials",
                    new String[]{"Age/Size", "Count", "Material", "Hypoallergenic", "Type"},
                    new String[][]{{"Newborn", "M", "L"}, {"44", "80", "120"}, {"Cotton", "Soft non-woven"},
                            {"Yes", "No"}, {"Diapers", "Wipes", "Lotion"}},
                    new String[]{
                            "Pampers Diapers Medium 44 pcs|Pampers|899|999|75",
                            "Johnson's Baby Powder 400g|Johnson's|265|299|90",
                            "Huggies Fresh Baby Wipes 80 pcs|Huggies|249|299|100",
                            "Chicco Natural Feeding Bottle 250ml|Chicco|549|649|40",
                            "Mamaearth Baby Lotion 200ml|Mamaearth|349|399|55"}),
            new CatSeed("Fragrances & Perfumes", "designer perfumes and fragrances",
                    new String[]{"Volume", "Fragrance Family", "Longevity", "Gender", "Concentration"},
                    new String[][]{{"60 ml", "100 ml", "125 ml"}, {"Fresh", "Woody", "Floral", "Aquatic"},
                            {"4-6 hours", "6-8 hours"}, {"Men", "Women", "Unisex"}, {"EDP", "EDT"}},
                    new String[]{
                            "Chanel No.5 Eau de Parfum 100ml|Chanel|12995|14995|10",
                            "Dior Sauvage EDT 60ml|Dior|7995|8995|18",
                            "Guess Seduct Woman 75ml|Guess|3295|3995|22",
                            "Davidoff Cool Water EDT 125ml|Davidoff|4495|5495|15",
                            "Nautica Voyage EDT 100ml|Nautica|1995|2495|30"}),
            new CatSeed("Musical Instruments", "instruments for beginners and professionals",
                    new String[]{"Type", "Size", "Material", "Skill Level", "Includes"},
                    new String[][]{{"String", "Keyboard", "Percussion", "Wind"}, {"Full", "Half", "3/4"},
                            {"Wood", "Plastic", "Metal"}, {"Beginner", "Intermediate", "Professional"}, {"Bag", "Stand", "Tuner"}},
                    new String[]{
                            "Yamaha F310 Acoustic Guitar|Yamaha|8499|9999|12",
                            "Casio CT-S1 61-Key Keyboard|Casio|11999|13999|10",
                            "Harmonium 26-Key with Bellows|Rangili|5499|6499|15",
                            "Tabla Set with Bol|Tabla House|3999|4999|18",
                            "Cajon Drum Box|Percussion Pro|3499|4499|14"}),
            new CatSeed("Office Supplies", "stationery and office essentials",
                    new String[]{"Quantity", "Size", "Paper Weight", "Ink Color", "Type"},
                    new String[][]{{"1", "10", "20"}, {"A4", "A5", "Legal"}, {"70 GSM", "80 GSM"},
                            {"Blue", "Black", "Red"}, {"Pen", "Paper", "Stapler"}},
                    new String[]{
                            "HP 680 Original Ink Cartridge|HP|1299|1499|45",
                            "Pilot Hi-Tecpoint Pen 20 Pack|Pilot|299|399|120",
                            "A4 Copier Paper Ream 500 Sheets|JK Copier|315|365|200",
                            "3M Sticky Notes 76x76 3 Pack|3M|199|249|85",
                            "Heavy Duty Stapler with Pins|Stanley|349|449|60"}),
            new CatSeed("Lighting & Electricals", "lights, fans and electrical accessories",
                    new String[]{"Wattage", "Voltage", "Lumen", "Warranty", "Type"},
                    new String[][]{{"9 W", "12 W", "20 W"}, {"220-240 V"}, {"800", "1100", "1600"},
                            {"1 year", "2 years"}, {"Bulb", "Panel", "Fan"}},
                    new String[]{
                            "Philips LED Bulb 9W Cool White|Philips|99|129|180",
                            "Wipro Ceiling Fan 1200mm|Wipro|1899|2299|35",
                            "Bajaj Room Heater 2000W|Bajaj|2199|2699|25",
                            "Crompton LED Panel Light 18W|Crompton|899|1099|50",
                            "Havells Extension Board 5 Socket|Havells|449|549|70"}),
            new CatSeed("Footwear", "shoes, sneakers and formal footwear",
                    new String[]{"Size", "Upper Material", "Sole", "Closure", "Occasion"},
                    new String[][]{{"UK 6", "UK 8", "UK 10"}, {"Mesh", "Leather", "Suede"},
                            {"Rubber", "Phylon", "Crepe"}, {"Lace-up", "Slip-on", "Velcro"}, {"Casual", "Sports", "Formal"}},
                    new String[]{
                            "Nike Air Max Sneakers|Nike|6995|7995|20",
                            "Bata Formal Leather Shoes|Bata|1999|2499|40",
                            "Crocs Classic Clog|Crocs|3499|3999|30",
                            "Woodland Trekking Boots|Woodland|3999|4999|18",
                            "Sparx Running Shoes|Sparx|1499|1999|55"}),
            new CatSeed("Bags & Backpacks", "backpacks, handbags and luggage bags",
                    new String[]{"Capacity", "Material", "Compartments", "Laptop Sleeve", "Warranty"},
                    new String[][]{{"15 L", "25 L", "35 L"}, {"Polyester", "Canvas", "PU leather"},
                            {"2", "3", "5"}, {"Yes", "No"}, {"1 year", "Lifetime"}},
                    new String[]{
                            "American Tourister Laptop Backpack|American Tourister|2499|2999|40",
                            "Wildcraft Laptop Bag 15.6 inch|Wildcraft|1899|2299|35",
                            "Skybags Handbag Medium|Skybags|1299|1599|50",
                            "Puma Gym Duffel Bag|Puma|1999|2499|25",
                            "Lavie Women Sling Bag|Lavie|899|1199|60"}),
            new CatSeed("Health & Wellness", "health supplements and wellness products",
                    new String[]{"Quantity", "Dosage", "Key Ingredient", "Certification", "Type"},
                    new String[][]{{"60 tablets", "100 tablets", "500 g"}, {"1 tablet daily", "2 tablets daily"},
                            {"Ashwagandha", "Protein", "Vitamin D"}, {"FSSAI", "GMP"}, {"Supplement", "Device", "Sanitizer"}},
                    new String[]{
                            "Himalaya Ashwagandha Tablets 60|Himalaya|299|349|90",
                            "HealthKart Whey Protein 1kg|HealthKart|2999|3499|35",
                            "Dr. Morepen GlucoOne BG-03 Glucometer|Dr. Morepen|999|1299|45",
                            "Dettol Hand Sanitizer 200ml|Dettol|99|129|150",
                            "Patanjali Giloy Juice 1L|Patanjali|110|130|80"}),
            new CatSeed("Home Improvement & Decor", "paints, tools and decor essentials",
                    new String[]{"Size", "Coverage", "Material", "Finish", "Brand"},
                    new String[][]{{"500 ml", "1 L", "4 L"}, {"100 sq ft/L", "150 sq ft/L"},
                            {"Acrylic", "Enamel", "Steel"}, {"Matte", "Gloss", "Satin"}, {"Berger", "Nippon"}},
                    new String[]{
                            "Berger Interior Paint 1L|Berger|1499|1799|30",
                            "Fevicol SR Wood Adhesive 200g|Pidilite|135|165|120",
                            "Anchor Screwdriver Set 6pc|Anchor|499|599|45",
                            "Stanley Measuring Tape 5m|Stanley|299|399|70",
                            "Nippon Paint Roller Kit|Nippon Paint|449|549|40"}),
    };

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) {
            log.info("Sample product seeding is disabled (app.data-seed.products.enabled=false)");
            return;
        }

        Map<String, Category> categoriesByName = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(c -> c.getName().toLowerCase(), Function.identity(), (a, b) -> a));

        int inserted = 0;
        int skipped = 0;
        int categoriesCreated = 0;

        for (int ci = 0; ci < CATALOG.length; ci++) {
            CatSeed seed = CATALOG[ci];
            Category category = categoriesByName.get(seed.name().toLowerCase());
            if (category == null) {
                category = createCategory(seed.name(), categoryRepository.count());
                categoriesByName.put(seed.name().toLowerCase(), category);
                categoriesCreated++;
            }

            String catSkuPrefix = "SEED-" + SlugUtil.toSlug(seed.name()).toUpperCase().replace('-', '_');
            for (int i = 0; i < seed.products().length; i++) {
                Product product = buildProduct(seed, category, i, ci, catSkuPrefix);
                if (productRepository.existsBySku(product.getSku())) {
                    skipped++;
                    continue;
                }
                productRepository.save(product);
                inserted++;
            }
        }

        log.info("Sample product seeding complete: {} products inserted, {} skipped (SKU exists), {} categories created",
                inserted, skipped, categoriesCreated);
    }

    private Category createCategory(String name, long sortOrder) {
        String baseSlug = SlugUtil.toSlug(name);
        String slug = baseSlug;
        int n = 1;
        while (categoryRepository.existsBySlug(slug)) {
            slug = baseSlug + "-" + (++n);
        }
        Category category = Category.builder()
                .name(name)
                .slug(slug)
                .description("Sample category: " + name)
                .status("ACTIVE")
                .sortOrder((int) sortOrder + 1)
                .build();
        return categoryRepository.save(category);
    }

    private Product buildProduct(CatSeed seed, Category category, int index, int catIndex, String skuPrefix) {
        String[] parts = seed.products()[index].split("\\|");
        String name = parts[0];
        String brand = parts[1];
        BigDecimal price = new BigDecimal(parts[2]);
        BigDecimal mrp = new BigDecimal(parts[3]);
        int stock = Integer.parseInt(parts[4]);

        String sku = skuPrefix + "-" + String.format("%02d", index + 1);
        String slugBase = SlugUtil.toSlug(name);
        String slug = slugBase + "-" + sku.toLowerCase();
        int n = 1;
        while (productRepository.existsBySlug(slug)) {
            slug = slugBase + "-" + sku.toLowerCase() + "-" + (++n);
        }

        boolean featured = (catIndex % 3 == 0 && index == 0) || (catIndex % 5 == 0 && index == 2);
        boolean inactive = (catIndex * 5 + index) % 23 == 0;
        int deterministicStock = 10 + Math.floorMod(sku.hashCode(), 141);

        Map<String, String> specs = new HashMap<>();
        for (int k = 0; k < seed.specKeys().length; k++) {
            String[] options = seed.specOptions()[k];
            specs.put(seed.specKeys()[k], options[index % options.length]);
        }

        String description = "Shop " + name + " by " + brand + ". " + seed.phrase()
                + " – authentic product with manufacturer warranty and easy returns.";

        return Product.builder()
                .name(name)
                .slug(slug)
                .description(description)
                .sku(sku)
                .category(category)
                .brand(brand)
                .price(price)
                .originalPrice(mrp.compareTo(price) > 0 ? mrp : null)
                .stockQuantity(stock > 0 ? stock : deterministicStock)
                .images(List.of(
                        "https://picsum.photos/seed/" + sku + "/600",
                        "https://picsum.photos/seed/" + sku + "b/600"))
                .specifications(specs)
                .status(inactive ? "INACTIVE" : "ACTIVE")
                .featured(featured)
                .trending(featured)
                .bestSeller(index == 0)
                .latest(true)
                .rating(BigDecimal.valueOf(3.8 + (index % 5) * 0.2).setScale(2))
                .reviewCount(40 + Math.floorMod(index * 137 + catIndex * 61, 2500))
                .build();
    }
}
