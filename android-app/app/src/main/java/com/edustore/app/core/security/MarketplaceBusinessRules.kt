package com.edustore.app.core.security

import com.edustore.app.core.model.AppVersionConfig
import com.edustore.app.core.model.DiscountCoupon
import com.edustore.app.core.model.EduProduct
import com.edustore.app.core.model.UserRole

data class CartPricingBreakdown(
    val subtotalInr: Int,
    val discountInr: Int,
    val totalInr: Int,
    val appliedCouponCode: String?,
    val couponError: String? = null
)

data class CreatorPayoutSplit(
    val grossSaleInr: Int,
    val platformCommissionInr: Int,
    val creatorNetEarningsInr: Int
)

enum class AppUpdateRequirement { UP_TO_DATE, OPTIONAL_UPDATE, FORCE_UPDATE }

object MarketplaceBusinessRules {

    fun calculateCartTotal(
        items: List<EduProduct>,
        coupon: DiscountCoupon?
    ): CartPricingBreakdown {
        val subtotal = items.sumOf { it.effectivePriceInr }
        if (coupon == null) {
            return CartPricingBreakdown(subtotal, 0, subtotal, null)
        }
        if (!coupon.active) {
            return CartPricingBreakdown(subtotal, 0, subtotal, null, "Coupon '${coupon.code}' is inactive.")
        }
        if (subtotal < coupon.minOrderInr) {
            return CartPricingBreakdown(
                subtotal, 0, subtotal, null,
                "Minimum order ₹${coupon.minOrderInr} required for ${coupon.code}."
            )
        }
        val percentOff = (subtotal * coupon.discountPercent) / 100
        val discount = (percentOff + coupon.flatDiscountInr).coerceAtMost(subtotal)
        return CartPricingBreakdown(
            subtotalInr = subtotal,
            discountInr = discount,
            totalInr = (subtotal - discount).coerceAtLeast(0),
            appliedCouponCode = coupon.code
        )
    }

    fun calculateCreatorSplit(grossSaleInr: Int, platformCommissionPercent: Int): CreatorPayoutSplit {
        val clampedPct = platformCommissionPercent.coerceIn(0, 100)
        val commission = (grossSaleInr * clampedPct) / 100
        return CreatorPayoutSplit(
            grossSaleInr = grossSaleInr,
            platformCommissionInr = commission,
            creatorNetEarningsInr = (grossSaleInr - commission).coerceAtLeast(0)
        )
    }

    fun canAccessOwnerControlCenter(role: UserRole): Boolean = role == UserRole.OWNER

    fun canSubmitCreatorContent(role: UserRole): Boolean =
        role == UserRole.CREATOR || role == UserRole.OWNER

    fun evaluateAppVersion(currentVersionCode: Int, config: AppVersionConfig): AppUpdateRequirement = when {
        currentVersionCode < config.minSupportedVersionCode -> AppUpdateRequirement.FORCE_UPDATE
        config.forceUpdate && currentVersionCode < config.latestVersionCode -> AppUpdateRequirement.FORCE_UPDATE
        currentVersionCode < config.latestVersionCode -> AppUpdateRequirement.OPTIONAL_UPDATE
        else -> AppUpdateRequirement.UP_TO_DATE
    }
}
