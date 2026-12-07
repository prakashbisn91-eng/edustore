package com.edustore.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.edustore.app.feature.catalog.CategoriesAndSearchScreen
import com.edustore.app.feature.catalog.CourseAndVideoScreen
import com.edustore.app.feature.catalog.PdfPreviewScreen
import com.edustore.app.feature.catalog.ProductDetailScreen
import com.edustore.app.feature.commerce.AuthScreen
import com.edustore.app.feature.commerce.CartScreen
import com.edustore.app.feature.commerce.CheckoutScreen
import com.edustore.app.feature.commerce.CreatorDashboardScreen
import com.edustore.app.feature.commerce.MyPurchasesScreen
import com.edustore.app.feature.commerce.ProfileAndMoreScreen
import com.edustore.app.feature.commerce.WishlistScreen
import com.edustore.app.feature.home.HomeScreen
import com.edustore.app.feature.owner.OwnerDashboardScreen
import com.edustore.app.feature.owner.OwnerHomepageAndVersionScreen
import com.edustore.app.feature.owner.OwnerManagementScreen
import com.edustore.app.feature.owner.OwnerProductEditorScreen
import com.edustore.app.ui.EduStoreViewModel

@Composable
fun EduStoreNavHost(viewModel: EduStoreViewModel = hiltViewModel()) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "home"
    val cartIds by viewModel.cartIds.collectAsStateWithLifecycle()
    val toast by viewModel.toastMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toast) {
        if (!toast.isNullOrBlank()) {
            snackbarHostState.showSnackbar(toast!!)
            viewModel.clearToast()
        }
    }

    val topLevelRoutes = setOf("home", "categories/ALL", "cart", "wishlist", "more")
    val showBottomBar = currentRoute in topLevelRoutes || currentRoute.startsWith("categories/")

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == "home",
                        onClick = { navController.navigate("home") { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.Home, null) },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = currentRoute.startsWith("categories/"),
                        onClick = { navController.navigate("categories/ALL") { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.GridView, null) },
                        label = { Text("Categories") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "cart",
                        onClick = { navController.navigate("cart") { launchSingleTop = true } },
                        icon = {
                            BadgedBox(badge = { if (cartIds.isNotEmpty()) Badge { Text("${cartIds.size}") } }) {
                                Icon(Icons.Default.ShoppingCart, null)
                            }
                        },
                        label = { Text("Cart") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "wishlist",
                        onClick = { navController.navigate("wishlist") { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.FavoriteBorder, null) },
                        label = { Text("Wishlist") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "more",
                        onClick = { navController.navigate("more") { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.Menu, null) },
                        label = { Text("More") }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            NavHost(navController = navController, startDestination = "home") {
                composable("home") {
                    HomeScreen(
                        viewModel = viewModel,
                        onOpenSearch = { navController.navigate("categories/ALL") },
                        onOpenCategory = { filter -> navController.navigate("categories/$filter") },
                        onOpenProduct = { id -> navController.navigate("product/$id") },
                        onOpenCreator = { navController.navigate("creator") },
                        onOpenProfile = { navController.navigate("more") },
                        onClaimOffer = { code ->
                            viewModel.applyCoupon(code)
                            navController.navigate("cart")
                        }
                    )
                }

                composable(
                    route = "categories/{filter}",
                    arguments = listOf(navArgument("filter") { type = NavType.StringType })
                ) { entry ->
                    CategoriesAndSearchScreen(
                        initialFilter = entry.arguments?.getString("filter") ?: "ALL",
                        viewModel = viewModel,
                        onOpenProduct = { id -> navController.navigate("product/$id") }
                    )
                }

                composable("cart") {
                    CartScreen(
                        viewModel = viewModel,
                        onProceedCheckout = { navController.navigate("checkout") }
                    )
                }

                composable("checkout") {
                    CheckoutScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOrderCreated = {
                            navController.popBackStack()
                            navController.navigate("purchases")
                        }
                    )
                }

                composable("wishlist") {
                    WishlistScreen(
                        viewModel = viewModel,
                        onOpenProduct = { id -> navController.navigate("product/$id") }
                    )
                }

                composable("more") {
                    ProfileAndMoreScreen(
                        viewModel = viewModel,
                        onOpenPurchases = { navController.navigate("purchases") },
                        onOpenAuth = { navController.navigate("auth") },
                        onOpenCreator = { navController.navigate("creator") },
                        onOpenOwnerControlCenter = { navController.navigate("owner/dashboard") }
                    )
                }

                composable("purchases") {
                    MyPurchasesScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenProduct = { id -> navController.navigate("product/$id") }
                    )
                }

                composable("auth") {
                    AuthScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }

                composable("creator") {
                    CreatorDashboardScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }

                composable(
                    route = "product/{productId}",
                    arguments = listOf(navArgument("productId") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("productId").orEmpty()
                    ProductDetailScreen(
                        productId = id,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenPdfPreview = { pid -> navController.navigate("pdf/$pid") },
                        onOpenCourseLectures = { cid -> navController.navigate("course/$cid") },
                        onGoToCart = { navController.navigate("cart") }
                    )
                }

                composable(
                    route = "pdf/{productId}",
                    arguments = listOf(navArgument("productId") { type = NavType.StringType })
                ) { entry ->
                    PdfPreviewScreen(
                        productId = entry.arguments?.getString("productId").orEmpty(),
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = "course/{courseId}",
                    arguments = listOf(navArgument("courseId") { type = NavType.StringType })
                ) { entry ->
                    CourseAndVideoScreen(
                        courseId = entry.arguments?.getString("courseId").orEmpty(),
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("owner/dashboard") {
                    OwnerDashboardScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onAddProduct = { navController.navigate("owner/product/new") },
                        onEditProduct = { id -> navController.navigate("owner/product/$id") },
                        onOpenHomepageEditor = { navController.navigate("owner/homepage") },
                        onOpenOperationsManager = { navController.navigate("owner/ops") }
                    )
                }

                composable(
                    route = "owner/product/{productId}",
                    arguments = listOf(navArgument("productId") { type = NavType.StringType })
                ) { entry ->
                    val arg = entry.arguments?.getString("productId")
                    OwnerProductEditorScreen(
                        editProductId = if (arg == "new") null else arg,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("owner/homepage") {
                    OwnerHomepageAndVersionScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }

                composable("owner/ops") {
                    OwnerManagementScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
