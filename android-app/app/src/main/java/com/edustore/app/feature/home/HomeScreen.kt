package com.edustore.app.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.edustore.app.core.designsystem.EduColors
import com.edustore.app.core.model.EduCategory
import com.edustore.app.core.model.EduProduct
import com.edustore.app.core.model.HeroBanner
import com.edustore.app.core.model.PublishStatus
import com.edustore.app.ui.EduStoreViewModel

@Composable
fun HomeScreen(
    viewModel: EduStoreViewModel,
    onOpenSearch: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenCreator: () -> Unit,
    onOpenProfile: () -> Unit,
    onClaimOffer: (String) -> Unit
) {
    val homeConfig by viewModel.homepageConfig.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val allProducts by viewModel.products.collectAsStateWithLifecycle()
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val publishedProducts = allProducts.filter { it.status == PublishStatus.PUBLISHED.name }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Optional Owner Announcement Bar
        if (homeConfig.announcementText.isNotBlank()) {
            item {
                Surface(
                    color = EduColors.PurplePrimary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = homeConfig.announcementText,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // A. EduStore Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EduColors.PurpleLight,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.School, contentDescription = null, tint = EduColors.PurplePrimary, modifier = Modifier.size(26.dp))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row {
                        Text("Edu", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
                        Text("Store", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = EduColors.PurpleVibrant)
                    }
                    Text("Learn • Prepare • Grow", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { viewModel.showMessage("3 new exam alerts & offers available!") }) {
                    BadgedBox(badge = { Badge { Text("3") } }) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = EduColors.PurpleLight,
                    border = BorderStroke(2.dp, EduColors.AccentGold),
                    modifier = Modifier
                        .size(38.dp)
                        .clickable(onClick = onOpenProfile)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Person, contentDescription = user.name, tint = EduColors.PurplePrimary)
                    }
                }
            }
        }

        // Search & Filter Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clickable(onClick = onOpenSearch)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "Search for notes, courses, or topics...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .size(50.dp)
                        .clickable(onClick = onOpenSearch)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Tune, contentDescription = "Filter", tint = EduColors.PurplePrimary)
                    }
                }
            }
        }

        // B. Owner-Controlled Hero Banner Carousel
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(homeConfig.banners, key = { it.id }) { banner ->
                    HeroBannerCard(banner = banner, onExplore = onOpenSearch)
                }
            }
        }

        // C. Quick Access 4-Tile Pastel Grid
        if (homeConfig.showQuickCategories) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTile("Notes", "PDF • Notes", Icons.Default.Description, EduColors.PastelBlue, EduColors.PurpleVibrant, Modifier.weight(1f)) { onOpenCategory("NOTE") }
                    QuickTile("Lectures", "Video • Live", Icons.Default.PlayCircle, EduColors.PastelPink, Color(0xFFDC2626), Modifier.weight(1f)) { onOpenCategory("LECTURE") }
                    QuickTile("Courses", "Full Course", Icons.AutoMirrored.Filled.MenuBook, EduColors.PastelGreen, EduColors.Emerald, Modifier.weight(1f)) { onOpenCategory("COURSE") }
                    QuickTile("Sell", "Earn Money", Icons.Default.Storefront, EduColors.PastelAmber, Color(0xFFEA580C), Modifier.weight(1f), onOpenCreator)
                }
            }
        }

        // D. Browse by Category
        if (homeConfig.showBrowseCategories) {
            item {
                SectionHeader(title = "Browse by Category", onSeeAll = { onOpenCategory("ALL") })
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(categories.filter { it.visible }, key = { it.id }) { cat ->
                        CategoryChipCard(category = cat, onClick = { onOpenCategory(cat.id) })
                    }
                }
            }
        }

        // E. Popular Content Cards
        if (homeConfig.showPopularSection) {
            item {
                SectionHeader(title = "🔥 ${homeConfig.popularSectionTitle}", onSeeAll = { onOpenCategory("ALL") })
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(publishedProducts, key = { it.id }) { product ->
                        PopularProductCard(
                            product = product,
                            onClick = { onOpenProduct(product.id) },
                            onAddToCart = { viewModel.addToCart(product.id) }
                        )
                    }
                }
            }
        }

        // F. Promotional Offer Banner
        if (homeConfig.showPromoBanner) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = EduColors.PurpleLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = EduColors.PurplePrimary,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = EduColors.AccentGold, modifier = Modifier.size(28.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(homeConfig.promoHeadline, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = EduColors.PurplePrimary)
                            Text(homeConfig.promoSubtitle, style = MaterialTheme.typography.bodySmall, color = EduColors.TextDark)
                        }
                        Button(
                            onClick = { onClaimOffer(homeConfig.promoCouponCode) },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EduColors.PurpleVibrant)
                        ) {
                            Text(homeConfig.promoCta, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBannerCard(banner: HeroBanner, onExplore: () -> Unit) {
    Box(
        modifier = Modifier
            .width(328.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF311068), Color(0xFF5B21B6), Color(0xFF7C3AED))
                )
            )
            .padding(20.dp)
    ) {
        Column {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "✨ ${banner.badgeText}",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = banner.headline,
                color = Color.White,
                fontSize = 23.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = banner.subtitle,
                color = Color.White.copy(alpha = 0.88f),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onExplore,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EduColors.AccentGold, contentColor = EduColors.TextDark),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(banner.ctaText, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun QuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    bgColor: Color,
    iconTint: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = EduColors.TextDark, maxLines = 1)
            Text(subtitle, fontSize = 10.sp, color = EduColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CategoryChipCard(category: EduCategory, onClick: () -> Unit) {
    val icon = when (category.iconKey) {
        "sigma" -> Icons.Default.Calculate
        "trending" -> Icons.Default.TrendingUp
        "school" -> Icons.Default.School
        "work" -> Icons.Default.Work
        "science" -> Icons.Default.Science
        "book" -> Icons.AutoMirrored.Filled.MenuBook
        else -> Icons.Default.Layers
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .width(104.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = category.name, tint = EduColors.PurplePrimary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = category.name,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PopularProductCard(
    product: EduProduct,
    onClick: () -> Unit,
    onAddToCart: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .width(210.dp)
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .background(
                        Brush.linearGradient(
                            if (product.categoryId == "math") listOf(Color(0xFF1E1B4B), Color(0xFF4338CA))
                            else listOf(Color(0xFF064E3B), Color(0xFF047857))
                        )
                    )
                    .padding(10.dp)
            ) {
                if (product.isBestseller) {
                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFEF4444)) {
                        Text("Bestseller", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                }
                Text(
                    text = product.examOrClass,
                    color = EduColors.AccentGold,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    modifier = Modifier.align(Alignment.BottomStart)
                )
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(product.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(4.dp))
                Text(product.creatorName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = EduColors.AccentGoldDark, modifier = Modifier.size(14.dp))
                        Text(" ${product.rating}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (product.isFree) "FREE" else "₹${product.effectivePriceInr}",
                            fontWeight = FontWeight.ExtraBold,
                            color = EduColors.PurpleVibrant,
                            fontSize = 15.sp
                        )
                        if (!product.isFree && product.priceInr > product.effectivePriceInr) {
                            Text(
                                text = "₹${product.priceInr}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onAddToCart,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    modifier = Modifier.fillMaxWidth().height(34.dp)
                ) {
                    Text(if (product.isFree) "Get Free" else "Add to Cart", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, onSeeAll: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            text = "See All →",
            color = EduColors.PurpleVibrant,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            modifier = Modifier.clickable(onClick = onSeeAll)
        )
    }
}
