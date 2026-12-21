package com.melow.tidalbridge

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller

class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                // Première mise à jour (ou politique du système) : l'utilisateur doit confirmer.
                @Suppress("DEPRECATION")
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                if (confirm != null) {
                    confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    try { context.startActivity(confirm) } catch (t: Throwable) {
                        IntentLog.add(context, "[MAJ] confirmation impossible en arrière-plan: $t — ouvre l'app et appuie sur « Mettre à jour »")
                    }
                }
            }
            PackageInstaller.STATUS_SUCCESS -> IntentLog.add(context, "[MAJ] installée")
            else -> IntentLog.add(
                context,
                "[MAJ] échec status=$status ${intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}"
            )
        }
    }
}
