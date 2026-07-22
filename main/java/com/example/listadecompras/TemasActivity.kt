package com.example.listadecompras

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * Tela de seleção de tema: mostra um preview de cada um dos 3 temas disponíveis
 * (Claro, Escuro, Azul) e aplica na hora (recreate) o que for escolhido.
 */
class TemasActivity : AppCompatActivity() {

    private data class OpcaoTema(
        val id: String,
        val rotulo: String,
        val emoji: String,
        val corFundo: Int,
        val corCard: Int,
        val corTexto: Int,
        val corPrimaria: Int
    )

    private lateinit var containerTemas: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        EstiloUi.aplicarTemas(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_temas)

        findViewById<Button>(R.id.btnVoltar).setOnClickListener { finish() }
        containerTemas = findViewById(R.id.containerTemas)

        renderizarOpcoes()
    }

    private fun opcoesDisponiveis(): List<OpcaoTema> = listOf(
        OpcaoTema(
            id = DadosListaCompras.TEMA_CLARO,
            rotulo = "Claro",
            emoji = "☀️",
            corFundo = ContextCompat.getColor(this, R.color.fundo_app_claro),
            corCard = ContextCompat.getColor(this, R.color.fundo_card_claro),
            corTexto = ContextCompat.getColor(this, R.color.texto_app_claro),
            corPrimaria = ContextCompat.getColor(this, R.color.color_primary_claro)
        ),
        OpcaoTema(
            id = DadosListaCompras.TEMA_ESCURO,
            rotulo = "Escuro",
            emoji = "🌙",
            corFundo = ContextCompat.getColor(this, R.color.fundo_app_escuro),
            corCard = ContextCompat.getColor(this, R.color.fundo_card_escuro),
            corTexto = ContextCompat.getColor(this, R.color.texto_app_escuro),
            corPrimaria = ContextCompat.getColor(this, R.color.color_primary_escuro)
        ),
        OpcaoTema(
            id = DadosListaCompras.TEMA_AZUL,
            rotulo = "Azul",
            emoji = "🔵",
            corFundo = ContextCompat.getColor(this, R.color.fundo_app_azul),
            corCard = ContextCompat.getColor(this, R.color.fundo_card_azul),
            corTexto = ContextCompat.getColor(this, R.color.texto_app_azul),
            corPrimaria = ContextCompat.getColor(this, R.color.color_primary_azul)
        )
    )

    private fun renderizarOpcoes() {
        containerTemas.removeAllViews()
        val density = resources.displayMetrics.density
        val temaAtual = DadosListaCompras.temaSelecionado(this)
        val corDestaque = run {
            val typedValue = android.util.TypedValue()
            theme.resolveAttribute(R.attr.corDestaqueSelecao, typedValue, true)
            typedValue.data
        }

        opcoesDisponiveis().forEach { opcao ->
            val selecionado = opcao.id == temaAtual

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 18f * density
                    setColor(opcao.corFundo)
                    setStroke(
                        (if (selecionado) 3f else 1.5f).let { (it * density).toInt() },
                        if (selecionado) corDestaque else Color.argb(40, 128, 128, 128)
                    )
                }
                elevation = 2f
                setPadding((18 * density).toInt(), (18 * density).toInt(), (18 * density).toInt(), (18 * density).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (16 * density).toInt() }
                setOnClickListener {
                    if (opcao.id != DadosListaCompras.temaSelecionado(this@TemasActivity)) {
                        DadosListaCompras.setTema(this@TemasActivity, opcao.id)
                        recreate()
                    }
                }
            }

            // Cabeçalho: emoji + nome do tema + check se selecionado
            val headerRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            headerRow.addView(TextView(this).apply {
                text = opcao.emoji
                textSize = 20f
                setPadding(0, 0, (10 * density).toInt(), 0)
            })
            headerRow.addView(TextView(this).apply {
                text = opcao.rotulo
                setTextColor(opcao.corTexto)
                setTypeface(null, Typeface.BOLD)
                textSize = 17f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            if (selecionado) {
                headerRow.addView(TextView(this).apply {
                    text = "✓ Ativo"
                    setTextColor(opcao.corPrimaria)
                    setTypeface(null, Typeface.BOLD)
                    textSize = 13f
                })
            }
            card.addView(headerRow)

            // Prévia: um "card" pequeno simulando o card de categoria + um botão circular
            val previewRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = (14 * density).toInt() }
            }
            previewRow.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 12f * density
                    setColor(opcao.corCard)
                }
                setPadding((12 * density).toInt(), (10 * density).toInt(), (12 * density).toInt(), (10 * density).toInt())
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = (12 * density).toInt()
                }
                addView(TextView(this@TemasActivity).apply {
                    text = "🍞 Alimentos"
                    setTextColor(opcao.corTexto)
                    textSize = 13f
                })
            })
            previewRow.addView(TextView(this).apply {
                text = "＋"
                setTextColor(Color.WHITE)
                textSize = 18f
                gravity = Gravity.CENTER
                includeFontPadding = false
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(opcao.corPrimaria)
                }
                layoutParams = LinearLayout.LayoutParams((42 * density).toInt(), (42 * density).toInt())
            })
            card.addView(previewRow)

            containerTemas.addView(card)
        }
    }
}
