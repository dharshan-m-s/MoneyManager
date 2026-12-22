package com.moneymanager.app.ui.categories

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Nightlife
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.SmokeFree
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Work
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.moneymanager.app.data.local.entity.CategoryEntity
import com.moneymanager.app.ui.theme.MmColors

@Composable
fun CategoryVisual(
    category: CategoryEntity,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
) {
    val image = rememberImageBitmap(category.imageUri)
    Box(
        modifier = modifier
            .size(size)
            .shadow(6.dp, RoundedCornerShape(18.dp), clip = false, ambientColor = MmColors.surfaceMuted, spotColor = MmColors.surfaceMuted)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(categoryGradient(category))),
        contentAlignment = Alignment.Center
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = category.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            GlossHighlight()
        } else {
            Icon(
                imageVector = categoryIcon(category.name, category.iconKey),
                contentDescription = category.name,
                tint = Color.White,
                modifier = Modifier.size(size * .48f)
            )
            GlossHighlight()
        }
    }
}

/**
 * The selected icon determines the category's automatic visual identity. The middle colour is
 * persisted too, keeping charts and category labels aligned with the icon-driven gradient.
 */
fun categoryColorHexForIcon(iconKey: String, categoryName: String = ""): String =
    when (iconKey.trim().lowercase()) {
        "store" -> "#D45D43"
        "shopping" -> "#D6537E"
        "grocery" -> "#318C68"
        "food" -> "#DE6844"
        "dinner" -> "#D95666"
        "coffee" -> "#A96B43"
        "nightlife" -> "#B34E70"
        "bills" -> "#D08A26"
        "rent" -> "#B98432"
        "car" -> "#2878B7"
        "bike" -> "#278A9D"
        "bus" -> "#258CA5"
        "flight" -> "#327BC2"
        "travel" -> "#258C9E"
        "medical" -> "#1D8D74"
        "education" -> "#527DBB"
        "books" -> "#4D8BA5"
        "entertainment" -> "#D36452"
        "music" -> "#238FA0"
        "self" -> "#3A9A7C"
        "beauty" -> "#BE5C80"
        "salary" -> "#16845F"
        "investment" -> "#168797"
        "loan" -> "#AD7627"
        "insurance" -> "#477D9C"
        "transfer" -> "#2679B4"
        "cash" -> "#2D9469"
        "donation" -> "#BC5D7D"
        "business" -> "#4779A6"
        "electronic" -> "#31869D"
        else -> when {
            "food" in categoryName.lowercase() || "dining" in categoryName.lowercase() -> "#DE6844"
            "travel" in categoryName.lowercase() || "transport" in categoryName.lowercase() -> "#2878B7"
            "health" in categoryName.lowercase() -> "#1D8D74"
            "shop" in categoryName.lowercase() -> "#D6537E"
            else -> "#D45D43"
        }
    }

@Composable
private fun categoryGradient(category: CategoryEntity): List<Color> {
    val light = MaterialTheme.colors.isLight
    val key = category.iconKey.trim().lowercase().ifBlank {
        when {
            "food" in category.name.lowercase() || "dining" in category.name.lowercase() -> "food"
            "shop" in category.name.lowercase() || "grocery" in category.name.lowercase() -> "shopping"
            "travel" in category.name.lowercase() || "transport" in category.name.lowercase() -> "car"
            "bill" in category.name.lowercase() || "rent" in category.name.lowercase() -> "bills"
            "health" in category.name.lowercase() || "medical" in category.name.lowercase() -> "medical"
            "education" in category.name.lowercase() || "book" in category.name.lowercase() -> "education"
            "salary" in category.name.lowercase() || "income" in category.name.lowercase() -> "salary"
            "music" in category.name.lowercase() || "entertain" in category.name.lowercase() -> "music"
            else -> "store"
        }
    }
    return when (key) {
        "food", "dinner", "coffee" -> if (light) listOf(Color(0xFFAA432C), Color(0xFFDE6844), Color(0xFFF3A06B))
            else listOf(Color(0xFF6B2B20), Color(0xFFD96A4A), Color(0xFFFFA477))
        "shopping", "store", "grocery", "donation", "beauty", "nightlife" -> if (light) listOf(Color(0xFF963052), Color(0xFFD6537E), Color(0xFFEF91AC))
            else listOf(Color(0xFF65213D), Color(0xFFC94F7B), Color(0xFFF39AB9))
        "car", "bike", "bus", "flight", "travel" -> if (light) listOf(Color(0xFF15558E), Color(0xFF287DB7), Color(0xFF59BDD0))
            else listOf(Color(0xFF12375F), Color(0xFF287DB7), Color(0xFF6BCDE0))
        "bills", "rent", "loan" -> if (light) listOf(Color(0xFF8E580E), Color(0xFFD08A26), Color(0xFFF0BE5D))
            else listOf(Color(0xFF5E3C0D), Color(0xFFD18C2F), Color(0xFFFFD16E))
        "medical", "self" -> if (light) listOf(Color(0xFF0F6254), Color(0xFF1D8D74), Color(0xFF65C9A5))
            else listOf(Color(0xFF10463C), Color(0xFF2BA88B), Color(0xFF7BDBB7))
        "education", "books", "business", "insurance" -> if (light) listOf(Color(0xFF31558F), Color(0xFF527DBB), Color(0xFF87B5DE))
            else listOf(Color(0xFF243D6B), Color(0xFF648ED0), Color(0xFFA7C9EF))
        "entertainment", "music", "electronic" -> if (light) listOf(Color(0xFF176B7A), Color(0xFF238FA0), Color(0xFF62C6D0))
            else listOf(Color(0xFF124B5A), Color(0xFF2A9DAE), Color(0xFF77D8E0))
        "salary", "cash", "investment" -> if (light) listOf(Color(0xFF0D634A), Color(0xFF16845F), Color(0xFF62C99A))
            else listOf(Color(0xFF0D4938), Color(0xFF2CA879), Color(0xFF7CE0B2))
        "transfer" -> if (light) listOf(Color(0xFF174F82), Color(0xFF2679B4), Color(0xFF62B6D8))
            else listOf(Color(0xFF12365D), Color(0xFF348BC3), Color(0xFF7ACDE8))
        else -> if (light) listOf(Color(0xFFAA432C), Color(0xFFD45D43), Color(0xFFF3A06B))
            else listOf(Color(0xFF6B2B20), Color(0xFFD96A4A), Color(0xFFFFA477))
    }
}

@Composable
private fun BoxScope.GlossHighlight() {
    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .offset(x = 5.dp, y = 4.dp)
            .size(18.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = .30f))
    )
}

@Composable
private fun rememberImageBitmap(uriString: String?): ImageBitmap? {
    val context = LocalContext.current
    return produceState<ImageBitmap?>(initialValue = null, uriString) {
        value = uriString?.let { uriStringValue ->
            runCatching {
                withContext(Dispatchers.IO) {
                    val uri = android.net.Uri.parse(uriStringValue)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri).use { input ->
                        BitmapFactory.decodeStream(input, null, bounds)
                    }
                    val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 512, 512)
                    val options = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888 }
                    context.contentResolver.openInputStream(uri).use { input ->
                        BitmapFactory.decodeStream(input, null, options)?.asImageBitmap()
                    }
                }
            }.getOrNull()
        }
    }.value
}

private fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
    if (width <= 0 || height <= 0) return 1
    var sample = 1
    while (width / (sample * 2) >= reqWidth && height / (sample * 2) >= reqHeight) {
        sample *= 2
    }
    return sample
}

fun categoryIcon(name: String, key: String = ""): androidx.compose.ui.graphics.vector.ImageVector {
    // An icon the user explicitly picked wins over name matching, so the editor can offer a real
    // icon choice without a rename changing it. Keys are drawn from the same vocabulary the
    // heuristic below understands, so seeded/imported categories resolve identically either way.
    CategoryIconOptions.firstOrNull { it.key == key.trim() }?.let { return it.icon }
    val n = "$name $key".lowercase()
    return when {
        "air ticket" in n || "flight" in n -> Icons.Filled.Flight
        "a/c to a/c" in n || "transfer" in n -> Icons.Filled.AccountBalance
        "beauty" in n || "fitness" in n -> Icons.Filled.Spa
        "bike" in n || "cycle" in n -> Icons.Filled.TwoWheeler
        "bill" in n || "utility" in n -> Icons.AutoMirrored.Filled.ReceiptLong
        "book" in n -> Icons.AutoMirrored.Filled.MenuBook
        "breakfast" in n -> Icons.Filled.Cake
        "bus" in n -> Icons.Filled.DirectionsBus
        "business" in n -> Icons.Filled.BusinessCenter
        "cable" in n -> Icons.Filled.Devices
        "car" in n -> Icons.Filled.DirectionsCar
        "cash" in n || "wallet" in n -> Icons.Filled.AccountBalanceWallet
        "credit card" in n || n.contains("cc") -> Icons.Filled.CreditCard
        "cigarette" in n -> Icons.Filled.SmokeFree
        "cloth" in n -> Icons.Filled.Work
        "coffee" in n -> Icons.Filled.LocalDrink
        "cookie" in n -> Icons.Filled.Cake
        "courier" in n -> Icons.Filled.LocalShipping
        "daily care" in n -> Icons.Filled.Favorite
        "dining" in n || "food" in n -> Icons.Filled.Restaurant
        "dinner" in n -> Icons.Filled.LocalDining
        "disco" in n || "nightlife" in n -> Icons.Filled.Nightlife
        "donation" in n -> Icons.Filled.VolunteerActivism
        "drink" in n -> Icons.Filled.LocalDrink
        "education" in n -> Icons.Filled.School
        "electric" in n -> Icons.Filled.Bolt
        "electronic" in n -> Icons.Filled.Devices
        "emi" in n -> Icons.Filled.Percent
        "entertain" in n -> Icons.Filled.Movie
        "finance" in n || "interest" in n || "salary" in n || "income" in n -> Icons.Filled.Paid
        "grocery" in n -> Icons.Filled.ShoppingCart
        "health" in n -> Icons.Filled.HealthAndSafety
        "insurance" in n -> Icons.Filled.Security
        "investment" in n || "mutual fund" in n || "stock" in n -> Icons.AutoMirrored.Filled.ShowChart
        "loan" in n -> Icons.Filled.AccountBalanceWallet
        "rent" in n || "mortgage" in n -> Icons.Filled.Home
        "shopping" in n -> Icons.Filled.ShoppingBag
        "travel" in n -> Icons.Filled.Luggage
        "music" in n -> Icons.Filled.MusicNote
        "self" in n -> Icons.Filled.SelfImprovement
        else -> Icons.Filled.Store
    }
}

private fun parseColor(value: String): Color = runCatching { Color(android.graphics.Color.parseColor(value)) }
    .getOrDefault(Color(0xFFD45D43))
