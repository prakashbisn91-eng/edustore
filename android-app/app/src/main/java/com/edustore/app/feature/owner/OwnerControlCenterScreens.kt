package com.edustore.app.feature.owner

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.edustore.app.core.designsystem.EduColors
import com.edustore.app.core.model.CourseLecture
import com.edustore.app.core.model.DiscountCoupon
import com.edustore.app.core.model.EduProduct
import com.edustore.app.core.model.ProductType
import com.edustore.app.core.model.PublishStatus
import com.edustore.app.ui.EduStoreViewModel
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerDashboardScreen(
    viewModel: EduStoreViewModel,
    onBack: () -> Unit,
    onAddProduct: () -> Unit,
    onEditProduct: (String) -> Unit,
    onOpenHomepageEditor: () -> Unit,
    onOpenOperationsManager: () -> Unit
) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val lectures by viewModel.lectures.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val totalRevenue = orders.filter { it.paymentStatus == "PAID" }.sumOf { it.totalInr }
    val pendingOrders = orders.count { it.paymentStatus != "PAID" }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = { Text("OWNER CONTROL CENTER", fontWeight = FontWeight.ExtraBold) }
            )
        }
    ) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("Products", "${products.size}", Modifier.weight(1f))
                    KpiCard("Lectures", "${lectures.size}", Modifier.weight(1f))
                    KpiCard("Orders", "${orders.size}", Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("Revenue", "₹$totalRevenue", Modifier.weight(1f))
                    KpiCard("Pending", "$pendingOrders", Modifier.weight(1f))
                    KpiCard("Firebase", if (viewModel.repo.isFirebaseConfigured) "LIVE" else "LOCAL", Modifier.weight(1f))
                }
            }

            item {
                Button(onClick = onAddProduct, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Default.Add, null)
                    Text("  Upload & Publish New Product (PDF / Video / Course)")
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onOpenHomepageEditor, modifier = Modifier.weight(1f)) { Text("Homepage & Version") }
                    OutlinedButton(onClick = onOpenOperationsManager, modifier = Modifier.weight(1f)) { Text("Orders / Lectures / Coupons") }
                }
            }

            item {
                HorizontalDivider()
                Text("Product Inventory (${products.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            items(products, key = { it.id }) { p ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.title, fontWeight = FontWeight.Bold)
                            Text("${p.status} • ₹${p.effectivePriceInr} • ${p.type}", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onEditProduct(p.id) }) { Icon(Icons.Default.Edit, "Edit") }
                        IconButton(onClick = { viewModel.ownerDeleteProduct(p.id) }) {
                            Icon(Icons.Default.Delete, "Delete", tint = EduColors.Crimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, modifier: Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = EduColors.PurpleLight), modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = EduColors.PurplePrimary)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerProductEditorScreen(
    editProductId: String?,
    viewModel: EduStoreViewModel,
    onBack: () -> Unit
) {
    val existing = viewModel.products.collectAsStateWithLifecycle().value.firstOrNull { it.id == editProductId }

    var title by remember { mutableStateOf(existing?.title ?: "") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var subject by remember { mutableStateOf(existing?.subject ?: "Mathematics") }
    var examOrClass by remember { mutableStateOf(existing?.examOrClass ?: "Competitive Exams") }
    var language by remember { mutableStateOf(existing?.language ?: "Hindi + English") }
    var type by remember { mutableStateOf(existing?.type ?: ProductType.NOTE.name) }
    var price by remember { mutableStateOf((existing?.priceInr ?: 299).toString()) }
    var discountPrice by remember { mutableStateOf((existing?.discountPriceInr ?: 199).toString()) }
    var isFree by remember { mutableStateOf(existing?.isFree ?: false) }
    var tags by remember { mutableStateOf(existing?.tags ?: "notes, pdf, exam") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pickedUri = uri
    }

    fun saveWithStatus(status: PublishStatus) {
        if (title.isBlank()) {
            viewModel.showMessage("Enter a product title.")
            return
        }
        val prod = EduProduct(
            id = existing?.id ?: "prod_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            description = desc.trim(),
            type = type,
            subject = subject.trim(),
            categoryId = if (subject.contains("math", true)) "math" else "comp",
            examOrClass = examOrClass.trim(),
            language = language.trim(),
            priceInr = if (isFree) 0 else (price.toIntOrNull() ?: 0),
            discountPriceInr = if (isFree) 0 else (discountPrice.toIntOrNull() ?: 0),
            isFree = isFree,
            tags = tags.trim(),
            fileUri = existing?.fileUri ?: "",
            status = status.name
        )
        viewModel.ownerSaveProduct(prod, pickedUri, onBack)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = { Text(if (existing == null) "Upload & Sell Content" else "Edit Product") }
            )
        }
    ) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Product Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Language") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = examOrClass, onValueChange = { examOrClass = it }, label = { Text("Class or Exam") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProductType.entries.take(3).forEach { pt ->
                        FilterChip(selected = type == pt.name, onClick = { type = pt.name }, label = { Text(pt.label) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Free Content?")
                    Switch(checked = isFree, onCheckedChange = { isFree = it })
                }
                if (!isFree) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("MRP (₹)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = discountPrice, onValueChange = { discountPrice = it }, label = { Text("Sale Price (₹)") }, modifier = Modifier.weight(1f))
                    }
                }
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma separated)") }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("application/pdf", "video/*", "application/zip", "image/*", "*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.UploadFile, null)
                    Text(if (pickedUri != null) " File Selected ✓" else " Pick PDF / Video / ZIP from Phone")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { saveWithStatus(PublishStatus.DRAFT) }, modifier = Modifier.weight(1f)) { Text("Save Draft") }
                    Button(onClick = { saveWithStatus(PublishStatus.PUBLISHED) }, modifier = Modifier.weight(1f)) { Text("Publish Now") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerHomepageAndVersionScreen(viewModel: EduStoreViewModel, onBack: () -> Unit) {
    val home by viewModel.homepageConfig.collectAsStateWithLifecycle()
    val appVer by viewModel.appVersionConfig.collectAsStateWithLifecycle()

    var headline by remember { mutableStateOf(home.banners.firstOrNull()?.headline ?: "") }
    var subtitle by remember { mutableStateOf(home.banners.firstOrNull()?.subtitle ?: "") }
    var announcement by remember { mutableStateOf(home.announcementText) }
    var promoHeadline by remember { mutableStateOf(home.promoHeadline) }
    var latestVersionName by remember { mutableStateOf(appVer.latestVersionName) }
    var forceUpdate by remember { mutableStateOf(appVer.forceUpdate) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = { Text("Homepage & App Version") }
            )
        }
    ) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text("System 1: Live Homepage Management (No APK Rebuild Needed)", fontWeight = FontWeight.Bold, color = EduColors.PurplePrimary)
                OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("Top Announcement Banner (optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = headline, onValueChange = { headline = it }, label = { Text("Hero Banner Headline") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Hero Banner Subtitle") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = promoHeadline, onValueChange = { promoHeadline = it }, label = { Text("Promo Offer Headline") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        val updatedBanners = home.banners.mapIndexed { idx, b ->
                            if (idx == 0) b.copy(headline = headline, subtitle = subtitle) else b
                        }
                        viewModel.ownerUpdateHomepage(
                            home.copy(announcementText = announcement, banners = updatedBanners, promoHeadline = promoHeadline)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Homepage Live") }
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("System 2: App Binary Version Control", fontWeight = FontWeight.Bold, color = EduColors.PurplePrimary)
                OutlinedTextField(value = latestVersionName, onValueChange = { latestVersionName = it }, label = { Text("Latest Release Version (e.g. 1.1.0)") }, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Force Update Required?")
                    Switch(checked = forceUpdate, onCheckedChange = { forceUpdate = it })
                }
                OutlinedButton(
                    onClick = { viewModel.ownerUpdateAppVersion(appVer.copy(latestVersionName = latestVersionName, forceUpdate = forceUpdate)) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save App Version Policy") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerManagementScreen(viewModel: EduStoreViewModel, onBack: () -> Unit) {
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val submissions by viewModel.creatorSubmissions.collectAsStateWithLifecycle()
    val coupons by viewModel.coupons.collectAsStateWithLifecycle()

    var newCouponCode by remember { mutableStateOf("") }
    var newCouponPct by remember { mutableStateOf("25") }
    var lecTitle by remember { mutableStateOf("") }
    var lecChapter by remember { mutableStateOf("Chapter 2") }
    var lecUrl by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = { Text("Orders, Lectures, Coupons & Creators") }
            )
        }
    ) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("Add Course Lecture", fontWeight = FontWeight.Bold)
                OutlinedTextField(value = lecChapter, onValueChange = { lecChapter = it }, label = { Text("Chapter Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = lecTitle, onValueChange = { lecTitle = it }, label = { Text("Lecture Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = lecUrl, onValueChange = { lecUrl = it }, label = { Text("Secure Video URL / Storage Path") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    if (lecTitle.isNotBlank()) {
                        viewModel.ownerAddLecture(
                            CourseLecture(UUID.randomUUID().toString().take(8), "p_nda_hist", lecChapter, lecTitle, "Owner uploaded lecture", lecUrl, isFreePreview = true)
                        )
                        lecTitle = ""
                    }
                }) { Text("Publish Lecture") }
            }

            item {
                HorizontalDivider()
                Text("Discount Coupons (${coupons.size})", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newCouponCode, onValueChange = { newCouponCode = it }, label = { Text("Code") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = newCouponPct, onValueChange = { newCouponPct = it }, label = { Text("% Off") }, modifier = Modifier.weight(0.6f))
                    Button(onClick = {
                        if (newCouponCode.isNotBlank()) {
                            viewModel.ownerUpsertCoupon(DiscountCoupon(newCouponCode, newCouponPct.toIntOrNull() ?: 10))
                            newCouponCode = ""
                        }
                    }) { Text("Save") }
                }
            }

            item {
                HorizontalDivider()
                Text("Creator Content Approvals (${submissions.size})", fontWeight = FontWeight.Bold)
            }
            items(submissions, key = { it.id }) { sub ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${sub.title} by ${sub.creatorName} (${sub.status})", fontWeight = FontWeight.Bold)
                        if (sub.status == "PENDING_APPROVAL") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { viewModel.ownerReviewCreator(sub.id, true) }) { Text("Approve & Publish") }
                                OutlinedButton(onClick = { viewModel.ownerReviewCreator(sub.id, false) }) { Text("Reject") }
                            }
                        }
                    }
                }
            }

            item {
                HorizontalDivider()
                Text("Orders (${orders.size})", fontWeight = FontWeight.Bold)
            }
            items(orders, key = { it.orderId }) { ord ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${ord.orderId} • ${ord.userName} • ₹${ord.totalInr} (${ord.paymentStatus})", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { viewModel.ownerUpdateOrderStatus(ord.orderId, "PAID") }) { Text("Mark Verified Paid") }
                            OutlinedButton(onClick = { viewModel.ownerUpdateOrderStatus(ord.orderId, "REFUNDED") }) { Text("Refund") }
                        }
                    }
                }
            }
        }
    }
}
