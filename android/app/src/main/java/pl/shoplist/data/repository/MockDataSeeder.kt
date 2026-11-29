package pl.shoplist.data.repository

import pl.shoplist.core.TimeUtil
import pl.shoplist.data.local.entity.MemberEntity
import pl.shoplist.data.local.entity.ShoppingItemEntity
import pl.shoplist.data.local.entity.ShoppingListEntity
import pl.shoplist.domain.model.DEFAULT_SHOPPING_LIST_ID
import pl.shoplist.domain.model.DEFAULT_SHOPPING_LIST_NAME

object MockDataSeeder {
    private const val TOMEK_ID = "11111111-1111-4111-8111-111111111111"
    private const val ANIA_ID = "22222222-2222-4222-8222-222222222222"
    private const val TOMEK_DEVICE = "44444444-4444-4444-8444-444444444444"
    private const val ANIA_DEVICE = "33333333-3333-4333-8333-333333333333"

    const val LIST_DAILY_ID = DEFAULT_SHOPPING_LIST_ID
    const val LIST_WEEKEND_ID = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa2"
    const val LIST_PHARMACY_ID = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa3"

    fun members(): List<MemberEntity> = listOf(
        MemberEntity(id = TOMEK_ID, displayName = "Tomek", role = "admin"),
        MemberEntity(id = ANIA_ID, displayName = "Ania", role = "member")
    )

    fun lists(): List<ShoppingListEntity> {
        val now = TimeUtil.nowUtcIso()
        return listOf(
            ShoppingListEntity(
                id = LIST_DAILY_ID,
                name = DEFAULT_SHOPPING_LIST_NAME,
                sortOrder = 0,
                deleted = false,
                updatedAt = now,
                updatedByUserId = ANIA_ID,
                updatedByDeviceId = ANIA_DEVICE,
                version = 10L
            ),
            ShoppingListEntity(
                id = LIST_WEEKEND_ID,
                name = "Weekend i obiad",
                sortOrder = 1,
                deleted = false,
                updatedAt = now,
                updatedByUserId = TOMEK_ID,
                updatedByDeviceId = TOMEK_DEVICE,
                version = 11L
            ),
            ShoppingListEntity(
                id = LIST_PHARMACY_ID,
                name = "Apteka i drogeria",
                sortOrder = 2,
                deleted = false,
                updatedAt = now,
                updatedByUserId = ANIA_ID,
                updatedByDeviceId = ANIA_DEVICE,
                version = 12L
            )
        )
    }

    fun items(): List<ShoppingItemEntity> = listOf(
        ShoppingItemEntity(
            id = "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbb01",
            listId = LIST_DAILY_ID,
            name = "Mleko owsiane",
            quantity = "2 l",
            checked = false,
            updatedAt = "2026-11-28T15:30:00.000Z",
            updatedByUserId = ANIA_ID,
            updatedByDeviceId = ANIA_DEVICE,
            version = 13L
        ),
        ShoppingItemEntity(
            id = "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbb02",
            listId = LIST_DAILY_ID,
            name = "Chleb żytni na zakwasie",
            quantity = "1 bochenek",
            checked = false,
            updatedAt = "2026-11-28T15:29:00.000Z",
            updatedByUserId = TOMEK_ID,
            updatedByDeviceId = TOMEK_DEVICE,
            version = 14L
        ),
        ShoppingItemEntity(
            id = "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbb03",
            listId = LIST_DAILY_ID,
            name = "Masło ekstra",
            quantity = "200 g",
            checked = false,
            updatedAt = "2026-11-28T15:28:00.000Z",
            updatedByUserId = ANIA_ID,
            updatedByDeviceId = ANIA_DEVICE,
            version = 15L
        ),
        ShoppingItemEntity(
            id = "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbb04",
            listId = LIST_DAILY_ID,
            name = "Pomidory malinowe",
            quantity = "6 szt.",
            checked = false,
            updatedAt = "2026-11-28T15:27:00.000Z",
            updatedByUserId = TOMEK_ID,
            updatedByDeviceId = TOMEK_DEVICE,
            version = 16L
        ),
        ShoppingItemEntity(
            id = "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbb05",
            listId = LIST_DAILY_ID,
            name = "Kawa ziarnista",
            quantity = "1 kg",
            checked = true,
            updatedAt = "2026-11-28T15:20:00.000Z",
            updatedByUserId = TOMEK_ID,
            updatedByDeviceId = TOMEK_DEVICE,
            version = 17L
        ),
        ShoppingItemEntity(
            id = "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbb06",
            listId = LIST_DAILY_ID,
            name = "Jajka z wolnego wybiegu",
            quantity = "10 szt.",
            checked = true,
            updatedAt = "2026-11-28T15:18:00.000Z",
            updatedByUserId = ANIA_ID,
            updatedByDeviceId = ANIA_DEVICE,
            version = 18L
        ),
        ShoppingItemEntity(
            id = "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbb07",
            listId = LIST_WEEKEND_ID,
            name = "Dynia hokkaido",
            quantity = "1,5 kg",
            checked = false,
            updatedAt = "2026-11-28T14:40:00.000Z",
            updatedByUserId = ANIA_ID,
            updatedByDeviceId = ANIA_DEVICE,
            version = 19L
        ),
        ShoppingItemEntity(
            id = "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbb08",
            listId = LIST_WEEKEND_ID,
            name = "Mleko kokosowe",
            quantity = "2 puszki",
            checked = false,
            updatedAt = "2026-11-28T14:39:00.000Z",
            updatedByUserId = ANIA_ID,
            updatedByDeviceId = ANIA_DEVICE,
            version = 20L
        ),
        ShoppingItemEntity(
            id = "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbb09",
            listId = LIST_PHARMACY_ID,
            name = "Witamina D3",
            quantity = "1 op.",
            checked = false,
            updatedAt = "2026-11-28T13:15:00.000Z",
            updatedByUserId = TOMEK_ID,
            updatedByDeviceId = TOMEK_DEVICE,
            version = 21L
        )
    )
}
