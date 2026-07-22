package com.example.listadecompras

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate

class AdicionarItemActivity : AppCompatActivity() {

    private lateinit var categoriaSelecionadaId: String
    private var quantidade: Int = 1

    private lateinit var gridCategorias: LinearLayout
    private lateinit var txtQuantidade: TextView
    private lateinit var edtNomeItem: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(
            if (DadosListaCompras.temaEscuroAtivo(this)) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_adicionar_item)

        categoriaSelecionadaId = DadosListaCompras.listarTodasCategorias(this).first().id

        findViewById<Button>(R.id.btnVoltar).setOnClickListener { finish() }

        edtNomeItem = findViewById(R.id.edtNomeItem)
        gridCategorias = findViewById(R.id.gridCategorias)
        txtQuantidade = findViewById(R.id.txtQuantidade)

        val btnTema = findViewById<Button>(R.id.btnTema)
        btnTema.text = if (DadosListaCompras.temaEscuroAtivo(this)) "☀️" else "🌙"
        btnTema.setOnClickListener {
            val novoEstado = !DadosListaCompras.temaEscuroAtivo(this)
            DadosListaCompras.setTemaEscuro(this, novoEstado)
            AppCompatDelegate.setDefaultNightMode(
                if (novoEstado) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
            recreate()
        }

        montarGridCategorias()

        findViewById<Button>(R.id.btnMenos).setOnClickListener {
            quantidade = (quantidade - 1).coerceAtLeast(1)
            txtQuantidade.text = quantidade.toString()
        }
        findViewById<Button>(R.id.btnMais).setOnClickListener {
            quantidade += 1
            txtQuantidade.text = quantidade.toString()
        }

        findViewById<Button>(R.id.btnAdicionarALista).setOnClickListener {
            adicionarItemEFechar()
        }

        findViewById<Button>(R.id.btnAdicionarRapido).setOnClickListener {
            adicionarItemEFechar()
        }
    }

    private fun adicionarItemEFechar() {
        val nome = edtNomeItem.text.toString().trim()
        if (nome.isBlank()) {
            Toast.makeText(this, "Digite o que você vai comprar", Toast.LENGTH_SHORT).show()
            return
        }
        DadosListaCompras.adicionarItem(this, nome, categoriaSelecionadaId, quantidade)
        Toast.makeText(this, "\"$nome\" adicionado à lista!", Toast.LENGTH_SHORT).show()
        finish()
    }

    /** Monta a grade 2 colunas com todas as categorias (fixas + personalizadas), destacando a selecionada. */
    private fun montarGridCategorias() {
        gridCategorias.removeAllViews()
        val density = resources.displayMetrics.density
        val corTexto = androidx.core.content.ContextCompat.getColor(this, R.color.texto_app)
        val categorias = DadosListaCompras.listarTodasCategorias(this)

        categorias.chunked(2).forEach { linha ->
            val linhaLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (12 * density).toInt() }
            }

            linha.forEach { categoria ->
                val selecionado = categoria.id == categoriaSelecionadaId
                val chip = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = EstiloUi.fundoCategoria(this@AdicionarItemActivity, categoria.corHex, selecionado)
                    elevation = if (selecionado) 3f else 1f
                    setPadding((16 * density).toInt(), (16 * density).toInt(), (16 * density).toInt(), (16 * density).toInt())
                    layoutParams = LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                    ).apply {
                        if (linha.indexOf(categoria) == 0) marginEnd = (8 * density).toInt()
                        else marginStart = (8 * density).toInt()
                    }
                    setOnClickListener {
                        categoriaSelecionadaId = categoria.id
                        montarGridCategorias()
                    }
                }
                chip.addView(TextView(this).apply {
                    text = categoria.emoji
                    textSize = 21f
                    setPadding(0, 0, (10 * density).toInt(), 0)
                })
                chip.addView(TextView(this).apply {
                    text = categoria.rotulo
                    setTextColor(corTexto)
                    textSize = 14.5f
                    if (selecionado) setTypeface(null, Typeface.BOLD)
                })
                linhaLayout.addView(chip)
            }

            // Preenche o espaço se a linha tiver só 1 item (última linha com número ímpar)
            if (linha.size == 1) {
                linhaLayout.addView(android.view.View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 0, 1f)
                })
            }

            gridCategorias.addView(linhaLayout)
        }
    }
}
