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

class ComprasRecorrentesActivity : AppCompatActivity() {

    private lateinit var containerListasRecorrentes: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(
            if (DadosListaCompras.temaEscuroAtivo(this)) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_compras_recorrentes)

        findViewById<Button>(R.id.btnVoltar).setOnClickListener { finish() }
        containerListasRecorrentes = findViewById(R.id.containerListasRecorrentes)
    }

    override fun onResume() {
        super.onResume()
        renderizarListasRecorrentes()
    }

    private fun renderizarListasRecorrentes() {
        containerListasRecorrentes.removeAllViews()
        val listas = DadosListaCompras.listarUltimasListas(this)
        val density = resources.displayMetrics.density
        val corTexto = androidx.core.content.ContextCompat.getColor(this, R.color.texto_app)
        val corSecundario = androidx.core.content.ContextCompat.getColor(this, R.color.texto_secundario)

        if (listas.isEmpty()) {
            containerListasRecorrentes.addView(TextView(this).apply {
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
                background = androidx.core.content.ContextCompat.getDrawable(this@ComprasRecorrentesActivity, R.drawable.bg_item_produto)
                elevation = 3f
                setPadding((16 * density).toInt(), (16 * density).toInt(), (16 * density).toInt(), (16 * density).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (16 * density).toInt() }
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
                textSize = 16f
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
                val categoria = DadosListaCompras.buscarCategoriaPorId(this, item.categoria)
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

            // Linha de ações: Adicionar lista + apagar (bolinha), lado a lado
            val linhaAcoes = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = (12 * density).toInt() }
            }

            linhaAcoes.addView(Button(this).apply {
                text = "➕ Adicionar lista"
                isAllCaps = false
                setTextColor(android.graphics.Color.WHITE)
                background = androidx.core.content.ContextCompat.getDrawable(this@ComprasRecorrentesActivity, R.drawable.bg_botao_primario)
                elevation = 0f
                stateListAnimator = null
                layoutParams = LinearLayout.LayoutParams(
                    0, (52 * density).toInt(), 1f
                ).apply { marginEnd = (10 * density).toInt() }
                setOnClickListener {
                    val (adicionados, jaExistiam) = DadosListaCompras.carregarListaSalvaNaAtiva(this@ComprasRecorrentesActivity, listaSalva)
                    val mensagem = when {
                        adicionados == 0 -> "Todos os itens já estavam na lista — nada novo adicionado."
                        jaExistiam == 0 -> "$adicionados ${if (adicionados == 1) "item adicionado" else "itens adicionados"} à lista!"
                        else -> "$adicionados novo(s) adicionado(s), $jaExistiam já estavam na lista."
                    }
                    Toast.makeText(this@ComprasRecorrentesActivity, mensagem, Toast.LENGTH_LONG).show()
                    finish()
                }
            })

            linhaAcoes.addView(Button(this).apply {
                text = "🗑️"
                textSize = 16f
                includeFontPadding = false
                background = androidx.core.content.ContextCompat.getDrawable(this@ComprasRecorrentesActivity, R.drawable.bg_botao_circular)
                elevation = 0f
                stateListAnimator = null
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams((52 * density).toInt(), (52 * density).toInt())
                setOnClickListener {
                    androidx.appcompat.app.AlertDialog.Builder(this@ComprasRecorrentesActivity)
                        .setTitle("Apagar lista salva")
                        .setMessage("Remover \"${listaSalva.dataCriacao}\" de Compras Recorrentes?")
                        .setPositiveButton("Apagar") { _, _ ->
                            val backupListas = DadosListaCompras.listarUltimasListas(this@ComprasRecorrentesActivity)
                            DadosListaCompras.removerListaSalva(this@ComprasRecorrentesActivity, listaSalva.id)
                            renderizarListasRecorrentes()

                            com.google.android.material.snackbar.Snackbar
                                .make(containerListasRecorrentes, "Lista removida", com.google.android.material.snackbar.Snackbar.LENGTH_LONG)
                                .setAction("Desfazer") {
                                    DadosListaCompras.salvarUltimasListas(this@ComprasRecorrentesActivity, backupListas)
                                    renderizarListasRecorrentes()
                                }
                                .show()
                        }
                        .setNegativeButton("Cancelar", null)
                        .show()
                }
            })

            card.addView(linhaAcoes)

            containerListasRecorrentes.addView(card)
        }
    }
}
