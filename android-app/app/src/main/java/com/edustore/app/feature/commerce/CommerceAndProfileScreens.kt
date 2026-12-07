package com.edustore.app.feature.commerce

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.edustore.app.core.designsystem.EduColors
import com.edustore.app.core.model.CreatorSubmission
import com.edustore.app.core.model.UserRole
import com.edustore.app.core.security.MarketplaceBusinessRules
import com.edustore.app.ui.EduStoreViewModel
import java.util.UUID

@Composable
fun CartScreen(
    viewModel: EduStoreViewModel,
    onProceedCheckout: () -> Unit
) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val cartIds by viewModel.cartIds.collectAsStateWithLifecycle()
    val appliedCode by viewModel.appliedCouponCode.collectAsStateWithLifecycle()
    val items = products.filter { it.id in cartIds }
    val pricing = viewModel.computeCartPricing()
    var couponInput by remember { mutableStateOf(appliedCode ?: "") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Shopping Cart (${items.size})", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(modifier = Modifier.height(10.dp))

        if (items.isEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text("Your cart is empty. Explore Notes & Courses from Home!", modifier = Modifier.padding(20.dp))
            }
            return
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it.id }) { p ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.title, fontWeight = FontWeight.Bold)
                            Text(if (p.isFree) "FREE" else "₹${p.effectivePriceInr}", color = EduColors.PurpleVibrant, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { viewModel.removeFromCart(p.id) }) {
                            Icon(Icons.Default.Delete, "Remove", tint = EduColors.Crimson)
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = couponInput,
                onValueChange = { couponInput = it },
                label = { Text("Coupon (e.g. FIRST50)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = { viewModel.applyCoupon(couponInput) }) { Text("Apply") }
        }

        pricing.couponError?.let { err ->
            Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text("Subtotal: ₹${pricing.subtotalInr}  •  Discount: -₹${pricing.discountInr}")
        Text("Total Payable: ₹${pricing.totalInr}", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = EduColors.PurplePrimary)
        Spacer(modifier = Modifier.height(10.dp))
        Button(onClick = onProceedCheckout, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) {
            Text("Proceed to Secure Checkout", fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(viewModel: EduStoreViewModel, onBack: () -> Unit, onOrderCreated: () -> Unit) {
    val pricing = viewModel.computeCartPricing()
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = { Text("Secure Razorpay Checkout") }
            )
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(colors = CardDefaults.cardColors(containerColor = EduColors.PurpleLight), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Order Summary", fontWeight = FontWeight.Bold, color = EduColors.PurplePrimary)
                    Text("Payable Amount: ₹${pricing.totalInr}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Payment Verification Rule: Paid orders are verified server-side via Razorpay HMAC-SHA256 in Firebase Cloud Functions. No Razorpay secret keys are stored in this APK.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Button(
                onClick = {
                    viewModel.submitOrderCheckout()
                    onOrderCreated()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(if (pricing.totalInr == 0) "Unlock Free Content Now" else "Create Order & Verify Payment")
            }
        }
    }
}

@Composable
fun WishlistScreen(viewModel: EduStoreViewModel, onOpenProduct: (String) -> Unit) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val wishlistIds by viewModel.wishlistIds.collectAsStateWithLifecycle()
    val saved = products.filter { it.id in wishlistIds }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Wishlist (${saved.size})", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(modifier = Modifier.height(10.dp))
        if (saved.isEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) { Text("No saved items yet.", modifier = Modifier.padding(20.dp)) }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(saved, key = { it.id }) { p ->
                    Card(modifier = Modifier.fillMaxWidth().clickable { onOpenProduct(p.id) }) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.title, fontWeight = FontWeight.Bold)
                                Text(if (p.isFree) "FREE" else "₹${p.effectivePriceInr}", color = EduColors.PurpleVibrant)
                            }
                            OutlinedButton(onClick = { viewModel.addToCart(p.id) }) { Text("Move to Cart") }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyPurchasesScreen(viewModel: EduStoreViewModel, onBack: () -> Unit, onOpenProduct: (String) -> Unit) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val purchasedIds by viewModel.purchasedIds.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val unlocked = products.filter { it.id in purchasedIds }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = { Text("My Purchases & Orders") }
            )
        }
    ) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("Unlocked Content (${unlocked.size})", fontWeight = FontWeight.Bold) }
            items(unlocked, key = { it.id }) { p ->
                Card(modifier = Modifier.fillMaxWidth().clickable { onOpenProduct(p.id) }) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(p.title, fontWeight = FontWeight.Bold)
                        Text("Tap to open PDF / Lectures", style = MaterialTheme.typography.bodySmall, color = EduColors.Emerald)
                    }
                }
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Text("Order History (${orders.size})", fontWeight = FontWeight.Bold)
            }
            items(orders, key = { it.orderId }) { ord ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${ord.orderId} • ₹${ord.totalInr} • ${ord.paymentStatus}", fontWeight = FontWeight.SemiBold)
                        Text(ord.productTitles.joinToString(", "), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(viewModel: EduStoreViewModel, onBack: () -> Unit) {
    var isLogin by remember { mutableStateOf(true) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = { Text(if (isLogin) "Student / Owner Login" else "Create EduStore Account") }
            )
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!isLogin) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
            }
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (isLogin) viewModel.signIn(email, password, onBack) else viewModel.register(name, email, password, onBack)
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (isLogin) "Sign In" else "Register") }
            OutlinedButton(onClick = { isLogin = !isLogin }, modifier = Modifier.fillMaxWidth()) {
                Text(if (isLogin) "Need an account? Register" else "Already have an account? Login")
            }
        }
    }
}

@Composable
fun ProfileAndMoreScreen(
    viewModel: EduStoreViewModel,
    onOpenPurchases: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenCreator: () -> Unit,
    onOpenOwnerControlCenter: () -> Unit
) {
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val canAccessOwner = MarketplaceBusinessRules.canAccessOwnerControlCenter(user.parsedRole)

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = EduColors.PurpleLight), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(user.name, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = EduColors.PurplePrimary)
                    Text("${user.email} • Role: ${user.role}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (canAccessOwner) {
            item {
                Button(
                    onClick = onOpenOwnerControlCenter,
                    colors = ButtonDefaults.buttonColors(containerColor = EduColors.PurplePrimary),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.AdminPanelSettings, null)
                    Text("  OWNER CONTROL CENTER", fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        item {
            OutlinedButton(onClick = onOpenPurchases, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.ShoppingBag, null)
                Text("  My Purchases & Orders")
            }
        }
        item {
            OutlinedButton(onClick = onOpenCreator, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Storefront, null)
                Text("  Creator Studio (Sell Content)")
            }
        }
        item {
            OutlinedButton(onClick = onOpenAuth, modifier = Modifier.fillMaxWidth()) {
                Text("Account Login / Registration")
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Dark Mode", fontWeight = FontWeight.Medium)
                Switch(checked = darkMode, onCheckedChange = viewModel::toggleDarkMode)
            }
        }
        item {
            HorizontalDivider()
            Spacer(modifier = Modifier.height(6.dp))
            Text("Local Preview Role Switch (Enforced by Firebase Claims in Production):", style = MaterialTheme.typography.labelSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UserRole.entries.forEach { role ->
                    OutlinedButton(onClick = { viewModel.switchRole(role) }) { Text(role.name, fontSize = 11.sp) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorDashboardScreen(viewModel: EduStoreViewModel, onBack: () -> Unit) {
    val submissions by viewModel.creatorSubmissions.collectAsStateWithLifecycle()
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Mathematics") }
    var price by remember { mutableStateOf("199") }
    val split = MarketplaceBusinessRules.calculateCreatorSplit(price.toIntOrNull() ?: 0, platformCommissionPercent = 20)

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = { Text("Creator Studio") }
            )
        }
    ) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text("Submit Content for Owner Approval", fontWeight = FontWeight.Bold)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Material Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Price (₹)") }, modifier = Modifier.fillMaxWidth())
                Text(
                    "Creator Payout Preview (80% Creator / 20% Platform): You earn ₹${split.creatorNetEarningsInr} per sale.",
                    style = MaterialTheme.typography.bodySmall,
                    color = EduColors.Emerald
                )
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.submitCreator(
                                CreatorSubmission(
                                    id = UUID.randomUUID().toString().take(8),
                                    creatorName = viewModel.currentUser.value.name,
                                    title = title.trim(),
                                    subject = subject.trim(),
                                    proposedPriceInr = price.toIntOrNull() ?: 99
                                )
                            )
                            title = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Submit for Review") }
            }
            item { Text("Submissions (${submissions.size})", fontWeight = FontWeight.Bold) }
            items(submissions, key = { it.id }) { sub ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(sub.title, fontWeight = FontWeight.Bold)
                        Text("${sub.subject} • ₹${sub.proposedPriceInr} • Status: ${sub.status}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
