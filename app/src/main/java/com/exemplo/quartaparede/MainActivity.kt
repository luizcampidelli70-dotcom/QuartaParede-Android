package com.exemplo.quartaparede

import android.app.Activity
import android.app.WallpaperManager
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast

class MainActivity : Activity() {

    private var elogioAtual: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        elogioAtual = gerarElogioDoPapelDeParede()
        val gameView = PlatformerView(
            context = this,
            elogioPapelDeParede = elogioAtual,
            modoOverlay = false,
            onRevelarHome = { revelarTelaInicialEmbaixo() },
            onFechar = { finish() }
        )
        setContentView(gameView)
    }

    private fun gerarElogioDoPapelDeParede(): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
            return "Uau, gostei demais desse seu papel de parede!"
        }

        val wm = WallpaperManager.getInstance(this)
        val colors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            ?: return "Belo papel de parede! Bem misterioso."

        val primary = colors.primaryColor.toArgb()
        val r = Color.red(primary)
        val g = Color.green(primary)
        val b = Color.blue(primary)
        val luminancia = (0.299 * r + 0.587 * g + 0.114 * b)

        return when {
            luminancia < 70 -> "Uau... esse seu papel de parede escuro tem uma vibe muito estilosa!"
            luminancia > 200 -> "Que papel de parede claro e limpo! Deu ate espaco pra eu respirar."
            b > r && b > g -> "Gostei desse tom azul no fundo. Da pra pular com calma aqui."
            r > g && r > b -> "Olha esses tons quentes no seu papel de parede! Bem vivo."
            else -> "Adorei as cores do seu papel de parede! Otimo gosto."
        }
    }

    private fun revelarTelaInicialEmbaixo() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Toast.makeText(
                this,
                "Ative 'Sobrepor a outros apps' para ver sua tela inicial embaixo do jogo!",
                Toast.LENGTH_LONG
            ).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            return
        }

        // 1. Inicia o jogo como overlay flutuante por cima de tudo
        val serviceIntent = Intent(this, OverlayGameService::class.java).apply {
            putExtra("elogio", elogioAtual)
        }
        startService(serviceIntent)

        // 2. Manda a tela inicial real aparecer EMBAIXO do overlay
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)

        // 3. Fecha apenas a Activity base (o jogo continua rodando no overlay!)
        finish()
    }
}
