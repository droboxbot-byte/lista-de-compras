package com.example.listadecompras

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate

class UltimasComprasActivity : AppCompatActivity() {

    private lateinit var containerUltimasListas: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(
            if (DadosListaCompras.temaEscuroAtivo(this)) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ultimas_compras)

        findViewById<Button>(R.id.btnVoltar).setOnClickListener { finish() }
        containerUltimasListas = findViewById(R.id.containerUltimasListas)
    }

    override fun onResume() {
        super.onResume()
        renderizarUltimasListas()
    }

    private fun renderizarUltimasListas() {
        containerUltimasListas.removeAllViews()
        val listas = DadosListaCompras.listarUltimasListas(this)
        val density = resources.displayMetrics.density
        val corTexto = androidx.core.content.ContextCompat.getColor(this, R.color.texto_app)
        val corSecundario = androidx.core.content.ContextCompat.getColor(this, R.color.texto_secundario)

        if (listas.isEmpty()) {
            containerUltimasListas.addView(TextView(this).apply {
                text = "Quando você terminar uma compra (marcar todos os itens), ela aparece aqui automaticamente. 🛍️"
                setTextColor(corTexto)
                alpha = 0.7f
                gravity = Gravity.CENTER
                setPadding(0, (40 * density).toInt(), 0, 0)
            })
            return
        }

        listas.forEach { listaSalva ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = androidx.core.content.ContextCompat.getDrawable(this@UltimasComprasActivity, R.drawable.bg_item_produto)
                setPadding((14 * density).toInt(), (14 * density).toInt(), (14 * density).toInt(), (14 * density).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (14 * density).toInt() }
            }

            // Cabeçalho do card: data + quantidade de itens
            val headerRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val colunaInfo = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            colunaInfo.addView(TextView(this).apply {
                text = "🛍️ ${listaSalva.dataCriacao}"
                setTextColor(corTexto)
                setTypeface(null, Typeface.BOLD)
                textSize = 15f
            })
            val nomesPreview = listaSalva.itens.joinToString(", ") { it.nome }
            colunaInfo.addView(TextView(this).apply {
                text = "${listaSalva.itens.size} itens • $nomesPreview"
                setTextColor(corSecundario)
                textSize = 12f
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
            })
            headerRow.addView(colunaInfo)
            card.addView(headerRow)

            // Container de prévia (expande/recolhe ao tocar no card)
            val containerPreview = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                visibility = View.GONE
                setPadding(0, (10 * density).toInt(), 0, 0)
            }
            listaSalva.itens.forEach { item ->
                val categoria = Categoria.porNome(item.categoria)
                containerPreview.addView(TextView(this).apply {
                    text = "${categoria.emoji} ${item.nome}" + if (item.quantidade > 1) " (${item.quantidade})" else ""
                    setTextColor(corTexto)
                    textSize = 13f
                    setPadding(0, (3 * density).toInt(), 0, (3 * density).toInt())
                })
            }
            card.addView(containerPreview)

            card.setOnClickListener {
                containerPreview.visibility = if (containerPreview.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }

            // Botão de recarregar essa lista na lista ativa
            card.addView(Button(this).apply {
                text = "➕ Adicionar lista"
                isAllCaps = false
                setTextColor(android.graphics.Color.WHITE)
                background = androidx.core.content.ContextCompat.getDrawable(this@UltimasComprasActivity, R.drawable.bg_botao_primario)
                elevation = 0f
                stateListAnimator = null
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, (46 * density).toInt()
                ).apply { topMargin = (12 * density).toInt() }
                setOnClickListener {
                    DadosListaCompras.carregarListaSalvaNaAtiva(this@UltimasComprasActivity, listaSalva)
                    Toast.makeText(this@UltimasComprasActivity, "Lista recarregada! Veja na tela principal.", Toast.LENGTH_SHORT).show()
                    finish()
                }
            })

            containerUltimasListas.addView(card)
        }
    }
}
