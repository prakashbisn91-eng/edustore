package com.edustore.app.core.model

import kotlinx.serialization.Serializable

enum class UserRole { STUDENT, CREATOR, OWNER }

enum class ProductType(val label: String) {
    NOTE("Notes"),
    LECTURE("Lecture"),
    COURSE("Course"),
    EBOOK("E-Book"),
    STUDY_MATERIAL("Study Material")
}

enum class PublishStatus(val label: String) {
    DRAFT("Draft"),
    PUBLISHED("Published"),
    SCHEDULED("Scheduled"),
    HIDDEN("Hidden")
}

@Serializable
data class UserProfile(
    val uid: String = "",
    val name: String = "Student",
    val email: String = "",
    val role: String = "STUDENT",
    val photoUrl: String = ""
) {
    val parsedRole: UserRole
        get() = runCatching { UserRole.valueOf(role.uppercase()) }.getOrDefault(UserRole.STUDENT)
}

@Serializable
data class EduCategory(
    val id: String,
    val name: String,
    val iconKey: String,
    val order: Int = 0,
    val visible: Boolean = true
)

@Serializable
data class HeroBanner(
    val id: String,
    val badgeText: String,
    val headline: String,
    val subtitle: String,
    val ctaText: String,
    val imageUrl: String = ""
)

@Serializable
data class HomepageConfig(
    val announcementText: String = "",
    val banners: List<HeroBanner> = listOf(
        HeroBanner(
            id = "b1",
            badgeText = "Study Smarter",
            headline = "Your Success,\nOur Mission!",
            subtitle = "Get the best Notes, Lectures and Study Material here.",
            ctaText = "Explore Now"
        ),
        HeroBanner(
            id = "b2",
            badgeText = "Exam Ready 2027",
            headline = "Crack ISI, NDA\n& Board Exams",
            subtitle = "Handwritten PDFs, PYQs and Chapter-wise Video Courses.",
            ctaText = "View Courses"
        )
    ),
    val promoHeadline: String = "Get 50% OFF",
    val promoSubtitle: String = "On Your First Purchase! Use code FIRST50",
    val promoCta: String = "Claim Offer",
    val promoCouponCode: String = "FIRST50",
    val showQuickCategories: Boolean = true,
    val showBrowseCategories: Boolean = true,
    val showPopularSection: Boolean = true,
    val showPromoBanner: Boolean = true,
    val popularSectionTitle: String = "Popular Content"
)

@Serializable
data class AppVersionConfig(
    val currentVersionCode: Int = 1,
    val latestVersionCode: Int = 1,
    val latestVersionName: String = "1.0.0",
    val minSupportedVersionCode: Int = 1,
    val forceUpdate: Boolean = false,
    val updateTitle: String = "EduStore is up to date",
    val updateDescription: String = "Performance improvements and new study material categories.",
    val storeUrl: String = "https://play.google.com/store/apps/details?id=com.edustore.app"
)

@Serializable
data class EduProduct(
    val id: String,
    val title: String,
    val description: String,
    val type: String = ProductType.NOTE.name,
    val subject: String = "Mathematics",
    val categoryId: String = "math",
    val examOrClass: String = "Competitive Exams",
    val language: String = "Hindi + English",
    val creatorName: String = "EduStore Official",
    val creatorId: String = "owner",
    val thumbnailUrl: String = "",
    val fileUri: String = "",
    val previewUri: String = "",
    val priceInr: Int = 499,
    val discountPriceInr: Int = 299,
    val isFree: Boolean = false,
    val rating: Double = 4.9,
    val reviewCount: Int = 1200,
    val salesCount: Int = 340,
    val isBestseller: Boolean = false,
    val isFeatured: Boolean = true,
    val tags: String = "",
    val status: String = PublishStatus.PUBLISHED.name,
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val effectivePriceInr: Int
        get() = if (isFree) 0 else discountPriceInr.coerceAtMost(priceInr).coerceAtLeast(0)
}

@Serializable
data class CourseLecture(
    val id: String,
    val courseId: String,
    val chapterTitle: String,
    val title: String,
    val description: String,
    val videoUrl: String,
    val attachmentPdfUrl: String = "",
    val durationLabel: String = "18:45",
    val orderIndex: Int = 0,
    val isFreePreview: Boolean = false
)

@Serializable
data class DiscountCoupon(
    val code: String,
    val discountPercent: Int,
    val flatDiscountInr: Int = 0,
    val minOrderInr: Int = 0,
    val active: Boolean = true
)

@Serializable
data class MarketplaceOrder(
    val orderId: String,
    val userId: String,
    val userName: String,
    val productIds: List<String>,
    val productTitles: List<String>,
    val totalInr: Int,
    val couponCode: String? = null,
    val paymentStatus: String = "PENDING_VERIFICATION", // PENDING_VERIFICATION, PAID, FAILED, REFUND_REQUESTED, REFUNDED
    val razorpayOrderId: String? = null,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class CreatorSubmission(
    val id: String,
    val creatorName: String,
    val title: String,
    val subject: String,
    val proposedPriceInr: Int,
    val commissionPercent: Int = 20,
    val status: String = "PENDING_APPROVAL" // PENDING_APPROVAL, APPROVED, REJECTED
)
