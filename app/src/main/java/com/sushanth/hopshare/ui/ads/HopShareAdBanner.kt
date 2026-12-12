package com.sushanth.hopshare.ui.ads

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.sushanth.hopshare.BuildConfig

object AdConfig {
    /** Live unit in release builds with ADMOB_BANNER_ID set; Google's adaptive-banner test unit otherwise. */
    val BANNER_AD_UNIT_ID: String = BuildConfig.ADMOB_BANNER_ID
    val USING_TEST_ADS: Boolean = BuildConfig.USING_TEST_ADS
}

/**
 * Anchored adaptive banner in its own bottom slot, away from booking buttons to avoid accidental taps.
 * Shows nothing for Pro users or during booking. Until consent allows ads, or when no ad fills,
 * it shows HopShare's own "go ad-free" promo instead.
 */
@Composable
fun HopShareAdBanner(
    canRequestAds: Boolean,
    isPro: Boolean,
    onGoProClick: () -> Unit,
    modifier: Modifier = Modifier,
    proPrice: String? = null,
    adUnitId: String = AdConfig.BANNER_AD_UNIT_ID,
    isTransactionStepActive: Boolean = false
) {
    if (isPro || isTransactionStepActive) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp),
            contentAlignment = Alignment.Center
        ) {
            // Once an ad has shown, keep it: a failed refresh leaves the old creative up, and drawing our promo
            // over a live ad would break AdMob's no-overlap rule.
            var hasShownAd by remember(canRequestAds) { mutableStateOf(false) }
            if (canRequestAds) {
                AdaptiveBannerView(adUnitId = adUnitId, onLoaded = { hasShownAd = true })
            }
            if (!hasShownAd) {
                GoAdFreePromo(price = proPrice, onClick = onGoProClick)
            }
        }
    }
}

@Composable
private fun AdaptiveBannerView(adUnitId: String, onLoaded: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val windowWidthPx = LocalWindowInfo.current.containerSize.width
    val widthDp = with(density) { windowWidthPx.toDp().value.toInt() } - 24 // Surface horizontal padding
    var adView by remember { mutableStateOf<AdView?>(null) }

    DisposableEffect(lifecycleOwner, adView) {
        val view = adView
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> view?.resume()
                Lifecycle.Event.ON_PAUSE -> view?.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AndroidView(
        modifier = Modifier.fillMaxWidth(),
        factory = { context: Context ->
            AdView(context).apply {
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp.coerceAtLeast(320)))
                this.adUnitId = adUnitId
                adListener = object : AdListener() {
                    override fun onAdLoaded() = onLoaded()
                    override fun onAdFailedToLoad(loadAdError: LoadAdError) = Unit // promo stays until an ad fills
                }
                loadAd(AdRequest.Builder().build())
                adView = this
            }
        },
        onRelease = { view ->
            view.destroy()
            if (adView === view) adView = null
        }
    )
}

/** HopShare's own upsell. Not a third-party ad, so it carries no "Sponsored" label. */
@Composable
fun GoAdFreePromo(price: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.WorkspacePremium,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Go ad-free with HopShare Pro",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (price != null) "One-time $price · supports the app" else "One-time purchase · supports the app",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = "Upgrade",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
    }
}
