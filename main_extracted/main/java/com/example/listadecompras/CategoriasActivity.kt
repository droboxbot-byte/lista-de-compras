package com.example.listadecompras

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate

class CategoriasActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout

    private val paletaCores = listOf(
        "#FF8F00", "#29B6F6", "#43A047", "#E53935", "#7E57C2",
        "#EC407A", "#26A69A", "#8D6E63", "#5C6BC0", "#FFB300"
    )
    private var corEscolhida = paletaCores.first()

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(
            if (DadosListaCompras.temaEscuroAtivo(this)) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_categorias)

        findViewById<Button>(R.id.btnVoltar).setOnClickListener { finish() }
        container = findViewById(R.id.containerCategoriasInfo)

        findViewById<Button>(R.id.btnNovaCategoria).setOnClickListener {
            mostrarDialogoCategoria(categoriaExistente = null)
        }

        renderizarCategorias()
    }

    override fun onResume() {
        super.onResume()
        renderizarCategorias()
    }

    private fun renderizarCategorias() {
        container.removeAllViews()
        val density = resources.displayMetrics.density
        val corTexto = androidx.core.content.ContextCompat.getColor(this, R.color.texto_app)

        DadosListaCompras.listarTodasCategorias(this).forEach { categoria ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = EstiloUi.fundoCategoria(this@CategoriasActivity, categoria.corHex)
                elevation = 2f
                setPadding((16 * density).toInt(), (16 * density).toInt(), (16 * density).toInt(), (16 * density).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (14 * density).toInt() }
                setOnClickListener { mostrarDialogoCategoria(categoriaExistente = categoria) }
            }
            row.addView(TextView(this).apply {
                text = categoria.emoji
                textSize = 22f
                setPadding(0, 0, (14 * density).toInt(), 0)
            })
            row.addView(TextView(this).apply {
                text = categoria.rotulo
                setTextColor(corTexto)
                setTypeface(null, Typeface.BOLD)
                textSize = 16f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(TextView(this).apply {
                text = "✏️"
                textSize = 15f
                alpha = 0.6f
                setPadding((6 * density).toInt(), 0, (10 * density).toInt(), 0)
            })
            row.addView(TextView(this).apply {
                text = "✕"
                textSize = 17f
                setTextColor(corTexto)
                alpha = 0.7f
                setPadding((6 * density).toInt(), 0, 0, 0)
                setOnClickListener { confirmarRemocaoCategoria(categoria) }
            })

            container.addView(row)
        }
    }

    private fun confirmarRemocaoCategoria(categoria: CategoriaInfo) {
        AlertDialog.Builder(this)
            .setTitle("Apagar categoria")
            .setMessage("Apagar \"${categoria.emoji} ${categoria.rotulo}\"? Itens que estiverem nela vão pra outra categoria existente.")
            .setPositiveButton("Apagar") { _, _ ->
                val removeu = DadosListaCompras.removerCategoria(this, categoria.id)
                if (removeu) {
                    renderizarCategorias()
                    Toast.makeText(this, "Categoria removida", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Precisa sobrar pelo menos uma categoria", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    /** Diálogo pra criar OU editar uma categoria: emoji (digite pelo teclado, que já tem o
     * seletor de emojis do WhatsApp/Gboard embutido), nome, e uma cor de destaque.
     * Se categoriaExistente for null, cria uma nova; senão, edita a que foi passada. */
    private fun mostrarDialogoCategoria(categoriaExistente: CategoriaInfo?) {
        corEscolhida = categoriaExistente?.corHex ?: paletaCores.first()
        val density = resources.displayMetrics.density

        val edtEmoji = EditText(this).apply {
            hint = "Emoji (toque no ícone 😀 do teclado)"
            textSize = 20f
            gravity = Gravity.CENTER
            setText(categoriaExistente?.emoji ?: "")
        }
        val edtNome = EditText(this).apply {
            hint = "Nome da categoria"
            inputType = InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setText(categoriaExistente?.rotulo ?: "")
        }

        val linhaCores = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val bolinhasCor = mutableListOf<LinearLayout>()

        fun atualizarSelecaoCor() {
            bolinhasCor.forEach { bolinha ->
                val corHex = bolinha.tag as String
                val selecionada = corHex == corEscolhida
                (bolinha.background as GradientDrawable).setStroke(
                    (if (selecionada) 3 else 0) * density.toInt(), Color.WHITE
                )
                bolinha.alpha = if (selecionada) 1f else 0.55f
            }
        }

        paletaCores.forEach { corHex ->
            val bolinha = LinearLayout(this).apply {
                tag = corHex
                layoutParams = LinearLayout.LayoutParams((32 * density).toInt(), (32 * density).toInt()).apply {
                    marginEnd = (8 * density).toInt()
                    topMargin = (4 * density).toInt()
                    bottomMargin = (4 * density).toInt()
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(corHex))
                }
                setOnClickListener {
                    corEscolhida = corHex
                    atualizarSelecaoCor()
                }
            }
            bolinhasCor.add(bolinha)
            linhaCores.addView(bolinha)
        }
        atualizarSelecaoCor()

        val containerDialogo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val paddingPx = (20 * density).toInt()
            setPadding(paddingPx, 16, paddingPx, 0)
            addView(edtEmoji)
            addView(edtNome.apply { (layoutParams as? LinearLayout.LayoutParams)?.topMargin = (14 * density).toInt() })
            addView(TextView(this@CategoriasActivity).apply {
                text = "Cor de destaque:"
                setPadding(0, (18 * density).toInt(), 0, (8 * density).toInt())
            })
            addView(linhaCores)
        }

        val builder = AlertDialog.Builder(this)
            .setTitle(if (categoriaExistente == null) "➕ Nova categoria" else "✏️ Editar categoria")
            .setView(containerDialogo)
            .setNegativeButton("Cancelar", null)

        builder.setPositiveButton(if (categoriaExistente == null) "Criar" else "Salvar") { _, _ ->
            val emoji = edtEmoji.text.toString().trim()
            val nome = edtNome.text.toString().trim()
            if (emoji.isBlank() || nome.isBlank()) {
                Toast.makeText(this, "Preencha o emoji e o nome da categoria", Toast.LENGTH_SHORT).show()
                return@setPositiveButton
            }
            if (categoriaExistente == null) {
                DadosListaCompras.adicionarCategoria(this, emoji, nome, corEscolhida)
                Toast.makeText(this, "Categoria \"$emoji $nome\" criada!", Toast.LENGTH_SHORT).show()
            } else {
                DadosListaCompras.editarCategoria(this, categoriaExistente.id, emoji, nome, corEscolhida)
                Toast.makeText(this, "Categoria atualizada!", Toast.LENGTH_SHORT).show()
            }
            renderizarCategorias()
        }

        builder.show()
    }
}
