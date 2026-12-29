package com.finsche.app.data.local

object DefaultCategories {
    val all: List<CategoryEntity> = listOf(
        // 1. Food (exact ordering: 1. Beverages, 2. Mess, 3. Groceries, 4. Outside food)
        CategoryEntity("cat_exp_food", null, null, "Food", "EXPENSE", "restaurant", "#EF4444", true, 1),
        CategoryEntity("cat_exp_food_bev", null, "cat_exp_food", "Beverages", "EXPENSE", "local_cafe", "#F59E0B", true, 11),
        CategoryEntity("cat_exp_food_mess", null, "cat_exp_food", "Mess", "EXPENSE", "restaurant", "#EF4444", true, 12),
        CategoryEntity("cat_exp_food_groc", null, "cat_exp_food", "Groceries", "EXPENSE", "shopping_cart", "#10B981", true, 13),
        CategoryEntity("cat_exp_food_outside", null, "cat_exp_food", "Outside food", "EXPENSE", "fastfood", "#F97316", true, 14),

        // 2. Vehicle
        CategoryEntity("cat_exp_vehicle", null, null, "Vehicle", "EXPENSE", "directions_car", "#5585C1", true, 2),
        CategoryEntity("cat_exp_vehicle_petrol", null, "cat_exp_vehicle", "Petrol", "EXPENSE", "local_gas_station", "#5585C1", true, 21),
        CategoryEntity("cat_exp_vehicle_maint", null, "cat_exp_vehicle", "Maintenance", "EXPENSE", "build", "#3B82F6", true, 22),
        CategoryEntity("cat_exp_vehicle_other", null, "cat_exp_vehicle", "Other", "EXPENSE", "more_horiz", "#64748B", true, 23),

        // 3. Personal
        CategoryEntity("cat_exp_personal", null, null, "Personal", "EXPENSE", "person", "#EC4899", true, 3),
        CategoryEntity("cat_exp_personal_hair", null, "cat_exp_personal", "Haircut", "EXPENSE", "content_cut", "#EC4899", true, 31),
        CategoryEntity("cat_exp_personal_groom", null, "cat_exp_personal", "Personal Grooming", "EXPENSE", "spa", "#7B5CF6", true, 32),
        CategoryEntity("cat_exp_personal_care", null, "cat_exp_personal", "Personal Care Items", "EXPENSE", "auto_awesome", "#42C59B", true, 33),

        // 4. House
        CategoryEntity("cat_exp_house", null, null, "House", "EXPENSE", "home", "#6366F1", true, 4),
        CategoryEntity("cat_exp_house_rent", null, "cat_exp_house", "House Rent", "EXPENSE", "home", "#6366F1", true, 41),
        CategoryEntity("cat_exp_house_family", null, "cat_exp_house", "Sent to Family", "EXPENSE", "family_restroom", "#42C59B", true, 42),
        CategoryEntity("cat_exp_house_maint", null, "cat_exp_house", "House Maintenance", "EXPENSE", "cleaning_services", "#5585C1", true, 43),
        CategoryEntity("cat_exp_house_items", null, "cat_exp_house", "Household Items", "EXPENSE", "inventory_2", "#F59E0B", true, 44),

        // 5. Bills
        CategoryEntity("cat_exp_bills", null, null, "Bills", "EXPENSE", "receipt_long", "#F59E0B", true, 5),
        CategoryEntity("cat_exp_bills_mobile", null, "cat_exp_bills", "Mobile", "EXPENSE", "phone_android", "#6366F1", true, 51),
        CategoryEntity("cat_exp_bills_elec", null, "cat_exp_bills", "Electricity", "EXPENSE", "bolt", "#F59E0B", true, 52),
        CategoryEntity("cat_exp_bills_water", null, "cat_exp_bills", "Water", "EXPENSE", "water_drop", "#06B6D4", true, 53),
        CategoryEntity("cat_exp_bills_ins", null, "cat_exp_bills", "Insurance", "EXPENSE", "verified_user", "#5585C1", true, 54),
        CategoryEntity("cat_exp_bills_other", null, "cat_exp_bills", "Other Utilities", "EXPENSE", "receipt_long", "#64748B", true, 55),

        // 6. Shopping
        CategoryEntity("cat_exp_shop", null, null, "Shopping", "EXPENSE", "shopping_bag", "#F97316", true, 6),
        CategoryEntity("cat_exp_shop_clothes", null, "cat_exp_shop", "Clothes", "EXPENSE", "checkroom", "#EC4899", true, 61),
        CategoryEntity("cat_exp_shop_elec", null, "cat_exp_shop", "Electronics", "EXPENSE", "devices", "#3B82F6", true, 62),
        CategoryEntity("cat_exp_shop_acc", null, "cat_exp_shop", "Accessories", "EXPENSE", "watch", "#7B5CF6", true, 63),

        // 7. Transport
        CategoryEntity("cat_exp_transport", null, null, "Transport", "EXPENSE", "directions_bus", "#06B6D4", true, 7),
        CategoryEntity("cat_exp_tr_flight", null, "cat_exp_transport", "Flight", "EXPENSE", "flight", "#06B6D4", true, 71),
        CategoryEntity("cat_exp_tr_train", null, "cat_exp_transport", "Train", "EXPENSE", "train", "#6366F1", true, 72),
        CategoryEntity("cat_exp_tr_bus", null, "cat_exp_transport", "Bus", "EXPENSE", "directions_bus", "#5585C1", true, 73),
        CategoryEntity("cat_exp_tr_hotel", null, "cat_exp_transport", "Hotel", "EXPENSE", "hotel", "#F59E0B", true, 74),
        CategoryEntity("cat_exp_tr_taxi", null, "cat_exp_transport", "Taxi", "EXPENSE", "local_taxi", "#10B981", true, 75),

        // 8. Education
        CategoryEntity("cat_exp_edu", null, null, "Education", "EXPENSE", "school", "#3B82F6", true, 8),

        // 9. Others
        CategoryEntity("cat_exp_others", null, null, "Others", "EXPENSE", "category", "#64748B", true, 9),
        CategoryEntity("cat_exp_oth_park", null, "cat_exp_others", "Parking", "EXPENSE", "local_parking", "#64748B", true, 91),
        CategoryEntity("cat_exp_oth_gift", null, "cat_exp_others", "Gifting", "EXPENSE", "card_giftcard", "#EC4899", true, 92),
        CategoryEntity("cat_exp_oth_don", null, "cat_exp_others", "Donations", "EXPENSE", "volunteer_activism", "#10B981", true, 93),
        CategoryEntity("cat_exp_oth_fees", null, "cat_exp_others", "Fees", "EXPENSE", "account_balance", "#F59E0B", true, 94),

        // Income categories
        CategoryEntity("cat_inc_salary", null, null, "Salary", "INCOME", "work", "#42C59B", true, 1),
        CategoryEntity("cat_inc_freelance", null, null, "Freelance", "INCOME", "laptop_mac", "#10B981", true, 2),
        CategoryEntity("cat_inc_business", null, null, "Business", "INCOME", "storefront", "#5585C1", true, 3),
        CategoryEntity("cat_inc_gift", null, null, "Gift", "INCOME", "card_giftcard", "#7B5CF6", true, 4),
        CategoryEntity("cat_inc_refund", null, null, "Refund", "INCOME", "replay", "#06B6D4", true, 5),
        CategoryEntity("cat_inc_other", null, null, "Other", "INCOME", "more_horiz", "#64748B", true, 6),

        // Saving categories
        CategoryEntity("cat_sav_sip", null, null, "SIP", "SAVING", "trending_up", "#42C59B", true, 1),
        CategoryEntity("cat_sav_apy", null, null, "Atal Pension Yojana", "SAVING", "account_balance", "#6366F1", true, 2),
        CategoryEntity("cat_sav_fd", null, null, "Fixed Deposit", "SAVING", "lock", "#5585C1", true, 3),
        CategoryEntity("cat_sav_chitty", null, null, "Chitty", "SAVING", "savings", "#7B5CF6", true, 4),
        CategoryEntity("cat_sav_other", null, null, "Other", "SAVING", "star", "#64748B", true, 5),

        // Group expense categories
        CategoryEntity("cat_grp_local", null, null, "Local Travel", "GROUP", "directions_car", "#5585C1", true, 1),
        CategoryEntity("cat_grp_food", null, null, "Food", "GROUP", "restaurant", "#EF4444", true, 2),
        CategoryEntity("cat_grp_ent", null, null, "Entertainment", "GROUP", "movie", "#7B5CF6", true, 3),
        CategoryEntity("cat_grp_stay", null, null, "Stay", "GROUP", "hotel", "#F59E0B", true, 4),
        CategoryEntity("cat_grp_train", null, null, "Train", "GROUP", "train", "#6366F1", true, 5),
        CategoryEntity("cat_grp_flight", null, null, "Flight", "GROUP", "flight", "#06B6D4", true, 6),
        CategoryEntity("cat_grp_other", null, null, "Other", "GROUP", "category", "#64748B", true, 7)
    )
}
