package com.finsche.app.data.local

object DefaultCategories {
    val all: List<CategoryEntity> = listOf(
        // Expense parent categories & subcategories
        CategoryEntity("cat_exp_food", null, null, "Food", "EXPENSE", "restaurant", "#DC4C4C", true, 1),
        CategoryEntity("cat_exp_food_mess", null, "cat_exp_food", "Mess", "EXPENSE", "restaurant", "#DC4C4C", true, 11),
        CategoryEntity("cat_exp_food_bev", null, "cat_exp_food", "Beverages", "EXPENSE", "local_cafe", "#F59E0B", true, 12),
        CategoryEntity("cat_exp_food_groc", null, "cat_exp_food", "Groceries", "EXPENSE", "shopping_cart", "#10B981", true, 13),

        CategoryEntity("cat_exp_vehicle", null, null, "Vehicle", "EXPENSE", "directions_car", "#5585C1", true, 2),
        CategoryEntity("cat_exp_vehicle_petrol", null, "cat_exp_vehicle", "Petrol", "EXPENSE", "local_gas_station", "#5585C1", true, 21),
        CategoryEntity("cat_exp_vehicle_maint", null, "cat_exp_vehicle", "Maintenance", "EXPENSE", "build", "#5585C1", true, 22),
        CategoryEntity("cat_exp_vehicle_ins", null, "cat_exp_vehicle", "Insurance", "EXPENSE", "verified_user", "#5585C1", true, 23),
        CategoryEntity("cat_exp_vehicle_other", null, "cat_exp_vehicle", "Other", "EXPENSE", "more_horiz", "#5585C1", true, 24),

        CategoryEntity("cat_exp_bills", null, null, "Bills", "EXPENSE", "receipt_long", "#F59E0B", true, 3),
        CategoryEntity("cat_exp_bills_mobile", null, "cat_exp_bills", "Mobile", "EXPENSE", "phone_android", "#6366F1", true, 31),
        CategoryEntity("cat_exp_bills_home", null, "cat_exp_bills", "Home Bills", "EXPENSE", "home", "#25245F", true, 32),
        CategoryEntity("cat_exp_bills_elec", null, "cat_exp_bills", "Electricity", "EXPENSE", "bolt", "#F59E0B", true, 33),
        CategoryEntity("cat_exp_bills_water", null, "cat_exp_bills", "Water", "EXPENSE", "water_drop", "#06B6D4", true, 34),
        CategoryEntity("cat_exp_bills_gas", null, "cat_exp_bills", "Gas", "EXPENSE", "local_fire_department", "#F97316", true, 35),
        CategoryEntity("cat_exp_bills_ins", null, "cat_exp_bills", "Insurance", "EXPENSE", "verified_user", "#5585C1", true, 36),
        CategoryEntity("cat_exp_bills_other", null, "cat_exp_bills", "Other Utilities", "EXPENSE", "receipt_long", "#64748B", true, 37),

        CategoryEntity("cat_exp_shop", null, null, "Shopping", "EXPENSE", "shopping_bag", "#F97316", true, 4),
        CategoryEntity("cat_exp_shop_clothes", null, "cat_exp_shop", "Clothes", "EXPENSE", "checkroom", "#EC4899", true, 41),
        CategoryEntity("cat_exp_shop_elec", null, "cat_exp_shop", "Electronics", "EXPENSE", "devices", "#3B82F6", true, 42),

        CategoryEntity("cat_exp_transport", null, null, "Transport", "EXPENSE", "directions_bus", "#06B6D4", true, 5),
        CategoryEntity("cat_exp_tr_flight", null, "cat_exp_transport", "Flight", "EXPENSE", "flight", "#06B6D4", true, 51),
        CategoryEntity("cat_exp_tr_train", null, "cat_exp_transport", "Train", "EXPENSE", "train", "#25245F", true, 52),
        CategoryEntity("cat_exp_tr_bus", null, "cat_exp_transport", "Bus", "EXPENSE", "directions_bus", "#5585C1", true, 53),
        CategoryEntity("cat_exp_tr_hotel", null, "cat_exp_transport", "Hotel", "EXPENSE", "hotel", "#F59E0B", true, 54),

        CategoryEntity("cat_exp_ent", null, null, "Entertainment", "EXPENSE", "movie", "#7C3AED", true, 6),
        CategoryEntity("cat_exp_ent_movies", null, "cat_exp_ent", "Movies", "EXPENSE", "movie", "#7C3AED", true, 61),
        CategoryEntity("cat_exp_ent_subs", null, "cat_exp_ent", "Subscriptions", "EXPENSE", "subscriptions", "#6366F1", true, 62),
        CategoryEntity("cat_exp_ent_events", null, "cat_exp_ent", "Events", "EXPENSE", "celebration", "#EC4899", true, 63),

        CategoryEntity("cat_exp_health", null, null, "Health", "EXPENSE", "medical_services", "#50BE9B", true, 7),
        CategoryEntity("cat_exp_comm", null, null, "Communication", "EXPENSE", "phone_android", "#6366F1", true, 8),
        CategoryEntity("cat_exp_house", null, null, "House", "EXPENSE", "home", "#25245F", true, 9),
        CategoryEntity("cat_exp_house_rent", null, "cat_exp_house", "Rent", "EXPENSE", "home", "#25245F", true, 91),
        CategoryEntity("cat_exp_clothes", null, null, "Clothes", "EXPENSE", "checkroom", "#EC4899", true, 10),
        CategoryEntity("cat_exp_edu", null, null, "Education", "EXPENSE", "school", "#3B82F6", true, 11),

        CategoryEntity("cat_exp_others", null, null, "Others", "EXPENSE", "category", "#64748B", true, 12),
        CategoryEntity("cat_exp_oth_park", null, "cat_exp_others", "Parking", "EXPENSE", "local_parking", "#64748B", true, 121),
        CategoryEntity("cat_exp_oth_gift", null, "cat_exp_others", "Gifts", "EXPENSE", "card_giftcard", "#EC4899", true, 122),
        CategoryEntity("cat_exp_oth_don", null, "cat_exp_others", "Donations", "EXPENSE", "volunteer_activism", "#10B981", true, 123),
        CategoryEntity("cat_exp_oth_fees", null, "cat_exp_others", "Fees", "EXPENSE", "account_balance", "#F59E0B", true, 124),

        // Income categories
        CategoryEntity("cat_inc_salary", null, null, "Salary", "INCOME", "work", "#50BE9B", true, 1),
        CategoryEntity("cat_inc_freelance", null, null, "Freelance", "INCOME", "laptop_mac", "#2FA07C", true, 2),
        CategoryEntity("cat_inc_business", null, null, "Business", "INCOME", "storefront", "#5585C1", true, 3),
        CategoryEntity("cat_inc_gift", null, null, "Gift", "INCOME", "card_giftcard", "#7C3AED", true, 4),
        CategoryEntity("cat_inc_refund", null, null, "Refund", "INCOME", "replay", "#06B6D4", true, 5),
        CategoryEntity("cat_inc_other", null, null, "Other", "INCOME", "add_circle", "#64748B", true, 6),

        // Saving categories
        CategoryEntity("cat_sav_sip", null, null, "SIP", "SAVING", "trending_up", "#50BE9B", true, 1),
        CategoryEntity("cat_sav_apy", null, null, "Atal Pension Yojana", "SAVING", "account_balance", "#25245F", true, 2),
        CategoryEntity("cat_sav_fd", null, null, "Fixed Deposit", "SAVING", "lock", "#5585C1", true, 3),
        CategoryEntity("cat_sav_chitty", null, null, "Chitty", "SAVING", "savings", "#7C3AED", true, 4),
        CategoryEntity("cat_sav_other", null, null, "Other", "SAVING", "star", "#64748B", true, 5),

        // Group expense categories
        CategoryEntity("cat_grp_local", null, null, "Local Travel", "GROUP", "directions_car", "#5585C1", true, 1),
        CategoryEntity("cat_grp_food", null, null, "Food", "GROUP", "restaurant", "#DC4C4C", true, 2),
        CategoryEntity("cat_grp_ent", null, null, "Entertainment", "GROUP", "movie", "#7C3AED", true, 3),
        CategoryEntity("cat_grp_stay", null, null, "Stay", "GROUP", "hotel", "#F59E0B", true, 4),
        CategoryEntity("cat_grp_train", null, null, "Train", "GROUP", "train", "#25245F", true, 5),
        CategoryEntity("cat_grp_flight", null, null, "Flight", "GROUP", "flight", "#06B6D4", true, 6),
        CategoryEntity("cat_grp_other", null, null, "Other", "GROUP", "category", "#64748B", true, 7)
    )
}
