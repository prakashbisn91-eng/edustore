package com.edustore.app.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edustore.app.core.model.AppVersionConfig
import com.edustore.app.core.model.CourseLecture
import com.edustore.app.core.model.CreatorSubmission
import com.edustore.app.core.model.DiscountCoupon
import com.edustore.app.core.model.EduProduct
import com.edustore.app.core.model.HomepageConfig
import com.edustore.app.core.model.UserRole
import com.edustore.app.core.security.CartPricingBreakdown
import com.edustore.app.core.security.MarketplaceBusinessRules
import com.edustore.app.data.MarketplaceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EduStoreViewModel @Inject constructor(
    val repo: MarketplaceRepository
) : ViewModel() {

    val darkMode = repo.darkMode
    val currentUser = repo.currentUser
    val homepageConfig = repo.homepageConfig
    val appVersionConfig = repo.appVersionConfig
    val categories = repo.categories
    val products = repo.products
    val lectures = repo.lectures
    val coupons = repo.coupons
    val orders = repo.orders
    val purchasedIds = repo.purchasedProductIds
    val creatorSubmissions = repo.creatorSubmissions

    val cartIds: StateFlow<List<String>> = repo.cartProductIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val wishlistIds: StateFlow<List<String>> = repo.wishlistProductIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _appliedCouponCode = MutableStateFlow<String?>(null)
    val appliedCouponCode: StateFlow<String?> = _appliedCouponCode.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun clearToast() { _toastMessage.value = null }
    fun showMessage(msg: String) { _toastMessage.value = msg }

    fun toggleDarkMode(enabled: Boolean) = repo.toggleDarkMode(enabled)
    fun switchRole(role: UserRole) = repo.switchPreviewRole(role)

    fun addToCart(productId: String) = viewModelScope.launch {
        repo.addToCart(productId)
        _toastMessage.value = "Added to Cart"
    }

    fun removeFromCart(productId: String) = viewModelScope.launch {
        repo.removeFromCart(productId)
    }

    fun toggleWishlist(productId: String) = viewModelScope.launch {
        val saved = productId in wishlistIds.value
        repo.toggleWishlist(productId, saved)
        _toastMessage.value = if (saved) "Removed from Wishlist" else "Saved to Wishlist"
    }

    fun applyCoupon(code: String) {
        val clean = code.trim().uppercase()
        val found = coupons.value.firstOrNull { it.code == clean }
        if (found == null) {
            _toastMessage.value = "Invalid coupon code '$clean'."
        } else {
            _appliedCouponCode.value = clean
            _toastMessage.value = "Coupon $clean applied!"
        }
    }

    fun computeCartPricing(): CartPricingBreakdown {
        val items = products.value.filter { it.id in cartIds.value }
        val coupon = _appliedCouponCode.value?.let { code -> coupons.value.firstOrNull { it.code == code } }
        return MarketplaceBusinessRules.calculateCartTotal(items, coupon)
    }

    fun submitOrderCheckout() = viewModelScope.launch {
        val items = products.value.filter { it.id in cartIds.value }
        if (items.isEmpty()) return@launch
        val pricing = computeCartPricing()
        val order = repo.recordPendingOrder(items, pricing.totalInr, pricing.appliedCouponCode)
        repo.clearCart()
        _appliedCouponCode.value = null
        _toastMessage.value = if (pricing.totalInr == 0) {
            "Order ${order.orderId} unlocked! Free items are now in My Purchases."
        } else {
            "Order ${order.orderId} created (₹${pricing.totalInr}). Configure Razorpay + Firebase Cloud Functions for live payment verification."
        }
    }

    fun signIn(email: String, password: String, onSuccess: () -> Unit) = viewModelScope.launch {
        repo.signInWithEmail(email, password)
            .onSuccess { onSuccess() }
            .onFailure { _toastMessage.value = it.message }
    }

    fun register(name: String, email: String, password: String, onSuccess: () -> Unit) = viewModelScope.launch {
        repo.registerWithEmail(name, email, password)
            .onSuccess { onSuccess() }
            .onFailure { _toastMessage.value = it.message }
    }

    fun ownerSaveProduct(product: EduProduct, localUri: Uri? = null, onSaved: () -> Unit) = viewModelScope.launch {
        repo.ownerSaveProduct(product, localUri)
            .onSuccess {
                _toastMessage.value = "Saved '${it.title}' (${it.status})"
                onSaved()
            }
            .onFailure { _toastMessage.value = it.message }
    }

    fun ownerDeleteProduct(productId: String) = viewModelScope.launch {
        repo.ownerDeleteProduct(productId)
        _toastMessage.value = "Product deleted"
    }

    fun ownerUpdateHomepage(config: HomepageConfig) = viewModelScope.launch {
        repo.ownerUpdateHomepage(config)
        _toastMessage.value = "Homepage updated live!"
    }

    fun ownerUpdateAppVersion(config: AppVersionConfig) = viewModelScope.launch {
        repo.ownerUpdateAppVersion(config)
        _toastMessage.value = "App version config saved!"
    }

    fun ownerAddLecture(lecture: CourseLecture) {
        repo.ownerAddLecture(lecture)
        _toastMessage.value = "Lecture '${lecture.title}' added!"
    }

    fun ownerUpsertCoupon(coupon: DiscountCoupon) {
        repo.ownerUpsertCoupon(coupon)
        _toastMessage.value = "Coupon ${coupon.code.uppercase()} saved!"
    }

    fun submitCreator(sub: CreatorSubmission) {
        repo.submitCreatorContent(sub)
        _toastMessage.value = "Submitted for Owner approval!"
    }

    fun ownerReviewCreator(id: String, approve: Boolean) {
        repo.ownerReviewCreatorSubmission(id, approve)
        _toastMessage.value = if (approve) "Creator submission approved & published!" else "Submission rejected."
    }

    fun ownerUpdateOrderStatus(orderId: String, status: String) {
        repo.ownerUpdateOrderStatus(orderId, status)
        _toastMessage.value = "Order $orderId marked $status"
    }
}
