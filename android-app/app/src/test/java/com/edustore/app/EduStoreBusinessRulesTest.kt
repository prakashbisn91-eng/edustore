package com.edustore.app

import com.edustore.app.core.model.AppVersionConfig
import com.edustore.app.core.model.DiscountCoupon
import com.edustore.app.core.model.EduProduct
import com.edustore.app.core.model.UserRole
import com.edustore.app.core.security.AppUpdateRequirement
import com.edustore.app.core.security.MarketplaceBusinessRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EduStoreBusinessRulesTest {

    @Test
    fun `applies percentage coupon correctly when minimum order is met`() {
        val items = listOf(
            EduProduct(id = "1", title = "ISI Notes", description = "", priceInr = 499, discountPriceInr = 300),
            EduProduct(id = "2", title = "NDA Notes", description = "", priceInr = 399, discountPriceInr = 200)
        )
        val coupon = DiscountCoupon(code = "FIRST50", discountPercent = 50, minOrderInr = 100, active = true)
        val breakdown = MarketplaceBusinessRules.calculateCartTotal(items, coupon)

        assertEquals(500, breakdown.subtotalInr)
        assertEquals(250, breakdown.discountInr)
        assertEquals(250, breakdown.totalInr)
        assertEquals("FIRST50", breakdown.appliedCouponCode)
    }

    @Test
    fun `separates creator payout cleanly from platform commission`() {
        val split = MarketplaceBusinessRules.calculateCreatorSplit(grossSaleInr = 500, platformCommissionPercent = 20)
        assertEquals(100, split.platformCommissionInr)
        assertEquals(400, split.creatorNetEarningsInr)
    }

    @Test
    fun `enforces owner role and force-update version rules`() {
        assertTrue(MarketplaceBusinessRules.canAccessOwnerControlCenter(UserRole.OWNER))
        assertFalse(MarketplaceBusinessRules.canAccessOwnerControlCenter(UserRole.STUDENT))
        assertFalse(MarketplaceBusinessRules.canAccessOwnerControlCenter(UserRole.CREATOR))

        val cfg = AppVersionConfig(latestVersionCode = 5, minSupportedVersionCode = 3, forceUpdate = true)
        assertEquals(AppUpdateRequirement.FORCE_UPDATE, MarketplaceBusinessRules.evaluateAppVersion(2, cfg))
        assertEquals(AppUpdateRequirement.UP_TO_DATE, MarketplaceBusinessRules.evaluateAppVersion(5, cfg))
    }
}
