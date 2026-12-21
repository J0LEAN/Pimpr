package com.pimpr.app.launcher

import android.content.Context
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.pimpr.app.services

private fun chooseByHand(context: Context) {
    HomeRole.openChooser(context)
    Toast.makeText(context, "Choisis Pimpr dans la liste des écrans d'accueil", Toast.LENGTH_LONG).show()
}

/** Demande à Android de faire de Pimpr l'écran d'accueil ; l'utilisateur confirme dans une fenêtre système. */
@Composable
fun rememberBecomeHome(): () -> Unit {
    val context = LocalContext.current
    var askedAt by remember { mutableLongStateOf(0L) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // Après deux refus, Android répond non sans rien montrer : on passe alors par les réglages.
        if (!HomeRole.isHeld(context) && SystemClock.elapsedRealtime() - askedAt < 700L) chooseByHand(context)
    }
    return {
        val intent = HomeRole.requestIntent(context)
        askedAt = SystemClock.elapsedRealtime()
        if (intent == null || runCatching { ask.launch(intent) }.isFailure) chooseByHand(context)
    }
}

/** Proposé une seule fois, à la première ouverture. Le même choix reste ensuite dans les réglages de Pimpr. */
@Composable
fun LauncherIntro() {
    val context = LocalContext.current
    val store = context.services.launcher
    var open by remember { mutableStateOf(!store.introSeen && !HomeRole.isHeld(context)) }
    val become = rememberBecomeHome()
    fun close() { store.introSeen = true; open = false }
    if (open) AlertDialog(
        onDismissRequest = ::close,
        title = { Text("Essayer Pimpr comme écran d'accueil ?") },
        text = { Text("Toutes tes applis prennent les icônes du thème, sans rien déplacer. Ton écran d'accueil actuel reste intact : pour le retrouver, fais un appui long sur l'accueil de Pimpr, puis « Revenir à mon ancien écran d'accueil ».") },
        confirmButton = { TextButton({ close(); become() }) { Text("Essayer") } },
        dismissButton = { TextButton(::close) { Text("Plus tard") } },
    )
}
