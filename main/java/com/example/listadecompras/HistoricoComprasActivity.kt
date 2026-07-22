package com.example.listadecompras

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate

class HistoricoComprasActivity : AppCompatActivity() {

    private lateinit var containerHistorico: LinearLayout
    private lateinit var txtResumo: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(
            if (DadosListaCompras.temaEscuroAtivo(this)) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_historico_compras)

        findViewById<Button>(R.id.btnVoltar).setOnClickListener { finish() }
        containerHistorico = findViewById(R.id.containerHistorico)
        txtResumo = findViewById(R.id.txtResumoHistorico)

        findViewById<Button>(R.id.btnLimparHistorico).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Limpar histórico")
                .setMessage("Isso remove permanentemente todos os itens já comprados do histórico. Continuar?")
                .setPositiveButton("Limpar") { _, _ ->
                    DadosListaCompras.limparHistoricoDeComprados(this)
                    renderizarHistorico()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        renderizarHistorico()
    }

    private fun renderizarHistorico() {
        val comprados = DadosListaCompras.listarComprados(this)
        txtResumo.text = if (comprados.isEmpty()) "Nenhuma compra registrada ainda"
            else "${comprados.size} ${if (comprados.size == 1) "item comprado" else "itens comprados"}"

        containerHistorico.removeAllViews()
        val density = resources.displayMetrics.density
        val corTexto = androidx.core.content.ContextCompat.getColor(this, R.color.texto_app)
        val corSecundario = androidx.core.content.ContextCompat.getColor(this, R.color.texto_secundario)

        if (comprados.isEmpty()) {
            containerHistorico.addView(TextView(this).apply {
                text = "Os itens que você marcar como comprados na lista aparecem aqui, com data e hora. 🕒"
                setTextColor(corTexto)
                alpha = 0.7f
                gravity = Gravity.CENTER
                setPadding(0, (40 * density).toInt(), 0, 0)
            })
            return
        }

        comprados.forEach { item ->
            val categoria = Categoria.porNome(item.categoria)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = androidx.core.content.ContextCompat.getDrawable(this@HistoricoComprasActivity, R.drawable.bg_item_produto)
                setPadding((14 * density).toInt(), (12 * density).toInt(), (10 * density).toInt(), (12 * density).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (10 * density).toInt() }
            }

            row.addView(TextView(this).apply {
                text = categoria.emoji
                textSize = 20f
                setPadding(0, 0, (12 * density).toInt(), 0)
            })

            val coluna = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val rotuloQuantidade = if (item.quantidade > 1) "${item.nome} (${item.quantidade})" else item.nome
            coluna.addView(TextView(this).apply {
                text = rotuloQuantidade
                setTextColor(corTexto)
                setTypeface(null, Typeface.BOLD)
                textSize = 15f
            })
            coluna.addView(TextView(this).apply {
                text = "${categoria.rotulo} • comprado em ${item.dataComprado ?: "--"}"
                setTextColor(corSecundario)
                textSize = 11f
            })
            row.addView(coluna)

            row.addView(TextView(this).apply {
                text = "↩︎"
                textSize = 18f
                setTextColor(corTexto)
                setPadding((10 * density).toInt(), 0, (10 * density).toInt(), 0)
                setOnClickListener {
                    DadosListaCompras.desmarcarComprado(this@HistoricoComprasActivity, item.id)
                    renderizarHistorico()
                }
            })

            containerHistorico.addView(row)
        }
    }
}
