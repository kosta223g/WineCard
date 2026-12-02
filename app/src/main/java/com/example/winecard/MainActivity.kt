package com.example.winecard

import android.os.Bundle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import com.example.winecard.ui.theme.WineCardTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WineCatalogScreen(
    onItemClick: (Int) -> Unit,
    onSettingsClick: () -> Unit,
    sortByRating: Boolean,
    listState: LazyListState,
    viewModel: WineCatalogViewModel,
    favoriteIds: Set<Int>,
    onToggleFavorite: (Int) -> Unit,
    onCellarClick: () -> Unit
) {
    val uiState = viewModel.uiState
    val selectedCategory = uiState.selectedCategory
    val filteredWines = remember(uiState.wines, selectedCategory, uiState.appliedQuery, sortByRating) {
        sortCatalogWines(uiState.filteredWines, sortByRating)
    }
    val focusManager = LocalFocusManager.current
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }
    val suggestions = remember(uiState.wines, selectedCategory, uiState.searchQuery) {
        suggestCatalogWines(uiState.wines, selectedCategory, uiState.searchQuery)
    }
    var previousQuery by rememberSaveable { mutableStateOf(uiState.appliedQuery) }

    LaunchedEffect(uiState.appliedQuery) {
        if (previousQuery != uiState.appliedQuery) {
            listState.scrollToItem(0)
            previousQuery = uiState.appliedQuery
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = viewModel::pullToRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(Modifier.fillMaxSize().background(WineBackground)) {
            WineTopDecoration()
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                item(key = "winecard-brand-header") {
                    val headerGold = WineGold
                    Row(
                        modifier = Modifier.fillMaxWidth().height(112.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = onSettingsClick) {
                            Canvas(Modifier.size(24.dp)) {
                                val stroke = 1.8.dp.toPx()
                                val c = headerGold
                                drawLine(c, Offset(size.width * .16f, size.height * .28f), Offset(size.width * .84f, size.height * .28f), strokeWidth = stroke)
                                drawLine(c, Offset(size.width * .16f, size.height * .50f), Offset(size.width * .84f, size.height * .50f), strokeWidth = stroke)
                                drawLine(c, Offset(size.width * .16f, size.height * .72f), Offset(size.width * .84f, size.height * .72f), strokeWidth = stroke)
                            }
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            WineBrandLogo()
                        }
                        IconButton(onClick = { searchExpanded = !searchExpanded }) {
                            Canvas(Modifier.size(24.dp)) {
                                val stroke = 1.8.dp.toPx()
                                drawCircle(headerGold, radius = size.width * .29f, center = Offset(size.width * .42f, size.height * .42f), style = Stroke(stroke))
                                drawLine(headerGold, Offset(size.width * .63f, size.height * .63f), Offset(size.width * .88f, size.height * .88f), strokeWidth = stroke)
                            }
                        }
                    }
                }

                if (searchExpanded || uiState.searchQuery.isNotBlank()) {
                    item(key = "winecard-search") {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::onSearchQueryChanged,
                            modifier = Modifier.fillMaxWidth().onFocusChanged { searchFocused = it.isFocused },
                            placeholder = { Text("Назва, виноробня або регіон") },
                            label = { Text("Знайти вино") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                            trailingIcon = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    TextButton(onClick = viewModel::clearSearch) { Text("Очистити", color = WineGold) }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = WineInk,
                                unfocusedTextColor = WineInk,
                                focusedBorderColor = WineGold,
                                unfocusedBorderColor = WineMuted,
                                focusedLabelColor = WineGold,
                                unfocusedLabelColor = WineMuted,
                                cursorColor = WineGold
                            ),
                            shape = RoundedCornerShape(18.dp)
                        )
                    }
                }

                if (searchFocused && suggestions.isNotEmpty() && !uiState.isLoading && uiState.error == null) {
                    item(key = "winecard-search-suggestions") {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF260A13)).padding(10.dp)
                        ) {
                            Text("ПІДКАЗКИ", color = WineGold, style = MaterialTheme.typography.labelSmall)
                            suggestions.take(4).forEach { wine ->
                                Row(
                                    Modifier.fillMaxWidth().clickable {
                                        focusManager.clearFocus()
                                        onItemClick(wine.id)
                                    }.padding(vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    WinePhoto(wine, Modifier.width(34.dp).height(48.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(wine.wine, color = WineInk, style = MaterialTheme.typography.bodyMedium)
                                        Text(wine.winery, color = WineMuted, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "winecard-categories") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "ОБЕРИ СВІЙ НАСТРІЙ",
                            color = WineGold.copy(alpha = .9f),
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.5.sp
                        )
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            uiState.categories.filter { it != "Усі" }.forEach { category ->
                                WineCategoryTile(
                                    category = category,
                                    selected = selectedCategory == category,
                                    onClick = { viewModel.onCategorySelected(category) }
                                )
                            }
                        }
                    }
                }

                item(key = "winecard-popular-title") {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                if (uiState.appliedQuery.isNotBlank()) "Результати пошуку" else "Популярні вина",
                                color = WineInk,
                                fontFamily = FontFamily.Serif,
                                fontSize = 25.sp
                            )
                            Text(
                                if (sortByRating) "Добірка за рейтингом" else "Відкрий свою наступну знахідку",
                                color = WineMuted,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Text(
                            filteredWines.size.toString().padStart(2, '0'),
                            color = WineGold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                uiState.refreshError?.let { error ->
                    item(key = "catalog-refresh-error") { WineErrorContent(error, viewModel::pullToRefresh) }
                }

                when {
                    uiState.isLoading -> item(key = "catalog-loading") {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = WineGold)
                        }
                    }
                    uiState.error != null -> item(key = "catalog-error") {
                        WineErrorContent(error = uiState.error, onRetry = viewModel::refresh)
                    }
                    uiState.isSearching -> item(key = "catalog-searching") {
                        Text("Шукаємо вина…", color = WineMuted)
                    }
                    uiState.isRefreshing && filteredWines.isEmpty() -> item(key = "catalog-refreshing") {
                        Text("Оновлюємо каталог…", color = WineMuted)
                    }
                    filteredWines.isEmpty() && uiState.appliedQuery.isNotBlank() -> item(key = "catalog-search-empty") {
                        EmptySearchResults(uiState.appliedQuery, viewModel::clearSearch)
                    }
                    filteredWines.isEmpty() -> item(key = "catalog-empty") {
                        EmptyWineResults(onRetry = viewModel::refresh)
                    }
                    else -> {
                        items(filteredWines.chunked(2), key = { row -> row.first().id }) { row ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                WineGridCard(
                                    wine = row[0],
                                    isFavorite = row[0].id in favoriteIds,
                                    onClick = { onItemClick(row[0].id) },
                                    onToggleFavorite = { onToggleFavorite(row[0].id) },
                                    modifier = Modifier.weight(1f)
                                )
                                if (row.size > 1) {
                                    WineGridCard(
                                        wine = row[1],
                                        isFavorite = row[1].id in favoriteIds,
                                        onClick = { onItemClick(row[1].id) },
                                        onToggleFavorite = { onToggleFavorite(row[1].id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                item(key = "catalog-footer") {
                    Text(
                        "WineCard · винна колекція",
                        color = WineMuted,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun WineBrandLogo() {
    val gold = WineGold
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Canvas(Modifier.size(width = 36.dp, height = 42.dp)) {
            val glass = Path().apply {
                moveTo(size.width * .25f, size.height * .08f)
                lineTo(size.width * .75f, size.height * .08f)
                cubicTo(size.width * .76f, size.height * .40f, size.width * .66f, size.height * .57f, size.width * .50f, size.height * .64f)
                cubicTo(size.width * .34f, size.height * .57f, size.width * .24f, size.height * .40f, size.width * .25f, size.height * .08f)
                moveTo(size.width * .50f, size.height * .64f)
                lineTo(size.width * .50f, size.height * .88f)
                moveTo(size.width * .32f, size.height * .90f)
                lineTo(size.width * .68f, size.height * .90f)
            }
            val wine = Path().apply {
                moveTo(size.width * .30f, size.height * .42f)
                cubicTo(size.width * .40f, size.height * .48f, size.width * .60f, size.height * .48f, size.width * .70f, size.height * .42f)
                lineTo(size.width * .67f, size.height * .53f)
                cubicTo(size.width * .57f, size.height * .62f, size.width * .43f, size.height * .62f, size.width * .33f, size.height * .53f)
                close()
            }
            drawPath(wine, Color(0xFF8D1735))
            drawPath(glass, gold, style = Stroke(width = 1.8.dp.toPx()))
        }
        Text("WineCard", color = gold, fontFamily = FontFamily.Serif, fontSize = 27.sp, lineHeight = 29.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Canvas(Modifier.width(24.dp).height(8.dp)) {
                drawLine(gold.copy(alpha = .8f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.dp.toPx())
            }
            Text("✦", color = gold, fontSize = 10.sp)
            Canvas(Modifier.width(24.dp).height(8.dp)) {
                drawLine(gold.copy(alpha = .8f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.dp.toPx())
            }
        }
    }
}

@Composable
private fun WineCategoryTile(category: String, selected: Boolean, onClick: () -> Unit) {
    val background = if (selected) Color(0xFF71142D) else Color(0xFF1D080E)
    val foreground = if (selected) WineGold else Color(0xFFC8A49D)
    val label = when (category) {
        "Червоне" -> "Червоні"
        "Біле" -> "Білі"
        "Рожеве" -> "Рожеві"
        "Ігристе" -> "Ігристі"
        else -> category
    }
    Column(
        modifier = Modifier.width(78.dp).clip(RoundedCornerShape(18.dp))
            .background(background).clickable(onClick = onClick).padding(vertical = 11.dp, horizontal = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(Modifier.size(27.dp)) {
            val stroke = 1.6.dp.toPx()
            if (category == "Червоне") {
                val centers = listOf(
                    Offset(size.width * .50f, size.height * .28f),
                    Offset(size.width * .28f, size.height * .50f),
                    Offset(size.width * .50f, size.height * .50f),
                    Offset(size.width * .72f, size.height * .50f),
                    Offset(size.width * .39f, size.height * .73f),
                    Offset(size.width * .61f, size.height * .73f)
                )
                centers.forEach { drawCircle(foreground, radius = size.width * .12f, center = it) }
                drawLine(foreground, Offset(size.width * .50f, size.height * .18f), Offset(size.width * .62f, size.height * .04f), stroke)
            } else {
                val glass = Path().apply {
                    moveTo(size.width * .28f, size.height * .08f)
                    lineTo(size.width * .72f, size.height * .08f)
                    cubicTo(size.width * .72f, size.height * .48f, size.width * .62f, size.height * .60f, size.width * .50f, size.height * .66f)
                    cubicTo(size.width * .38f, size.height * .60f, size.width * .28f, size.height * .48f, size.width * .28f, size.height * .08f)
                    moveTo(size.width * .50f, size.height * .66f)
                    lineTo(size.width * .50f, size.height * .91f)
                    moveTo(size.width * .31f, size.height * .92f)
                    lineTo(size.width * .69f, size.height * .92f)
                }
                drawPath(glass, foreground, style = Stroke(width = stroke))
                if (category == "Ігристе") {
                    drawCircle(foreground, radius = 1.5.dp.toPx(), center = Offset(size.width * .40f, size.height * .31f))
                    drawCircle(foreground, radius = 1.dp.toPx(), center = Offset(size.width * .60f, size.height * .23f))
                }
            }
        }
        Text(label, color = foreground, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun WineGridCard(
    wine: Wine,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF35101A), Color(0xFF1B070C))))
            .clickable(onClick = onClick).padding(10.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(126.dp)) {
            WinePhoto(wine, Modifier.align(Alignment.Center).width(82.dp).height(120.dp))
            Box(Modifier.align(Alignment.TopEnd).size(34.dp)) {
                FavoriteButton(isFavorite, onToggleFavorite)
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            wine.wine,
            color = WineGold,
            fontFamily = FontFamily.Serif,
            fontSize = 16.sp,
            lineHeight = 19.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            minLines = 2
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("★ " + wine.rating.average, color = WineGold, fontSize = 12.sp)
            Text(wine.winery, color = WineMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun WineTopDecoration() {
    Canvas(Modifier.fillMaxWidth().height(132.dp)) {
        val wave = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height * .34f)
            cubicTo(size.width * .84f, size.height * .18f, size.width * .79f, size.height * .70f, size.width * .66f, size.height * .48f)
            cubicTo(size.width * .51f, size.height * .22f, size.width * .43f, size.height * .88f, size.width * .28f, size.height * .54f)
            cubicTo(size.width * .15f, size.height * .28f, size.width * .10f, size.height * .68f, 0f, size.height * .43f)
            close()
        }
        drawPath(wave, Brush.verticalGradient(listOf(Color(0xFF5A0C22).copy(alpha = .78f), Color(0xFF2A0812).copy(alpha = .12f))))
    }
}

@Composable
private fun EmptySearchResults(query: String, onClear: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF260A13)).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Нічого не знайдено", color = WineInk, style = MaterialTheme.typography.titleLarge)
        Text("За запитом «" + query + "» у вибраній категорії немає вин.", color = WineMuted)
        OutlinedButton(onClick = onClear) { Text("Очистити пошук", color = WineGold) }
    }
}

@Composable
private fun EmptyWineResults(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF260A13)).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("🍷", fontSize = 34.sp)
        Text("Поки немає вин цієї категорії", color = WineInk, style = MaterialTheme.typography.titleMedium)
        Text("Обери іншу категорію або онови каталог.", color = WineMuted)
        OutlinedButton(onClick = onRetry) { Text("Оновити каталог", color = WineGold) }
    }
}

@Composable
fun WineCardApp() {
    val context = LocalContext.current.applicationContext
    val settings = remember(context) { WineSettingsRepository(context) }
    val storedTheme by settings.themeMode.collectAsState(initial = WineThemeMode.DARK)
    val themeMode = storedTheme
    val darkTheme = when (themeMode) {
        WineThemeMode.SYSTEM -> isSystemInDarkTheme()
        WineThemeMode.LIGHT -> false
        WineThemeMode.DARK -> true
    }
    val activity = LocalContext.current as? ComponentActivity

    SideEffect {
        activity?.window?.let { window ->
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    WineCardTheme(darkTheme = darkTheme) {
        var showIntro by rememberSaveable { mutableStateOf(true) }
        Box(Modifier.fillMaxSize()) {
            val catalogViewModel: WineCatalogViewModel = viewModel()
            val catalogListState = rememberLazyListState()
            val navController = rememberNavController()
            val sortByRating by settings.sortByRating.collectAsState(initial = null)
            val scope = rememberCoroutineScope()
            val cellarViewModel: WineCellarViewModel = viewModel()
            val favoriteIds = cellarViewModel.favoriteIds.collectAsState().value
            val entry by navController.currentBackStackEntryAsState()
            val route = entry?.destination?.route
            val snackbar = remember { SnackbarHostState() }

            LaunchedEffect(route, favoriteIds) {
                if (route?.startsWith("cellar-details/") == true && favoriteIds != null && !cellarViewModel.hasLoadedOrLoading) {
                    cellarViewModel.refresh()
                }
            }
            LaunchedEffect(cellarViewModel) {
                cellarViewModel.messages.collect { snackbar.showSnackbar(it) }
            }

            val openTab: (String) -> Unit = { tab ->
                if (route != tab) {
                    navController.navigate(tab) {
                        popUpTo("catalog") { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }

            Scaffold(
                containerColor = WineBackground,
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    if (route == "catalog" || route == "cellar" || route == "settings") {
                        NavigationBar(containerColor = Color(0xFF1B070D), contentColor = WineGold) {
                            val navColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = WineGold,
                                selectedTextColor = WineGold,
                                indicatorColor = Color(0xFF501124),
                                unselectedIconColor = Color(0xFFB78B87),
                                unselectedTextColor = Color(0xFFB78B87)
                            )
                            NavigationBarItem(
                                selected = route == "catalog",
                                onClick = { openTab("catalog") },
                                icon = { Icon(painterResource(R.drawable.ic_wine_catalog), null) },
                                label = { Text("Каталог") },
                                colors = navColors
                            )
                            NavigationBarItem(
                                selected = route == "cellar",
                                onClick = { openTab("cellar") },
                                icon = { Icon(painterResource(R.drawable.ic_wine_heart), null) },
                                label = { Text("Мій погріб") },
                                colors = navColors
                            )
                            NavigationBarItem(
                                selected = route == "settings",
                                onClick = { openTab("settings") },
                                icon = { Icon(painterResource(R.drawable.ic_wine_settings), null) },
                                label = { Text("Налаштування") },
                                colors = navColors
                            )
                        }
                    }
                }
            ) { outerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = "catalog",
                    modifier = Modifier.padding(outerPadding).consumeWindowInsets(outerPadding)
                ) {
                    composable("catalog") {
                        WineCatalogScreen(
                            viewModel = catalogViewModel,
                            listState = catalogListState,
                            sortByRating = sortByRating ?: DEFAULT_SORT_BY_RATING,
                            favoriteIds = favoriteIds.orEmpty(),
                            onToggleFavorite = cellarViewModel::toggleFavorite,
                            onCellarClick = { openTab("cellar") },
                            onSettingsClick = { openTab("settings") },
                            onItemClick = { id -> navController.navigate("details/" + id) { launchSingleTop = true } }
                        )
                    }
                    composable("cellar") {
                        WineCellarScreen(
                            viewModel = cellarViewModel,
                            onCatalogClick = { openTab("catalog") },
                            onItemClick = { id -> navController.navigate("cellar-details/" + id) { launchSingleTop = true } }
                        )
                    }
                    composable("settings") {
                        WineSettingsScreen(
                            sortByRating = sortByRating,
                            themeMode = themeMode,
                            onThemeChanged = { mode -> scope.launch { settings.setThemeMode(mode) } },
                            onSortChanged = { enabled -> scope.launch { settings.setSortByRating(enabled) } },
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    composable("details/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { detailEntry ->
                        val id = detailEntry.arguments?.getInt("id")
                        WineDetailsScreen(
                            wine = id?.let { catalogViewModel.findWineById(it) },
                            isLoading = catalogViewModel.uiState.isLoading,
                            error = catalogViewModel.uiState.error,
                            onRetry = catalogViewModel::refresh,
                            onBackClick = { navController.popBackStack() },
                            isFavorite = id != null && id in favoriteIds.orEmpty(),
                            onToggleFavorite = id?.let { selected -> { cellarViewModel.toggleFavorite(selected) } }
                        )
                    }
                    composable("cellar-details/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { detailEntry ->
                        val id = detailEntry.arguments?.getInt("id")
                        val state = cellarViewModel.uiState
                        WineDetailsScreen(
                            wine = state.wines.firstOrNull { it.id == id },
                            isLoading = state.isLoading,
                            error = state.error,
                            onRetry = cellarViewModel::refresh,
                            onBackClick = { navController.popBackStack() },
                            isFavorite = id != null && id in favoriteIds.orEmpty(),
                            onToggleFavorite = id?.let { selected -> { cellarViewModel.toggleFavorite(selected) } }
                        )
                    }
                }
            }

            if (showIntro) {
                WineIntroAnimation(onFinished = { showIntro = false })
            }
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent { WineCardApp() }
    }
}
