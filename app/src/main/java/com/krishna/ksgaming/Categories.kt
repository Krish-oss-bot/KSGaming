package com.krishna.ksgaming

object Categories {

    data class Category(
        val id: String,
        val titleRes: Int,
        val truthsRes: Int,
        val daresRes: Int,
        val iconRes: Int,
        val cardBgRes: Int,
        val bottleLightRes: Int,
        val bottleDarkRes: Int,
        val isAdult: Boolean = false,
    )

    val all: List<Category> = listOf(
        Category(
            id = "friends",
            titleRes = R.string.cat_friends,
            truthsRes = R.array.truths_friends,
            daresRes = R.array.dares_friends,
            iconRes = R.drawable.ic_cat_friends,
            cardBgRes = R.drawable.cat_card_friends,
            bottleLightRes = R.color.cat_friends_light,
            bottleDarkRes = R.color.cat_friends_dark,
        ),
        Category(
            id = "couples",
            titleRes = R.string.cat_couples,
            truthsRes = R.array.truths_couples,
            daresRes = R.array.dares_couples,
            iconRes = R.drawable.ic_cat_couples,
            cardBgRes = R.drawable.cat_card_couples,
            bottleLightRes = R.color.cat_couples_light,
            bottleDarkRes = R.color.cat_couples_dark,
        ),
        Category(
            id = "family",
            titleRes = R.string.cat_family,
            truthsRes = R.array.truths_family,
            daresRes = R.array.dares_family,
            iconRes = R.drawable.ic_cat_family,
            cardBgRes = R.drawable.cat_card_family,
            bottleLightRes = R.color.cat_family_light,
            bottleDarkRes = R.color.cat_family_dark,
        ),
        Category(
            id = "kids",
            titleRes = R.string.cat_kids,
            truthsRes = R.array.truths_kids,
            daresRes = R.array.dares_kids,
            iconRes = R.drawable.ic_cat_kids,
            cardBgRes = R.drawable.cat_card_kids,
            bottleLightRes = R.color.cat_kids_light,
            bottleDarkRes = R.color.cat_kids_dark,
        ),
        Category(
            id = "strangers",
            titleRes = R.string.cat_strangers,
            truthsRes = R.array.truths_strangers,
            daresRes = R.array.dares_strangers,
            iconRes = R.drawable.ic_cat_strangers,
            cardBgRes = R.drawable.cat_card_strangers,
            bottleLightRes = R.color.cat_strangers_light,
            bottleDarkRes = R.color.cat_strangers_dark,
        ),
        Category(
            id = "party",
            titleRes = R.string.cat_party,
            truthsRes = R.array.truths_party,
            daresRes = R.array.dares_party,
            iconRes = R.drawable.ic_cat_party,
            cardBgRes = R.drawable.cat_card_party,
            bottleLightRes = R.color.cat_party_light,
            bottleDarkRes = R.color.cat_party_dark,
        ),
        Category(
            id = "adult",
            titleRes = R.string.cat_adult,
            truthsRes = R.array.truths_adult,
            daresRes = R.array.dares_adult,
            iconRes = R.drawable.ic_cat_adult,
            cardBgRes = R.drawable.cat_card_adult,
            bottleLightRes = R.color.cat_adult_light,
            bottleDarkRes = R.color.cat_adult_dark,
            isAdult = true,
        ),
    )

    fun byId(id: String?): Category =
        all.firstOrNull { it.id == id } ?: all.first()
}
