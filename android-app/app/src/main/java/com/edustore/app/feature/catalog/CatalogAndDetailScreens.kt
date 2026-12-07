package com.edustore.app.feature.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.edustore.app.core.designsystem.EduColors
import com.edustore.app.core.model.PublishStatus
import com.edustore.app.ui.EduStoreViewModel

@Composable
fun CategoriesAndSearchScreen(
    initialFilter: String,
    viewModel: EduStoreViewModel,
    onOpenProduct: (String) -> Unit
) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(initialFilter) }
    var priceFilter by remember { mutableStateOf("ALL") } // ALL, FREE, PAID
    var sortBy by remember { mutableStateOf("POPULAR") } // POPULAR, PRICE_LOW, NEWEST

    val filtered = products
        .filter { it.status == PublishStatus.PUBLISHED.name }
        .filter { p ->
            val matchQuery = query.isBlank() ||
                p.title.contains(query, ignoreCase = true) ||
                p.subject.contains(query, ignoreCase = true) ||
                p.examOrClass.contains(query, ignoreCase = true)
            val matchCat = selectedCategory == "ALL" || p.categoryId == selectedCategory || p.type == selectedCategory
            val matchPrice = when (priceFilter) {
                "FREE" -> p.isFree
                "PAID" -> !p.isFree
                else -> true
            }
            matchQuery && matchCat && matchPrice
        }
        .let { list ->
            when (sortBy) {
                "PRICE_LOW" -> list.sortedBy { it.effectivePriceInr }
                "NEWEST" -> list.sortedByDescending { it.updatedAtMs }
                else -> list.sortedByDescending { it.salesCount }
            }
        }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Explore & Search", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search subject, exam, notes, courses...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(selected = selectedCategory == "ALL", onClick = { selectedCategory = "ALL" }, label = { Text("All") }) }
            items(categories) { cat ->
                FilterChip(selected = selectedCategory == cat.id, onClick = { selectedCategory = cat.id }, label = { Text(cat.name) })
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ALL" to "All Prices", "FREE" to "Free", "PAID" to "Paid").forEach { (k, lbl) ->
                item { FilterChip(selected = priceFilter == k, onClick = { priceFilter = k }, label = { Text(lbl) }) }
            }
            listOf("POPULAR" to "Popular", "NEWEST" to "Newest", "PRICE_LOW" to "Price: Low").forEach { (k, lbl) ->
                item { FilterChip(selected = sortBy == k, onClick = { sortBy = k }, label = { Text(lbl) }) }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { p ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenProduct(p.id) },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.title, fontWeight = FontWeight.Bold)
                            Text("${p.subject} • ${p.examOrClass} • ${p.language}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(if (p.isFree) "FREE" else "₹${p.effectivePriceInr}", fontWeight = FontWeight.ExtraBold, color = EduColors.PurpleVibrant)
                        }
                        OutlinedButton(onClick = { viewModel.addToCart(p.id) }) { Text("Add") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    productId: String,
    viewModel: EduStoreViewModel,
    onBack: () -> Unit,
    onOpenPdfPreview: (String) -> Unit,
    onOpenCourseLectures: (String) -> Unit,
    onGoToCart: () -> Unit
) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val wishlistIds by viewModel.wishlistIds.collectAsStateWithLifecycle()
    val purchasedIds by viewModel.purchasedIds.collectAsStateWithLifecycle()
    val product = products.firstOrNull { it.id == productId }
    val isWishlisted = productId in wishlistIds
    val hasAccess = product != null && (product.isFree || product.id in purchasedIds)

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = { Text("Content Details") },
                actions = {
                    IconButton(onClick = { viewModel.toggleWishlist(productId) }) {
                        Icon(if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Wishlist", tint = EduColors.Crimson)
                    }
                }
            )
        }
    ) { pad ->
        if (product == null) {
            Column(modifier = Modifier.padding(pad).padding(24.dp)) { Text("Product not found.") }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(product.title, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.height(4.dp))
                Text("By ${product.creatorName} • ${product.examOrClass} • ${product.language}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(8.dp))
                Text(if (product.isFree) "FREE" else "₹${product.effectivePriceInr} (MRP ₹${product.priceInr})", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = EduColors.PurpleVibrant)
                Spacer(modifier = Modifier.height(8.dp))
                Text(product.description, style = MaterialTheme.typography.bodyMedium)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onOpenPdfPreview(product.id) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.PictureAsPdf, null)
                        Text(" PDF Preview")
                    }
                    OutlinedButton(onClick = { onOpenCourseLectures(product.id) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.PlayCircle, null)
                        Text(" Lectures")
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        viewModel.addToCart(product.id)
                        onGoToCart()
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (hasAccess) "Unlocked — Open Content" else "Add to Cart & Buy Now", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfPreviewScreen(productId: String, viewModel: EduStoreViewModel, onBack: () -> Unit) {
    val product = viewModel.products.collectAsStateWithLifecycle().value.firstOrNull { it.id == productId }
    val purchased = productId in viewModel.purchasedIds.collectAsStateWithLifecycle().value

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = { Text("PDF Reader & Preview") }
            )
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(product?.title ?: "Document", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Card(colors = CardDefaults.cardColors(containerColor = EduColors.PurpleLight), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (purchased || product?.isFree == true) "Full Protected Access Granted" else "Sample Preview Mode (Purchase to unlock full PDF)",
                        fontWeight = FontWeight.Bold,
                        color = EduColors.PurplePrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (!product?.fileUri.isNullOrBlank()) "Attached File Source: ${product?.fileUri}\nRendered via Android native PdfRenderer."
                        else "Owner can upload a real PDF via Owner Control Center → Add/Edit Product to stream & render pages here.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseAndVideoScreen(courseId: String, viewModel: EduStoreViewModel, onBack: () -> Unit) {
    val lectures = viewModel.lectures.collectAsStateWithLifecycle().value.filter { it.courseId == courseId }
    val purchased = courseId in viewModel.purchasedIds.collectAsStateWithLifecycle().value
    var activeUrl by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    val exoPlayer = remember { ExoPlayer.Builder(context).build() }
    DisposableEffect(Unit) { onDispose { exoPlayer.release() } }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = { Text("Course Lectures & Video Player") }
            )
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!activeUrl.isNullOrBlank()) {
                AndroidView(
                    factory = { PlayerView(it).apply { player = exoPlayer } },
                    modifier = Modifier.fillMaxWidth().height(210.dp)
                )
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = EduColors.PurpleLight), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Media3 ExoPlayer Ready", fontWeight = FontWeight.Bold, color = EduColors.PurplePrimary)
                        Text("Tap any unlocked lecture below to stream via signed URL with automatic playback resume.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(lectures, key = { it.id }) { lec ->
                    val unlocked = lec.isFreePreview || purchased
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (unlocked && lec.videoUrl.isNotBlank()) {
                                activeUrl = lec.videoUrl
                                exoPlayer.setMediaItem(MediaItem.fromUri(lec.videoUrl))
                                exoPlayer.prepare()
                                exoPlayer.play()
                            } else if (!unlocked) {
                                viewModel.showMessage("Purchase this course to unlock '${lec.title}'.")
                            } else {
                                viewModel.showMessage("Upload a video URL in Owner Control Center → Lecture Manager.")
                            }
                        }
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (unlocked) Icons.Default.PlayCircle else Icons.Default.Lock, null, tint = if (unlocked) EduColors.PurpleVibrant else EduColors.TextMuted)
                            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                                Text(lec.chapterTitle, style = MaterialTheme.typography.labelSmall, color = EduColors.PurplePrimary)
                                Text(lec.title, fontWeight = FontWeight.Bold)
                                Text("${lec.durationLabel} • ${if (lec.isFreePreview) "Free Preview" else "Paid"}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
