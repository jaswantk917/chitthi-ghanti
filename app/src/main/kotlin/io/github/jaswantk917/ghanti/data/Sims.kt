package io.github.jaswantk917.ghanti.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import android.util.Log

/** One active SIM card on the device, combining SubscriptionManager metadata with its Telecom PhoneAccountHandle. */
data class ActiveSim(
    /** 1-based SIM slot shown to the user (SIM 1, SIM 2). */
    val slot: Int,
    val subscriptionId: Int,
    val label: String,
    val number: String?,
    val tintArgb: Int,
    val handle: PhoneAccountHandle?,
)

object Sims {
    private const val TAG = "Sims"

    /** Returns active SIM cards sorted by slot index; empty when permission is missing or none are active. */
    @SuppressLint("MissingPermission")
    fun active(context: Context): List<ActiveSim> {
        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            return emptyList()
        }
        return runCatching {
            val subMgr = context.getSystemService(SubscriptionManager::class.java) ?: return emptyList()
            val telecom = context.getSystemService(TelecomManager::class.java)
            val accounts = runCatching { telecom?.callCapablePhoneAccounts.orEmpty() }.getOrDefault(emptyList())
            val infos = subMgr.activeSubscriptionInfoList.orEmpty().sortedBy { it.simSlotIndex }
            infos.mapIndexed { idx, info ->
                val slot = (info.simSlotIndex + 1).coerceAtLeast(1)
                val subId = info.subscriptionId
                val icc = runCatching { info.iccId }.getOrNull().orEmpty()
                val matchedHandle = accounts.firstOrNull { h ->
                    h.id == subId.toString() || (icc.isNotBlank() && h.id.contains(icc, ignoreCase = true))
                } ?: accounts.getOrNull(idx)
                val label = info.displayName?.toString()?.takeIf { it.isNotBlank() }
                    ?: info.carrierName?.toString()?.takeIf { it.isNotBlank() }
                    ?: "SIM $slot"
                @Suppress("DEPRECATION")
                val number = runCatching { info.number?.takeIf { it.isNotBlank() } }.getOrNull()
                ActiveSim(
                    slot = slot,
                    subscriptionId = subId,
                    label = label,
                    number = number,
                    tintArgb = info.iconTint,
                    handle = matchedHandle,
                )
            }
        }.onFailure { Log.w(TAG, "couldn't read active SIMs", it) }.getOrDefault(emptyList())
    }

    /** Matches a CallLog `PHONE_ACCOUNT_ID` to one of [sims]; returns null on single-SIM devices or unknown account. */
    fun match(phoneAccountId: String?, sims: List<ActiveSim>): ActiveSim? {
        if (sims.size <= 1 || phoneAccountId.isNullOrBlank()) return null
        return sims.firstOrNull { sim ->
            sim.handle?.id == phoneAccountId ||
                sim.subscriptionId.toString() == phoneAccountId ||
                phoneAccountId.endsWith(sim.subscriptionId.toString())
        }
    }
}
