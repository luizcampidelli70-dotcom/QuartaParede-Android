package com.exemplo.quartaparede

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

class PlatformerView(
    context: Context,
    private val elogioPapelDeParede: String,
    private val modoOverlay: Boolean,
    private val onRevelarHome: () -> Unit,
    private val onFechar: () -> Unit
) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 40f
        textAlign = Paint.Align.CENTER
    }

    private var playerX = 120f
    private var playerY = 600f
    private val playerSize = 64f
    private var velX = 0f
    private var velY = 0f
    private var noChao = false

    private val gravidade = 1.6f
    private val forcaPulo = -28f
    private val velocidade = 12f

    private var movendoEsq = false
    private var movendoDir = false

    private var alphaFundoFalso = if (modoOverlay) 0 else 255
    private var paredeQuebrada = modoOverlay
    private var mostrouElogio = modoOverlay
    private var homeAcionada = modoOverlay
    private var mensagemAtual = if (modoOverlay) {
        "Haha! Agora eu estou em cima da sua tela inicial real!"
    } else {
        "Pule ate o bloco brilhante para quebrar a parede!"
    }

    private val plataformas = mutableListOf<RectF>()
    private var blocoParede = RectF()
    private var portalHome = RectF()
    private var inicializado = false

    private var btnEsq = RectF()
    private var btnDir = RectF()
    private var btnPulo = RectF()
    private var btnFechar = RectF()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (!inicializado) {
            val chaoY = h * 0.72f
            plataformas.clear()
            plataformas.add(RectF(0f, chaoY, w.toFloat(), chaoY + 48f))
            plataformas.add(RectF(w * 0.15f, chaoY - 190f, w * 0.48f, chaoY - 150f))
            plataformas.add(RectF(w * 0.52f, chaoY - 360f, w * 0.88f, chaoY - 320f))

            blocoParede = RectF(w * 0.25f, chaoY - 270f, w * 0.38f, chaoY - 190f)
            portalHome = RectF(w * 0.72f, chaoY - 470f, w * 0.82f, chaoY - 360f)

            playerX = 80f
            playerY = chaoY - playerSize

            val btnSize = w * 0.18f
            val btnY = h - btnSize - 60f
            btnEsq = RectF(40f, btnY, 40f + btnSize, btnY + btnSize)
            btnDir = RectF(70f + btnSize, btnY, 70f + btnSize * 2f, btnY + btnSize)
            btnPulo = RectF(w - btnSize - 40f, btnY, w - 40f, btnY + btnSize)
            btnFechar = RectF(w - 110f, 95f, w - 50f, 155f)
            inicializado = true
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        atualizarFisica()

        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        if (alphaFundoFalso > 0) {
            paint.color = Color.argb(alphaFundoFalso, 20, 20, 35)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        }

        // Plataformas
        paint.color = if (paredeQuebrada) Color.argb(210, 45, 55, 72) else Color.rgb(65, 75, 100)
        for (p in plataformas) {
            canvas.drawRoundRect(p, 16f, 16f, paint)
        }

        // Bloco da quarta parede
        if (!paredeQuebrada) {
            paint.color = Color.rgb(255, 193, 7)
            canvas.drawRoundRect(blocoParede, 12f, 12f, paint)
            textPaint.color = Color.BLACK
            textPaint.textSize = 36f
            canvas.drawText("!", blocoParede.centerX(), blocoParede.centerY() + 12f, textPaint)
        }

        // Portal para a tela inicial real (so aparece antes do overlay)
        if (!modoOverlay) {
            paint.color = if (paredeQuebrada) Color.rgb(76, 175, 80) else Color.argb(90, 76, 175, 80)
            canvas.drawRoundRect(portalHome, 20f, 20f, paint)
            textPaint.color = Color.WHITE
            textPaint.textSize = 26f
            canvas.drawText("HOME", portalHome.centerX(), portalHome.centerY() + 8f, textPaint)
        }

        // Jogador
        paint.color = Color.rgb(0, 229, 255)
        canvas.drawRoundRect(playerX, playerY, playerX + playerSize, playerY + playerSize, 14f, 14f, paint)

        // Balao de fala no topo
        paint.color = Color.argb(200, 10, 10, 20)
        canvas.drawRoundRect(40f, 80f, width - 40f, 210f, 24f, 24f, paint)
        textPaint.color = Color.WHITE
        textPaint.textSize = 30f
        desenharTextoQuebrado(canvas, mensagemAtual, width / 2f - 20f, 130f, width - 170f)

        // Botao X para fechar
        if (modoOverlay) {
            paint.color = Color.argb(210, 220, 53, 69)
            canvas.drawRoundRect(btnFechar, 16f, 16f, paint)
            textPaint.color = Color.WHITE
            textPaint.textSize = 32f
            canvas.drawText("X", btnFechar.centerX(), btnFechar.centerY() + 11f, textPaint)
        }

        // Controles de toque
        desenharBotao(canvas, btnEsq, "<")
        desenharBotao(canvas, btnDir, ">")
        desenharBotao(canvas, btnPulo, "PULO")

        postInvalidateOnAnimation()
    }

    private fun atualizarFisica() {
        if (width == 0 || height == 0) return

        velX = when {
            movendoEsq -> -velocidade
            movendoDir -> velocidade
            else -> 0f
        }
        playerX = (playerX + velX).coerceIn(0f, width - playerSize)

        velY += gravidade
        val nextY = playerY + velY
        noChao = false

        val playerRect = RectF(playerX, nextY, playerX + playerSize, nextY + playerSize)
        for (p in plataformas) {
            if (velY >= 0 && playerY + playerSize <= p.top + 20f && RectF.intersects(playerRect, p)) {
                playerY = p.top - playerSize
                velY = 0f
                noChao = true
                break
            }
        }
        if (!noChao) {
            playerY = nextY
        }

        val corpo = RectF(playerX, playerY, playerX + playerSize, playerY + playerSize)

        if (!paredeQuebrada && RectF.intersects(corpo, blocoParede)) {
            paredeQuebrada = true
            mensagemAtual = "Opa... quebrei o fundo do jogo!"
        }

        if (paredeQuebrada && alphaFundoFalso > 0) {
            alphaFundoFalso = (alphaFundoFalso - 5).coerceAtLeast(0)
            if (alphaFundoFalso == 0 && !mostrouElogio) {
                mostrouElogio = true
                mensagemAtual = "$elogioPapelDeParede Agora pula no portal HOME!"
            }
        }

        if (!modoOverlay && paredeQuebrada && !homeAcionada && RectF.intersects(corpo, portalHome)) {
            homeAcionada = true
            mensagemAtual = "Trazendo sua tela inicial para baixo..."
            postDelayed({ onRevelarHome() }, 700L)
        }
    }

    private fun desenharBotao(canvas: Canvas, rect: RectF, label: String) {
        paint.color = Color.argb(140, 255, 255, 255)
        canvas.drawRoundRect(rect, 24f, 24f, paint)
        textPaint.color = Color.BLACK
        textPaint.textSize = 34f
        canvas.drawText(label, rect.centerX(), rect.centerY() + 12f, textPaint)
    }

    private fun desenharTextoQuebrado(canvas: Canvas, texto: String, cx: Float, startY: Float, maxWidth: Float) {
        val palavras = texto.split(" ")
        var linha = ""
        var y = startY
        for (p in palavras) {
            val teste = if (linha.isEmpty()) p else "$linha $p"
            if (textPaint.measureText(teste) > maxWidth) {
                canvas.drawText(linha, cx, y, textPaint)
                linha = p
                y += 38f
            } else {
                linha = teste
            }
        }
        if (linha.isNotEmpty()) {
            canvas.drawText(linha, cx, y, textPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            movendoEsq = false
            movendoDir = false
            return true
        }

        var esq = false
        var dir = false
        for (i in 0 until event.pointerCount) {
            val x = event.getX(i)
            val y = event.getY(i)
            if (modoOverlay && action == MotionEvent.ACTION_DOWN && btnFechar.contains(x, y)) {
                onFechar()
                return true
            }
            if (btnEsq.contains(x, y)) esq = true
            if (btnDir.contains(x, y)) dir = true
            if ((action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) &&
                btnPulo.contains(x, y) && noChao
            ) {
                velY = forcaPulo
                noChao = false
            }
        }
        movendoEsq = esq
        movendoDir = dir
        return true
    }
}
