package com.example.ui.components

import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.util.AdMobManager
import com.example.util.AdMobManager.findActivity
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import kotlinx.coroutines.delay

/**
 * Permanent Google Mobile Ads Banner View using the user's original Banner Ad Unit ID:
 * `ca-app-pub-3014489851617320/5580751819`.
 * If the primary ad unit returns No-Fill (e.g., before Play Store linking), it automatically
 * loads a fallback AdMob Banner creative while periodically retrying the primary ID.
 */
@Composable
fun AstraAdMobBanner(
    modifier: Modifier = Modifier
) {
    val isInspection = LocalInspectionMode.current
    val isRobolectric = remember { AdMobManager.isRobolectricTest() }
    val sdkReady by AdMobManager.isSdkInitialized.collectAsState()
    val context = LocalContext.current

    var primaryBannerLoaded by remember { mutableStateOf(false) }
    var useFallbackBanner by remember { mutableStateOf(false) }
    var fallbackBannerLoaded by remember { mutableStateOf(false) }

    var primaryAdViewRef by remember { mutableStateOf<AdView?>(null) }
    var fallbackAdViewRef by remember { mutableStateOf<AdView?>(null) }

    // Periodically retry primary production Banner Ad ID (ca-app-pub-3014489851617320/5580751819)
    LaunchedEffect(primaryBannerLoaded, sdkReady) {
        if (!isInspection && !isRobolectric && !primaryBannerLoaded) {
            while (!primaryBannerLoaded) {
                delay(30_000L)
                if (!primaryBannerLoaded) {
                    try {
                        primaryAdViewRef?.loadAd(AdRequest.Builder().build())
                    } catch (_: Throwable) {
                    }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                primaryAdViewRef?.destroy()
                fallbackAdViewRef?.destroy()
            } catch (_: Throwable) {
            }
            primaryAdViewRef = null
            fallbackAdViewRef = null
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .heightIn(min = 52.dp)
            .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            .testTag("admob_banner_container")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            contentAlignment = Alignment.Center
        ) {
            if (!primaryBannerLoaded && !fallbackBannerLoaded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = Color(0xFFFFB300),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "Ad",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Astra Astrology • ജാതകവും സമ്പൂർണ്ണ പ്രവചനങ്ങളും",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = "Google AdMob Banner",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Banner Ad",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (!isInspection && !isRobolectric) {
                // Fallback AdMob Banner View (shown only when primary production unit returns No-Fill)
                if (useFallbackBanner && !primaryBannerLoaded) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .heightIn(min = 50.dp),
                        factory = { ctx ->
                            val activityContext = ctx.findActivity() ?: context.findActivity() ?: ctx
                            AdView(activityContext).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT
                                )
                                visibility = View.VISIBLE
                                alpha = 1f
                                setAdSize(AdSize.BANNER)
                                adUnitId = AdMobManager.FALLBACK_BANNER_AD_UNIT_ID
                                adListener = object : AdListener() {
                                    override fun onAdLoaded() {
                                        fallbackBannerLoaded = true
                                        visibility = View.VISIBLE
                                        alpha = 1f
                                    }

                                    override fun onAdFailedToLoad(error: LoadAdError) {
                                        fallbackBannerLoaded = false
                                    }
                                }
                                fallbackAdViewRef = this
                                try {
                                    loadAd(AdRequest.Builder().build())
                                } catch (_: Throwable) {
                                }
                            }
                        }
                    )
                }

                // Primary Production AdMob Banner View (ca-app-pub-3014489851617320/5580751819)
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .heightIn(min = 50.dp),
                    factory = { ctx ->
                        val activityContext = ctx.findActivity() ?: context.findActivity() ?: ctx
                        AdView(activityContext).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            )
                            visibility = View.VISIBLE
                            alpha = 1f
                            setAdSize(AdSize.BANNER)
                            adUnitId = AdMobManager.BANNER_AD_UNIT_ID
                            adListener = object : AdListener() {
                                override fun onAdLoaded() {
                                    primaryBannerLoaded = true
                                    useFallbackBanner = false
                                    visibility = View.VISIBLE
                                    alpha = 1f
                                }

                                override fun onAdFailedToLoad(error: LoadAdError) {
                                    primaryBannerLoaded = false
                                    useFallbackBanner = true
                                }
                            }
                            primaryAdViewRef = this
                            try {
                                loadAd(AdRequest.Builder().build())
                            } catch (_: Throwable) {
                            }
                        }
                    },
                    update = { adView ->
                        adView.visibility = View.VISIBLE
                        adView.alpha = 1f
                    }
                )
            }
        }
    }
}

/**
 * Full-screen Reward Ad Dialog (`ca-app-pub-3014489851617320/3900090200`) used on the
 * headless cloud emulator preview.
 */
@Composable
fun GlobalRewardAdOverlayDialog(
    visible: Boolean,
    onComplete: (Boolean) -> Unit
) {
    if (!visible) return

    var secondsRemaining by remember(visible) { mutableIntStateOf(5) }
    var rewardGranted by remember(visible) { mutableStateOf(false) }

    LaunchedEffect(visible) {
        secondsRemaining = 5
        rewardGranted = false
        while (secondsRemaining > 0) {
            delay(1000L)
            secondsRemaining--
        }
        rewardGranted = true
        delay(800L)
        onComplete(true)
    }

    Dialog(
        onDismissRequest = {
            if (rewardGranted) onComplete(true)
        },
        properties = DialogProperties(
            dismissOnBackPress = rewardGranted,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp))
                .testTag("global_reward_ad_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xFFFFB300),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Reward Ad",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (rewardGranted) {
                        IconButton(
                            onClick = { onComplete(true) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Ad"
                            )
                        }
                    } else {
                        Text(
                            text = "${secondsRemaining}s",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayCircleFilled,
                            contentDescription = "Reward Video Ad",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(54.dp)
                        )
                        Text(
                            text = "Astra Astrology Malayalam",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { (5 - secondsRemaining) / 5f },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { if (rewardGranted) onComplete(true) },
                    enabled = rewardGranted,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (rewardGranted) "തുടരുക (Continue)" else "പരസ്യം തുടരുന്നു... (${secondsRemaining}s)"
                    )
                }
            }
        }
    }
}
