package com.example.adaptive_app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.adaptive_app.ui.theme.AdaptiveAppTheme
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.*

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
            val windowSizeClass = calculateWindowSizeClass(this)
            AdaptiveAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AdaptiveGoodsList(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        windowSize = windowSizeClass,
                        goods = goods,
                        onAdd = {}
                    )
                }
            }
        }
    }
}

val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope> {
    throw IllegalStateException("No SharedTransitionScope provided. Wrap with CompositionLocalProvider.")
}
val LocalAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope> {
    throw IllegalStateException("No AnimatedVisibilityScope provided. Wrap with CompositionLocalProvider.")
}

// ─────────────────────────────────────────────────────────────
// Data class
// ─────────────────────────────────────────────────────────────

data class Good(
    val id: ULong,
    val image: String? = null,
    val name: String,
    val price: Float,
    val description: String
)

// ─────────────────────────────────────────────────────────────
// Helper functions
// ─────────────────────────────────────────────────────────────

private fun formatPrice(price: Float): String {
    val symbols = DecimalFormatSymbols(Locale.getDefault()).apply {
        groupingSeparator = ' '
    }
    return DecimalFormat("#,##0.00", symbols).format(price)
}

// Ключи для shared transitions — вынесены в отдельный объект
private object TransitionKeys {
    const val CARD_CONTAINER = "card_container_"
    const val PRODUCT_IMAGE = "product_image_"
    const val PRODUCT_NAME = "product_name_"
    const val PRODUCT_DESCRIPTION = "product_description_"
    const val PRODUCT_PRICE = "product_price_"
}

// ─────────────────────────────────────────────────────────────
// Адаптивный композабл (объединяет оба варианта)
// ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun AdaptiveGoodsList(
    modifier: Modifier = Modifier,
    windowSize: WindowSizeClass,
    goods: List<Good>,
    onAdd: (ULong) -> Unit,
    resetBasket: () -> Unit = {},
    goToBasket: () -> Unit = {}
) {
    val isExpanded = windowSize.widthSizeClass == WindowWidthSizeClass.Expanded

    // 1. SharedTransitionLayout даёт контекст для поиска парных элементов
    SharedTransitionLayout(modifier = modifier) {
        // 2. AnimatedContent даёт AnimatedVisibilityScope через целевой лямбда-параметр
        CompositionLocalProvider(
            LocalSharedTransitionScope provides this,
            LocalAnimatedVisibilityScope provides object : AnimatedVisibilityScope {
                override val transition = updateTransition(targetState = EnterExitState.Visible, label = "noop")
            }
        ) {
            GoodsScreen(
                goods = goods,
                onAdd = onAdd,
                isExpanded = isExpanded
            )
            /*if (expanded) {
                    GoodsListTablet(
                        goods = goods,
                        onAdd = onAdd,
                        resetBasket = resetBasket,
                        goToBasket = goToBasket
                    )
                } else {
                    GoodsListPhone(goods = goods, onAdd = onAdd)
                }*/
        }
    }
}


// ─────────────────────────────────────────────────────────────
// Phone версия (GoodsList1)
// ─────────────────────────────────────────────────────────────

@Composable
private fun GoodsListPhone(
    goods: List<Good>,
    onAdd: (ULong) -> Unit
) {
    val sharedTransitionScope = LocalSharedTransitionScope.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = rememberLazyListState(),
        contentPadding = PaddingValues(all = 16.dp),
        verticalArrangement = Arrangement.spacedBy(space = 8.dp, alignment = Alignment.Top)
    ) {
        items(
            items = goods,
            key = { good -> good.id.toLong() }
        ) { good ->
            sharedTransitionScope.GoodCardPhone(good = good, onAdd = onAdd)
        }
    }
}

@Composable
private fun SharedTransitionScope.GoodImage(image: ImageVector = Icons.Default.Image, id: ULong) {
    val animatedVisibilityScope = LocalAnimatedVisibilityScope.current
    Image(
        imageVector = image,
        contentDescription = "Good picture or template",
        modifier = Modifier
            .aspectRatio(1f)
            .widthIn(min = 45.dp)
            .sharedBounds(
                sharedContentState = rememberSharedContentState(key = "${TransitionKeys.PRODUCT_IMAGE}$id"),
                animatedVisibilityScope = animatedVisibilityScope
            )
            .background(
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(8.dp)
            ),
        contentScale = ContentScale.Crop,
        colorFilter = ColorFilter.tint(color = MaterialTheme.colorScheme.primaryContainer)
    )
}

@Composable
private fun SharedTransitionScope.GoodCardPhone(
    good: Good,
    onAdd: (ULong) -> Unit
) {
    val animatedVisibilityScope = LocalAnimatedVisibilityScope.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max)
            // ← МАГИЯ: sharedBounds для контейнера карточки
            .sharedBounds(
                sharedContentState = rememberSharedContentState(key = "${TransitionKeys.CARD_CONTAINER}${good.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ -> spring(stiffness = Spring.StiffnessMediumLow) }
            )
            .background(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(all = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // ← Изображение с sharedBounds
        GoodImage(id = good.id)

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(space = 8.dp, Alignment.Top)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // ← Название с sharedBounds
                Text(
                    text = good.name,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "${TransitionKeys.PRODUCT_NAME}${good.id}"),
                        animatedVisibilityScope = animatedVisibilityScope
                    )
                )

                // ← Кнопка с ценой с sharedBounds
                TextButton(
                    onClick = { onAdd(good.id) },
                    colors = MaterialTheme.colorScheme.run {
                        ButtonDefaults.buttonColors(
                            containerColor = onSecondaryContainer,
                            contentColor = secondaryContainer,
                            disabledContainerColor = onSecondaryContainer.copy(alpha = 0.1f),
                            disabledContentColor = secondaryContainer.copy(alpha = 0.1f)
                        )
                    }
                ) {
                    Text(
                        text = formatPrice(good.price),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "${TransitionKeys.PRODUCT_PRICE}${good.id}"),
                            animatedVisibilityScope = animatedVisibilityScope
                        )
                    )
                }
            }

            // ← Описание с sharedBounds
            Text(
                text = good.description,
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(key = "${TransitionKeys.PRODUCT_DESCRIPTION}${good.id}"),
                    animatedVisibilityScope = animatedVisibilityScope
                )
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────
// Tablet версия (GoodsList2)
// ─────────────────────────────────────────────────────────────

@Composable
private fun GoodsListTablet(
    goods: List<Good>,
    onAdd: (ULong) -> Unit,
    resetBasket: () -> Unit,
    goToBasket: () -> Unit
) {
    val sharedTransitionScope = LocalSharedTransitionScope.current
    var selectedIndex by rememberSaveable { mutableStateOf<Int?>(value = null) }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp, alignment = Alignment.Start),
    ) {
        // Левая панель — список
        LazyColumn(
            modifier = Modifier
                .fillMaxHeight()
                .weight(1f),
            state = rememberLazyListState(),
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 8.dp, alignment = Alignment.Top)
        ) {
            itemsIndexed(
                items = goods,
                key = { _, good -> good.id.toLong() }
            ) { index, good ->
                val isSelected = index == selectedIndex

                sharedTransitionScope.GoodCardTabletListItem(
                    good = good,
                    isSelected = isSelected
                ) { selectedIndex = index }
            }
        }

        // Правая панель — детали
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .weight(1f)
                .padding(vertical = 8.dp)
                .background(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(all = 10.dp)
        ) {
            selectedIndex?.let { index ->
                sharedTransitionScope.GoodDetailsPanel(good = goods[index]) { onAdd(goods[index].id) }
            } ?: run {
                Text(
                    text = "Выберите товар",
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun SharedTransitionScope.GoodCardTabletListItem(
    good: Good,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val animatedVisibilityScope = LocalAnimatedVisibilityScope.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max)
            .clip(shape = RoundedCornerShape(16.dp))
            .clickable(onClickLabel = "Good select", role = Role.Button) { onClick() }
            // ← Тот же ключ контейнера, что и в phone-версии!
            .sharedBounds(
                sharedContentState = rememberSharedContentState(key = "${TransitionKeys.CARD_CONTAINER}${good.id}"),
                animatedVisibilityScope = animatedVisibilityScope
            )
            .background(
                color = if (isSelected)
                    MaterialTheme.colorScheme.primaryContainer
                else
                    MaterialTheme.colorScheme.secondaryContainer
            )
            .padding(all = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // ← Изображение с тем же ключом
        GoodImage(id = good.id)

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(space = 8.dp, Alignment.Top)
        ) {
            // ← Название с тем же ключом
            Text(
                text = good.name,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(key = "${TransitionKeys.PRODUCT_NAME}${good.id}"),
                    animatedVisibilityScope = animatedVisibilityScope
                )
            )
            // ← Описание с тем же ключом
            Text(
                text = good.description,
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(key = "${TransitionKeys.PRODUCT_DESCRIPTION}${good.id}"),
                    animatedVisibilityScope = animatedVisibilityScope
                )
            )
        }
    }
}

@Composable
private fun SharedTransitionScope.GoodDetailsPanel(
    good: Good,
    onAdd: () -> Unit
) {
    val animatedVisibilityScope = LocalAnimatedVisibilityScope.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // ← Изображение с тем же ключом (будет анимироваться из списка!)
            Image(
                imageVector = Icons.Default.Image,
                contentDescription = "Good picture or template",
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .widthIn(min = 80.dp)
                    .aspectRatio(1f)
                    .sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "${TransitionKeys.PRODUCT_IMAGE}${good.id}"),
                        animatedVisibilityScope = animatedVisibilityScope
                    )
                    .background(
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.tint(color = MaterialTheme.colorScheme.primaryContainer)
            )

            Spacer(modifier = Modifier.height(22.dp))

            // ← Название с тем же ключом
            Text(
                text = good.name,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(key = "${TransitionKeys.PRODUCT_NAME}${good.id}"),
                    animatedVisibilityScope = animatedVisibilityScope
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ← Описание с тем же ключом
            Text(
                text = good.description,
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(key = "${TransitionKeys.PRODUCT_DESCRIPTION}${good.id}"),
                    animatedVisibilityScope = animatedVisibilityScope
                )
            )

            Spacer(modifier = Modifier.height(16.dp))
        }

        // ← Кнопка с ценой с тем же ключом
        TextButton(
            onClick = onAdd,
            colors = MaterialTheme.colorScheme.run {
                ButtonDefaults
                    .buttonColors()
                    .copy(
                        containerColor = onSecondaryContainer,
                        contentColor = secondaryContainer,
                        disabledContainerColor = onSecondaryContainer.copy(alpha = 0.1f),
                        disabledContentColor = secondaryContainer.copy(alpha = 0.1f)
                    )
            }
        ) {
            Text(
                text = formatPrice(good.price),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(key = "${TransitionKeys.PRODUCT_PRICE}${good.id}"),
                    animatedVisibilityScope = animatedVisibilityScope
                )
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────
// Demo data
// ─────────────────────────────────────────────────────────────

private val goods by lazy {
    listOf(
        Good(id = 3UL, name = "Pen", price = 2.4f, description = "Simple pen"),
        Good(id = 4UL, name = "Black cat", price = 10.3f, description = "Black cat"),
        Good(id = 7UL, name = "Man Numan", price = 0.4f, description = "Poor human man"),
    )
}


@Composable
private fun GoodsScreen(
    goods: List<Good>,
    onAdd: (ULong) -> Unit,
    isExpanded: Boolean
) {
    var selectedIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    val listWeight by animateFloatAsState(
        targetValue = if (isExpanded) 0.5f else 1f,
        animationSpec = spring()
    )

    val detailsWeight by animateFloatAsState(
        targetValue = if (isExpanded) 0.5f else 0f,
        animationSpec = spring()
    )

    Row(Modifier.fillMaxSize()) {

        // 🟢 список
        GoodsList(
            goods = goods,
            selectedIndex = selectedIndex,
            onSelect = { selectedIndex = it },
            modifier = Modifier
                .weight(listWeight)
                .fillMaxHeight()
        )

        // 🔥 контейнер, который сжимается
        if (detailsWeight > 0f) Box(
            modifier = Modifier
                .weight(detailsWeight)
                .fillMaxHeight()
                .background(Color.Red)
                .clipToBounds() // 👈 КРИТИЧНО
        ) {
            // 🔥 а вот контент НЕ сжимается
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .align(Alignment.CenterStart) // 👈 “привязан слева”
                    .width(IntrinsicSize.Max)     // 👈 не даём сжиматься
            ) {
                val scope = LocalSharedTransitionScope.current

                selectedIndex?.let { index ->
                    scope.GoodDetailsPanel(goods[index]) {
                        onAdd(goods[index].id)
                    }
                }
            }
        }
    }
}

@Composable
private fun GoodsList(
    goods: List<Good>,
    selectedIndex: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = LocalSharedTransitionScope.current

    LazyColumn(
        modifier = modifier.fillMaxHeight(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(goods, key = { _, g -> g.id.toLong() }) { index, good ->
            scope.GoodCardTabletListItem(
                good = good,
                isSelected = index == selectedIndex
            ) {
                onSelect(index)
            }
        }
    }
}

@Composable
private fun DetailsPanelContainer(
    goods: List<Good>,
    selectedIndex: Int?,
    onAdd: (ULong) -> Unit,
    isExpanded: Boolean
) {
    val panelWidth = 360.dp

    val offsetX by animateDpAsState(
        targetValue = if (isExpanded) 0.dp else panelWidth,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
    )

    val alpha by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f
    )

    Box(
        modifier = Modifier
            .width(panelWidth)        // ❗ ВСЕГДА фиксированная ширина
            .fillMaxHeight()
            .offset(x = offsetX)     // ❗ двигаем ВНЕ layout
            .alpha(alpha)
            .zIndex(10f)             // ❗ всегда поверх
            .padding(8.dp)
            .background(
                MaterialTheme.colorScheme.secondaryContainer,
                RoundedCornerShape(16.dp)
            )
            .padding(10.dp)
    ) {
        val scope = LocalSharedTransitionScope.current

        selectedIndex?.let { index ->
            scope.GoodDetailsPanel(
                good = goods[index]
            ) {
                onAdd(goods[index].id)
            }
        }
    }
}


// ─────────────────────────────────────────────────────────────
// Previews
// ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Preview(widthDp = 500, heightDp = 800, name = "Phone Portrait")
@Composable
private fun GoodsListPhonePreview() {
    val windowSize = WindowSizeClass.calculateFromSize(
        size = DpSize(width = 500.dp, height = 800.dp),
        supportedWidthSizeClasses = WindowWidthSizeClass.DefaultSizeClasses - WindowWidthSizeClass.Medium
    )
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            AdaptiveGoodsList(
                windowSize = windowSize,
                goods = goods,
                onAdd = {}
            )
        }
    }
}

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Preview(widthDp = 1_000, heightDp = 800, name = "Tablet Landscape")
@Composable
private fun GoodsListTabletPreview() {
    val windowSize = WindowSizeClass.calculateFromSize(
        size = DpSize(width = 1_000.dp, height = 800.dp),
        supportedWidthSizeClasses = WindowWidthSizeClass.DefaultSizeClasses - WindowWidthSizeClass.Medium
    )
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            AdaptiveGoodsList(
                windowSize = windowSize,
                goods = goods,
                onAdd = {},
                resetBasket = {},
                goToBasket = {}
            )
        }
    }
}

private enum class Sizes(val width: Int) {
    Thin(width = 500),
    Large(width = 1_000)
}

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Preview(widthDp = 1_000, heightDp = 800, name = "Tablet Landscape")
@Composable
private fun GoodsListSwitchablePreview() {
    var size by rememberSaveable { mutableStateOf(value = Sizes.Thin) }

    val windowSize = WindowSizeClass.calculateFromSize(
        size = DpSize(width = size.width.dp, height = 800.dp),
        supportedWidthSizeClasses = WindowWidthSizeClass.DefaultSizeClasses - WindowWidthSizeClass.Medium
    )
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    AdaptiveGoodsList(
                        modifier = Modifier
                            .width(size.width.dp)
                            .clipToBounds(),
                        windowSize = windowSize,
                        goods = goods,
                        onAdd = {},
                        resetBasket = {},
                        goToBasket = {}
                    )
                }

                val nextSize by remember {
                    derivedStateOf {
                        when (size) {
                            Sizes.Thin -> Sizes.Large
                            Sizes.Large -> Sizes.Thin
                        }
                    }
                }

                Button(
                    onClick = { size = nextSize },
                    modifier = Modifier
                        .wrapContentSize()
                        .padding(bottom = 8.dp)
                ) {
                    Text(text = "Switch to ${nextSize::class.java.simpleName}")
                }
            }
        }
    }
}
