package com.chesscub.app.feature.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ApplicationInfo
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesscub.app.theme.SafeEmerald
import com.chesscub.app.theme.SunnyGold
import com.chesscub.data.AcademyProgressRepository
import com.chesscub.data.BillingGateway
import com.chesscub.data.LocalOnlyCloudSyncProvider
import com.chesscub.data.ProductIds
import com.chesscub.data.PurchaseOutcome
import kotlinx.coroutines.launch

@Composable
fun KingdomPassScreen(
    progressRepo: AcademyProgressRepository,
    billingGateway: BillingGateway,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress by progressRepo.progress.collectAsStateWithLifecycle()
    val localizedPrice by billingGateway.localizedPrice.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val isDebuggable = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
    val scope = rememberCoroutineScope()
    var statusBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        billingGateway.refreshProductDetails()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = onBackClick) {
                Text("Home", fontWeight = FontWeight.SemiBold)
            }
            Text(
                text = "Parents & Kingdom Pass",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.width(48.dp))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, SunnyGold),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Kingdom Pass",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (progress.kingdomPassUnlocked) SafeEmerald.copy(alpha = 0.2f) else SunnyGold.copy(alpha = 0.25f),
                        ) {
                            Text(
                                text = if (progress.kingdomPassUnlocked) {
                                    "UNLOCKED"
                                } else {
                                    localizedPrice ?: "₹249 / \$7.99"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Pay once, play forever. Zero ads, zero subscriptions.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("• Cub Academy Worlds 3–6 (Bishops, Knights, Queen/King, Castling & En Passant)")
                    Text("• All 5 Animal Bots (Brave Fox, Clever Badger, Wise Owl)")
                    Text("• Custom Bot Lab (skill depth, oops rate & piece handicaps)")
                    Text("• Core Kingdom Themes & Capture Theatre animations")

                    Spacer(modifier = Modifier.height(14.dp))

                    if (!progress.kingdomPassUnlocked) {
                        Button(
                            onClick = {
                                scope.launch {
                                    when (val result = billingGateway.launchKingdomPassPurchase(activity)) {
                                        PurchaseOutcome.Purchased -> statusBanner = "Kingdom Pass unlocked! Thank you!"
                                        PurchaseOutcome.Pending -> statusBanner = "Purchase pending confirmation."
                                        PurchaseOutcome.Cancelled -> statusBanner = "Purchase cancelled."
                                        is PurchaseOutcome.Error -> statusBanner = result.message
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Unlock Kingdom Pass (${localizedPrice ?: ProductIds.KINGDOM_PASS_LIFETIME})", fontWeight = FontWeight.Bold)
                        }
                        if (isDebuggable) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = {
                                    progressRepo.setKingdomPassUnlocked(true)
                                    statusBanner = "Dev Preview: Kingdom Pass unlocked locally."
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Unlock Pass (Dev Preview)")
                            }
                        }
                    } else if (isDebuggable) {
                        OutlinedButton(
                            onClick = {
                                progressRepo.setKingdomPassUnlocked(false)
                                statusBanner = "Dev Preview: Reset to Free tier."
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Reset Pass (Dev Preview)")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FilledTonalButton(
                        onClick = {
                            scope.launch {
                                val restored = billingGateway.restorePurchases()
                                statusBanner = if (restored) {
                                    "Kingdom Pass restored!"
                                } else {
                                    "No previous Kingdom Pass purchase found."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Restore Purchases")
                    }

                    if (statusBanner != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = statusBanner!!,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Privacy & Kid-Safety Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.2f)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Privacy & Kid-Safety", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "• 100% offline-first local storage (${progress.totalStars} stars saved on device).\n" +
                            "• Zero third-party ads, zero tracking SDKs, AD_ID permission removed.\n" +
                            "• Cloud Sync (Google Play Games Saved Games): ${if (LocalOnlyCloudSyncProvider.isAvailable) "Active" else "Local-only in v1.0 (Families Policy safe)"}.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
