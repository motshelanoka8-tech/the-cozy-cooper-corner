package com.example.model

import com.example.R

object DemoMenuCatalog {

    val defaultCategories: List<MenuCategory> = listOf(
        MenuCategory("cat_chicken_meals", "Chicken Meals", "Flame-grilled & crispy South African classics", 1, true),
        MenuCategory("cat_burgers", "Burgers", "Toasted brioche & buttermilk crunch", 2, true),
        MenuCategory("cat_wings", "Wings", "Sticky glazed, smoky & peri-peri basted", 3, true),
        MenuCategory("cat_chips_sides", "Chips and Sides", "Hand-cut slap chips, slaw & warm rolls", 4, true),
        MenuCategory("cat_family_meals", "Family Meals", "Generous boxes made to share", 5, true),
        MenuCategory("cat_combos", "Combos", "Complete meals with sides & chilled drinks", 6, true),
        MenuCategory("cat_drinks", "Drinks", "Refreshing iced teas, spritzers & sodas", 7, true),
        MenuCategory("cat_specials", "Specials", "Limited-time Cozy Coop house deals", 8, true)
    )

    private val mealSizes = listOf(
        ProductSize("size_reg", "Regular", 0),
        ProductSize("size_large", "Large (+Extra Piece)", 3200),
        ProductSize("size_feast", "Mega Plate (+Chips & Roll)", 5500)
    )

    private val burgerSizes = listOf(
        ProductSize("size_single", "Single Fillet", 0),
        ProductSize("size_double", "Double Stack", 3600)
    )

    private val wingSizes = listOf(
        ProductSize("size_6pc", "6 Pieces", 0),
        ProductSize("size_12pc", "12 Pieces", 5800),
        ProductSize("size_18pc", "18 Pieces Party Bowl", 10800)
    )

    private val sideSizes = listOf(
        ProductSize("size_std", "Standard", 0),
        ProductSize("size_share", "Sharing Size", 2400)
    )

    private val drinkSizes = listOf(
        ProductSize("size_330", "330ml Chilled", 0),
        ProductSize("size_500", "500ml Tall", 1200)
    )

    private val singleSize = listOf(
        ProductSize("size_std", "Standard Box", 0)
    )

    private val savoryExtras = listOf(
        ProductExtra("ext_peri", "Extra Mild Peri-Peri Basting", 1200),
        ProductExtra("ext_hot_peri", "Flaming Peri-Peri Dip", 1400),
        ProductExtra("ext_cheese", "Melted Aged Cheddar", 1800),
        ProductExtra("ext_roll", "Warm Garlic Butter Roll", 1500),
        ProductExtra("ext_slaw", "Creamy Coop Coleslaw Cup", 2000)
    )

    private val wingExtras = listOf(
        ProductExtra("ext_garlic_dip", "Creamy Herb & Garlic Dip", 1500),
        ProductExtra("ext_hot_peri", "Flaming Peri-Peri Dip", 1400),
        ProductExtra("ext_sesame", "Extra Honey-Sesame Glaze", 1200),
        ProductExtra("ext_chips_side", "Small Hand-Cut Chips", 2600)
    )

    private val drinkExtras = listOf(
        ProductExtra("ext_lemon", "Fresh Lemon & Mint", 600),
        ProductExtra("ext_ice_cup", "Extra Ice Cup", 0)
    )

    val products: List<MenuProduct> = listOf(
        // Chicken Meals
        MenuProduct(
            id = "prod_quarter_peri",
            categoryId = "cat_chicken_meals",
            name = "Flame-Grilled Quarter Chicken",
            description = "Free-range quarter chicken marinated 24 hours in our signature South African peri-peri herb basting, served with warm garlic roll.",
            basePriceCents = 8900,
            imageRes = R.drawable.img_hero_feast,
            available = true,
            featured = true,
            popular = true,
            prepMinutes = 20,
            rating = 4.9,
            sizes = mealSizes,
            extras = savoryExtras
        ),
        MenuProduct(
            id = "prod_half_chicken",
            categoryId = "cat_chicken_meals",
            name = "Half Coop Roasted Chicken",
            description = "Tender flame-kissed half chicken brushed with lemon-herb or fiery peri-peri basting and crispy golden skin.",
            basePriceCents = 13900,
            imageRes = R.drawable.img_hero_feast,
            available = true,
            featured = false,
            popular = true,
            prepMinutes = 25,
            rating = 4.8,
            sizes = mealSizes,
            extras = savoryExtras
        ),
        MenuProduct(
            id = "prod_southern_3pc",
            categoryId = "cat_chicken_meals",
            name = "3-Piece Golden Crunch Box",
            description = "Buttermilk-brined chicken pieces fried to a shatteringly crisp golden crust with cozy house spice.",
            basePriceCents = 10900,
            imageRes = R.drawable.img_family_bucket,
            available = true,
            featured = false,
            popular = false,
            prepMinutes = 18,
            rating = 4.7,
            sizes = mealSizes,
            extras = savoryExtras
        ),

        // Burgers
        MenuProduct(
            id = "prod_crunch_burger",
            categoryId = "cat_burgers",
            name = "The Cozy Crunch Fillet Burger",
            description = "Crispy buttermilk chicken breast, melted cheddar, crisp lettuce, vine tomato, and smoky peri-mayo on toasted brioche.",
            basePriceCents = 9800,
            imageRes = R.drawable.img_chicken_burger,
            available = true,
            featured = true,
            popular = true,
            prepMinutes = 16,
            rating = 4.9,
            sizes = burgerSizes,
            extras = savoryExtras
        ),
        MenuProduct(
            id = "prod_flame_burger",
            categoryId = "cat_burgers",
            name = "Rosebank Flame-Grilled Burger",
            description = "Char-grilled peri-peri chicken fillet topped with caramelized onions, creamy avo-herb drizzle, and pickled jalapeños.",
            basePriceCents = 10500,
            imageRes = R.drawable.img_chicken_burger,
            available = true,
            featured = false,
            popular = true,
            prepMinutes = 18,
            rating = 4.8,
            sizes = burgerSizes,
            extras = savoryExtras
        ),

        // Wings
        MenuProduct(
            id = "prod_honey_peri_wings",
            categoryId = "cat_wings",
            name = "Sticky Honey-Peri Wings",
            description = "Crispy chicken wings tossed in warm wildflower honey, toasted sesame, chives, and gentle peri-peri heat.",
            basePriceCents = 8600,
            imageRes = R.drawable.img_crispy_wings,
            available = true,
            featured = true,
            popular = true,
            prepMinutes = 18,
            rating = 4.9,
            sizes = wingSizes,
            extras = wingExtras
        ),
        MenuProduct(
            id = "prod_firecracker_wings",
            categoryId = "cat_wings",
            name = "Smoky Braai & Garlic Wings",
            description = "Double-cooked wings glazed in smoky braai spice, roasted garlic butter, and creamy herb dip on the side.",
            basePriceCents = 8800,
            imageRes = R.drawable.img_crispy_wings,
            available = true,
            featured = false,
            popular = false,
            prepMinutes = 18,
            rating = 4.7,
            sizes = wingSizes,
            extras = wingExtras
        ),

        // Chips and Sides
        MenuProduct(
            id = "prod_slap_chips",
            categoryId = "cat_chips_sides",
            name = "Hand-Cut Peri Slap Chips",
            description = "Golden twice-cooked South African style potato chips dusted with our cozy paprika-peri salt.",
            basePriceCents = 3900,
            imageRes = R.drawable.img_hero_feast,
            available = true,
            featured = false,
            popular = true,
            prepMinutes = 12,
            rating = 4.8,
            sizes = sideSizes,
            extras = listOf(savoryExtras[0], savoryExtras[1], savoryExtras[2])
        ),
        MenuProduct(
            id = "prod_coleslaw_mac",
            categoryId = "cat_chips_sides",
            name = "Cozy Creamy Coleslaw & Roll",
            description = "Crisp shredded cabbage and carrot in tangy buttermilk dressing paired with a warm buttered Portuguese roll.",
            basePriceCents = 3400,
            imageRes = R.drawable.img_family_bucket,
            available = true,
            featured = false,
            popular = false,
            prepMinutes = 8,
            rating = 4.6,
            sizes = sideSizes,
            extras = listOf(savoryExtras[3])
        ),

        // Family Meals
        MenuProduct(
            id = "prod_sunday_family_box",
            categoryId = "cat_family_meals",
            name = "The Cozy Family Feast (8-Piece)",
            description = "8 mixed crispy & flame-grilled chicken pieces, 2 large slap chips, 4 warm garlic rolls, large coleslaw, and 2 chilled sodas.",
            basePriceCents = 36500,
            imageRes = R.drawable.img_family_bucket,
            available = true,
            featured = true,
            popular = true,
            specialOfferTag = "FREE DELIVERY ELIGIBLE",
            prepMinutes = 30,
            rating = 4.9,
            sizes = singleSize,
            extras = savoryExtras
        ),
        MenuProduct(
            id = "prod_braai_platter",
            categoryId = "cat_family_meals",
            name = "Coop Weekend Sharing Platter",
            description = "Full flame-grilled chicken cut into 8, 12 sticky honey-peri wings, mega chips, and 3 signature sauces.",
            basePriceCents = 41500,
            imageRes = R.drawable.img_hero_feast,
            available = true,
            featured = false,
            popular = false,
            specialOfferTag = "FAMILY FAVOURITE",
            prepMinutes = 32,
            rating = 4.9,
            sizes = singleSize,
            extras = savoryExtras
        ),

        // Combos
        MenuProduct(
            id = "prod_burger_combo",
            categoryId = "cat_combos",
            name = "Crunch Burger & Chips Combo",
            description = "Our signature Cozy Crunch Fillet Burger paired with regular hand-cut peri chips and a chilled 330ml drink.",
            basePriceCents = 13500,
            imageRes = R.drawable.img_chicken_burger,
            available = true,
            featured = false,
            popular = true,
            prepMinutes = 18,
            rating = 4.8,
            sizes = burgerSizes,
            extras = savoryExtras
        ),
        MenuProduct(
            id = "prod_quarter_combo",
            categoryId = "cat_combos",
            name = "Quarter Chicken Cozy Combo",
            description = "Flame-grilled quarter chicken, regular slap chips, warm garlic roll, and chilled Rooibos iced tea.",
            basePriceCents = 12800,
            imageRes = R.drawable.img_hero_feast,
            available = true,
            featured = false,
            popular = false,
            prepMinutes = 20,
            rating = 4.8,
            sizes = mealSizes,
            extras = savoryExtras
        ),

        // Drinks
        MenuProduct(
            id = "prod_rooibos_tea",
            categoryId = "cat_drinks",
            name = "Chilled Peach Rooibos Iced Tea",
            description = "Brewed Western Cape rooibos tea infused with ripe white peach and sparkling citrus.",
            basePriceCents = 2900,
            imageRes = R.drawable.img_family_bucket,
            available = true,
            featured = false,
            popular = true,
            prepMinutes = 5,
            rating = 4.7,
            sizes = drinkSizes,
            extras = drinkExtras
        ),
        MenuProduct(
            id = "prod_ginger_spritz",
            categoryId = "cat_drinks",
            name = "Golden Ginger & Lemon Spritz",
            description = "Zesty house-pressed ginger beer with sparkling lemon over crushed ice.",
            basePriceCents = 3200,
            imageRes = R.drawable.img_family_bucket,
            available = true,
            featured = false,
            popular = false,
            prepMinutes = 5,
            rating = 4.7,
            sizes = drinkSizes,
            extras = drinkExtras
        ),

        // Specials
        MenuProduct(
            id = "prod_midweek_wing_deal",
            categoryId = "cat_specials",
            name = "Coop Golden Hour Platter Special",
            description = "Half flame-grilled chicken, 6 sticky honey-peri wings, hand-cut chips, and garlic dip at our house special price.",
            basePriceCents = 19900,
            imageRes = R.drawable.img_hero_feast,
            available = true,
            featured = true,
            popular = true,
            specialOfferTag = "SAVE R45",
            prepMinutes = 24,
            rating = 5.0,
            sizes = singleSize,
            extras = savoryExtras
        ),
        MenuProduct(
            id = "prod_chef_truffle_wing_special",
            categoryId = "cat_specials",
            name = "Chef's Crispy Peri Tenders Box",
            description = "Limited batch buttermilk tenders with smoky dip & slaw. Sold out for tonight's service.",
            basePriceCents = 9400,
            imageRes = R.drawable.img_crispy_wings,
            available = false,
            featured = false,
            popular = false,
            specialOfferTag = "SOLD OUT TODAY",
            prepMinutes = 15,
            rating = 4.8,
            sizes = singleSize,
            extras = savoryExtras
        )
    )

    fun findProduct(productId: String): MenuProduct? = products.firstOrNull { it.id == productId }
}

object OrderPricingEngine {
    const val DELIVERY_FEE_CENTS = 3500 // R35.00 standard local delivery
    const val FREE_DELIVERY_THRESHOLD_CENTS = 35000 // Free delivery from R350.00

    fun calculateItemUnitCents(
        productId: String,
        sizeId: String,
        extraIds: List<String>
    ): Int {
        val product = DemoMenuCatalog.findProduct(productId) ?: return 0
        val sizeDelta = product.sizes.firstOrNull { it.id == sizeId }?.priceDeltaCents ?: 0
        val extrasTotal = extraIds.distinct().sumOf { extraId ->
            product.extras.firstOrNull { it.id == extraId }?.priceCents ?: 0
        }
        return (product.basePriceCents + sizeDelta + extrasTotal).coerceAtLeast(0)
    }

    fun calculateQuote(
        items: List<CartItem>,
        fulfillmentType: FulfillmentType
    ): OrderPricingQuote {
        val authoritativeSubtotal = items.sumOf { cartItem ->
            val unitCents = calculateItemUnitCents(
                productId = cartItem.product.id,
                sizeId = cartItem.selectedSize.id,
                extraIds = cartItem.selectedExtras.map { it.id }
            )
            unitCents * cartItem.quantity.coerceAtLeast(1)
        }
        val deliveryFee = when {
            authoritativeSubtotal <= 0 -> 0
            fulfillmentType == FulfillmentType.COLLECTION -> 0
            authoritativeSubtotal >= FREE_DELIVERY_THRESHOLD_CENTS -> 0
            else -> DELIVERY_FEE_CENTS
        }
        return OrderPricingQuote(
            subtotalCents = authoritativeSubtotal,
            deliveryFeeCents = deliveryFee,
            totalCents = authoritativeSubtotal + deliveryFee,
            freeDeliveryThresholdCents = FREE_DELIVERY_THRESHOLD_CENTS
        )
    }
}
