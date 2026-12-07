package com.edustore.app.data

import android.content.Context
import android.net.Uri
import com.edustore.app.core.database.CartItemEntity
import com.edustore.app.core.database.EduStoreDao
import com.edustore.app.core.database.PlaybackProgressEntity
import com.edustore.app.core.database.WishlistItemEntity
import com.edustore.app.core.model.AppVersionConfig
import com.edustore.app.core.model.CourseLecture
import com.edustore.app.core.model.CreatorSubmission
import com.edustore.app.core.model.DiscountCoupon
import com.edustore.app.core.model.EduCategory
import com.edustore.app.core.model.EduProduct
import com.edustore.app.core.model.HomepageConfig
import com.edustore.app.core.model.MarketplaceOrder
import com.edustore.app.core.model.ProductType
import com.edustore.app.core.model.PublishStatus
import com.edustore.app.core.model.UserProfile
import com.edustore.app.core.model.UserRole
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MarketplaceRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: EduStoreDao
) {
    val isFirebaseConfigured: Boolean
        get() = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    private val _darkMode = MutableStateFlow(false)
    val darkMode: StateFlow<Boolean> = _darkMode.asStateFlow()

    private val _currentUser = MutableStateFlow(
        UserProfile(uid = "owner_local", name = "Marketplace Owner", email = "owner@edustore.in", role = UserRole.OWNER.name)
    )
    val currentUser: StateFlow<UserProfile> = _currentUser.asStateFlow()

    private val _homepageConfig = MutableStateFlow(HomepageConfig())
    val homepageConfig: StateFlow<HomepageConfig> = _homepageConfig.asStateFlow()

    private val _appVersionConfig = MutableStateFlow(AppVersionConfig())
    val appVersionConfig: StateFlow<AppVersionConfig> = _appVersionConfig.asStateFlow()

    private val _categories = MutableStateFlow(defaultCategories())
    val categories: StateFlow<List<EduCategory>> = _categories.asStateFlow()

    private val _products = MutableStateFlow(defaultCatalog())
    val products: StateFlow<List<EduProduct>> = _products.asStateFlow()

    private val _lectures = MutableStateFlow(defaultLectures())
    val lectures: StateFlow<List<CourseLecture>> = _lectures.asStateFlow()

    private val _coupons = MutableStateFlow(
        listOf(
            DiscountCoupon("FIRST50", discountPercent = 50, minOrderInr = 99, active = true),
            DiscountCoupon("EDU20", discountPercent = 20, minOrderInr = 199, active = true)
        )
    )
    val coupons: StateFlow<List<DiscountCoupon>> = _coupons.asStateFlow()

    private val _orders = MutableStateFlow<List<MarketplaceOrder>>(emptyList())
    val orders: StateFlow<List<MarketplaceOrder>> = _orders.asStateFlow()

    private val _purchasedProductIds = MutableStateFlow<Set<String>>(emptySet())
    val purchasedProductIds: StateFlow<Set<String>> = _purchasedProductIds.asStateFlow()

    private val _creatorSubmissions = MutableStateFlow(
        listOf(
            CreatorSubmission("sub1", "Prof. R. Verma", "Class 12 Physics Ray Optics Handwritten PDF", "Science", 149)
        )
    )
    val creatorSubmissions: StateFlow<List<CreatorSubmission>> = _creatorSubmissions.asStateFlow()

    val cartProductIds: Flow<List<String>> = dao.observeCartProductIds()
    val wishlistProductIds: Flow<List<String>> = dao.observeWishlistProductIds()

    fun toggleDarkMode(enabled: Boolean) { _darkMode.value = enabled }

    fun switchPreviewRole(role: UserRole) {
        _currentUser.update { it.copy(role = role.name) }
    }

    suspend fun signInWithEmail(email: String, password: String): Result<Unit> = runCatching {
        require(isFirebaseConfigured) {
            "Firebase is not configured yet. Add app/google-services.json from Firebase Console to enable live authentication."
        }
        val auth = FirebaseAuth.getInstance()
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: error("Authentication returned empty user.")
        val token = user.getIdToken(true).await()
        val roleClaim = (token.claims["role"] as? String) ?: UserRole.STUDENT.name
        _currentUser.value = UserProfile(
            uid = user.uid,
            name = user.displayName ?: email.substringBefore('@'),
            email = user.email ?: email,
            role = roleClaim
        )
    }

    suspend fun registerWithEmail(name: String, email: String, password: String): Result<Unit> = runCatching {
        require(isFirebaseConfigured) {
            "Firebase is not configured yet. Add app/google-services.json from Firebase Console to enable live registration."
        }
        val auth = FirebaseAuth.getInstance()
        val res = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = res.user ?: error("Registration failed.")
        val profile = UserProfile(uid = user.uid, name = name.trim(), email = email.trim(), role = UserRole.STUDENT.name)
        FirebaseFirestore.getInstance().collection("users").document(user.uid).set(profile).await()
        _currentUser.value = profile
    }

    suspend fun addToCart(productId: String) = dao.addToCart(CartItemEntity(productId))
    suspend fun removeFromCart(productId: String) = dao.removeFromCart(productId)
    suspend fun clearCart() = dao.clearCart()

    suspend fun toggleWishlist(productId: String, currentlySaved: Boolean) {
        if (currentlySaved) dao.removeFromWishlist(productId) else dao.addToWishlist(WishlistItemEntity(productId))
    }

    suspend fun savePlaybackPosition(lectureId: String, positionMs: Long) {
        dao.savePlaybackPosition(PlaybackProgressEntity(lectureId, positionMs))
    }

    suspend fun getPlaybackPosition(lectureId: String): Long = dao.getPlaybackPosition(lectureId) ?: 0L

    suspend fun ownerSaveProduct(product: EduProduct, localFileUri: Uri? = null): Result<EduProduct> = runCatching {
        var finalProduct = product.copy(updatedAtMs = System.currentTimeMillis())
        if (localFileUri != null && isFirebaseConfigured) {
            val storageRef = FirebaseStorage.getInstance().reference
                .child("private_content/${finalProduct.id}/${UUID.randomUUID()}")
            storageRef.putFile(localFileUri).await()
            finalProduct = finalProduct.copy(fileUri = storageRef.path)
        } else if (localFileUri != null) {
            finalProduct = finalProduct.copy(fileUri = localFileUri.toString())
        }

        if (isFirebaseConfigured) {
            FirebaseFirestore.getInstance().collection("products").document(finalProduct.id).set(finalProduct).await()
        }

        _products.update { list ->
            val exists = list.any { it.id == finalProduct.id }
            if (exists) list.map { if (it.id == finalProduct.id) finalProduct else it }
            else listOf(finalProduct) + list
        }
        finalProduct
    }

    suspend fun ownerDeleteProduct(productId: String) {
        if (isFirebaseConfigured) {
            runCatching { FirebaseFirestore.getInstance().collection("products").document(productId).delete().await() }
        }
        _products.update { it.filterNot { p -> p.id == productId } }
    }

    suspend fun ownerUpdateHomepage(config: HomepageConfig) {
        if (isFirebaseConfigured) {
            runCatching { FirebaseFirestore.getInstance().collection("homepage_config").document("main").set(config).await() }
        }
        _homepageConfig.value = config
    }

    suspend fun ownerUpdateAppVersion(config: AppVersionConfig) {
        if (isFirebaseConfigured) {
            runCatching { FirebaseFirestore.getInstance().collection("app_config").document("version").set(config).await() }
        }
        _appVersionConfig.value = config
    }

    fun ownerAddLecture(lecture: CourseLecture) { _lectures.update { it + lecture } }

    fun ownerUpsertCoupon(coupon: DiscountCoupon) {
        _coupons.update { list ->
            val upper = coupon.copy(code = coupon.code.trim().uppercase())
            list.filterNot { it.code == upper.code } + upper
        }
    }

    fun submitCreatorContent(submission: CreatorSubmission) {
        _creatorSubmissions.update { listOf(submission) + it }
    }

    fun ownerReviewCreatorSubmission(submissionId: String, approve: Boolean) {
        _creatorSubmissions.update { list ->
            list.map { sub ->
                if (sub.id == submissionId) {
                    if (approve) {
                        val published = EduProduct(
                            id = "creator_${sub.id}",
                            title = sub.title,
                            description = "Creator verified educational resource by ${sub.creatorName}.",
                            subject = sub.subject,
                            creatorName = sub.creatorName,
                            priceInr = sub.proposedPriceInr,
                            discountPriceInr = sub.proposedPriceInr,
                            status = PublishStatus.PUBLISHED.name
                        )
                        _products.update { cur -> listOf(published) + cur }
                    }
                    sub.copy(status = if (approve) "APPROVED" else "REJECTED")
                } else sub
            }
        }
    }

    fun recordPendingOrder(items: List<EduProduct>, totalInr: Int, couponCode: String?): MarketplaceOrder {
        val user = _currentUser.value
        val order = MarketplaceOrder(
            orderId = "ORD-${UUID.randomUUID().toString().take(8).uppercase()}",
            userId = user.uid,
            userName = user.name,
            productIds = items.map { it.id },
            productTitles = items.map { it.title },
            totalInr = totalInr,
            couponCode = couponCode,
            paymentStatus = if (totalInr == 0) "PAID" else "PENDING_BACKEND_VERIFICATION"
        )
        _orders.update { listOf(order) + it }
        if (totalInr == 0) {
            _purchasedProductIds.update { it + items.map { p -> p.id } }
        }
        return order
    }

    fun ownerUpdateOrderStatus(orderId: String, newStatus: String) {
        _orders.update { list ->
            list.map { ord ->
                if (ord.orderId == orderId) {
                    if (newStatus == "PAID") _purchasedProductIds.update { it + ord.productIds }
                    ord.copy(paymentStatus = newStatus)
                } else ord
            }
        }
    }

    private fun defaultCategories() = listOf(
        EduCategory("math", "Mathematics", "sigma", 0),
        EduCategory("comp", "Competitive Exams", "trending", 1),
        EduCategory("school", "School (6th-12th)", "school", 2),
        EduCategory("govt", "Government Exams", "work", 3),
        EduCategory("science", "Science", "science", 4),
        EduCategory("english", "English", "book", 5),
        EduCategory("others", "Others", "layers", 6)
    )

    private fun defaultCatalog() = listOf(
        EduProduct(
            id = "p_isi_math",
            title = "ISI Mathematics Complete Notes (UGA + UGB)",
            description = "Comprehensive chapter-wise notes covering Sets, Number Theory, Combinatorics, Algebra, Calculus, and 20-year solved ISI PYQs.",
            type = ProductType.NOTE.name,
            subject = "Mathematics",
            categoryId = "math",
            examOrClass = "ISI B.Stat / B.Math",
            language = "English",
            creatorName = "EduStore Math Faculty",
            priceInr = 499,
            discountPriceInr = 299,
            rating = 4.9,
            reviewCount = 12400,
            salesCount = 1850,
            isBestseller = true,
            isFeatured = true
        ),
        EduProduct(
            id = "p_nda_hist",
            title = "NDA History, Polity & Freedom Movement (Hindi + English)",
            description = "Complete UPSC NDA & CDS GAT study material with 20-year PYQ weightage charts, timelines, and bilingual revision sheets.",
            type = ProductType.COURSE.name,
            subject = "History & Polity",
            categoryId = "comp",
            examOrClass = "UPSC NDA / CDS",
            language = "Hindi + English",
            creatorName = "EduStore Defence Wing",
            priceInr = 399,
            discountPriceInr = 199,
            rating = 4.8,
            reviewCount = 8200,
            salesCount = 1420,
            isBestseller = true,
            isFeatured = true
        ),
        EduProduct(
            id = "p_class12_sci",
            title = "Class 12 NCERT Complete Formula & Revision Handbook",
            description = "Free starter handbook covering Physics, Chemistry, and Mathematics formulas for board exams.",
            type = ProductType.EBOOK.name,
            subject = "Science",
            categoryId = "school",
            examOrClass = "Class 12 Boards",
            language = "Hindi + English",
            creatorName = "EduStore Official",
            priceInr = 0,
            discountPriceInr = 0,
            isFree = true,
            rating = 4.9,
            reviewCount = 5400,
            salesCount = 4100,
            isBestseller = false,
            isFeatured = true
        )
    )

    private fun defaultLectures() = listOf(
        CourseLecture("lec1", "p_nda_hist", "Chapter 1: Indian Freedom Movement", "1857 Revolt to 1905 Partition of Bengal", "Core chronology & PYQ focus.", "", durationLabel = "24:10", orderIndex = 0, isFreePreview = true),
        CourseLecture("lec2", "p_nda_hist", "Chapter 1: Indian Freedom Movement", "Gandhian Era & Constitutional Reforms", "High-weightage UPSC NDA questions.", "", durationLabel = "31:45", orderIndex = 1, isFreePreview = false)
    )
}
