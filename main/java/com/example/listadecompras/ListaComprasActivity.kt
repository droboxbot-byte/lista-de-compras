package com.example.listadecompras

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate

class ListaComprasActivity : AppCompatActivity() {

    private lateinit var txtContagemGrande: TextView
    private lateinit var containerCategorias: LinearLayout
    private lateinit var barraPreenchida: android.view.View
    private lateinit var barraRestante: android.view.View
    private lateinit var edtPesquisar: EditText

    private var filtroAtual: String = ""

    private var autoScrollHandler: android.os.Handler? = null
    private var autoScrollRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(
            if (DadosListaCompras.temaEscuroAtivo(this)) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lista_compras)

        txtContagemGrande = findViewById(R.id.txtContagemGrande)
        containerCategorias = findViewById(R.id.containerCategorias)
        barraPreenchida = findViewById(R.id.barraPreenchida)
        barraRestante = findViewById(R.id.barraRestante)
        edtPesquisar = findViewById(R.id.edtPesquisar)

        edtPesquisar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filtroAtual = s?.toString().orEmpty()
                renderizarLista()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        findViewById<Button>(R.id.btnAdicionarItem).setOnClickListener {
            startActivity(Intent(this, AdicionarItemActivity::class.java))
        }

        findViewById<LinearLayout>(R.id.btnFooterRecorrentes).setOnClickListener {
            startActivity(Intent(this, ComprasRecorrentesActivity::class.java))
        }

        findViewById<LinearLayout>(R.id.btnFooterApagar).setOnClickListener {
            if (DadosListaCompras.listarItens(this).isEmpty()) {
                Toast.makeText(this, "Sua lista já está vazia! Toque no ➕ pra começar a criar a sua 🛒", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            AlertDialog.Builder(this)
                .setTitle("Apagar lista")
                .setMessage("Isso remove todos os itens da lista atual (comprados ou não). Continuar?")
                .setPositiveButton("Apagar") { _, _ ->
                    val backup = DadosListaCompras.listarItens(this)
                    DadosListaCompras.apagarListaAtiva(this)
                    renderizarLista()

                    com.google.android.material.snackbar.Snackbar
                        .make(containerCategorias, "Lista apagada", com.google.android.material.snackbar.Snackbar.LENGTH_LONG)
                        .setAction("Desfazer") {
                            DadosListaCompras.salvarItens(this, backup)
                            renderizarLista()
                        }
                        .show()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        findViewById<LinearLayout>(R.id.btnFooterConfiguracoes).setOnClickListener {
            startActivity(Intent(this, ConfiguracoesActivity::class.java))
        }

        configurarAutoScrollDuranteArrasto()
    }

    override fun onResume() {
        super.onResume()
        // O tema pode ter mudado na tela de Configurações > Temas
        AppCompatDelegate.setDefaultNightMode(
            if (DadosListaCompras.temaEscuroAtivo(this)) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        renderizarLista()
    }

    /**
     * Enquanto o item está sendo arrastado, se ele chegar perto do topo ou do fundo da
     * tela, a lista rola sozinha na direção — assim dá pra alcançar categorias que
     * estejam fora da área visível numa lista grande.
     */
    private fun configurarAutoScrollDuranteArrasto() {
        val rootLista = findViewById<LinearLayout>(R.id.rootLista)
        val scrollLista = findViewById<android.widget.ScrollView>(R.id.scrollLista)
        val margem = 100 * resources.displayMetrics.density

        rootLista.setOnDragListener { root, event ->
            when (event.action) {
                android.view.DragEvent.ACTION_DRAG_LOCATION -> {
                    when {
                        event.y < margem -> iniciarAutoScroll(scrollLista, -1)
                        event.y > root.height - margem -> iniciarAutoScroll(scrollLista, 1)
                        else -> pararAutoScroll()
                    }
                    true
                }
                android.view.DragEvent.ACTION_DRAG_ENDED, android.view.DragEvent.ACTION_DROP -> {
                    pararAutoScroll()
                    true
                }
                else -> true
            }
        }
    }

    private fun iniciarAutoScroll(scrollView: android.widget.ScrollView, direcao: Int) {
        if (autoScrollRunnable != null) return // já está rolando
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        autoScrollHandler = handler
        val runnable = object : Runnable {
            override fun run() {
                scrollView.scrollBy(0, direcao * 16)
                handler.postDelayed(this, 16)
            }
        }
        autoScrollRunnable = runnable
        handler.post(runnable)
    }

    private fun pararAutoScroll() {
        autoScrollRunnable?.let { autoScrollHandler?.removeCallbacks(it) }
        autoScrollRunnable = null
    }

    private fun renderizarLista() {
        val todos = DadosListaCompras.listarItens(this)
        val totalComprados = todos.count { it.comprado }
        val totalGeral = todos.size

        txtContagemGrande.text = "$totalComprados/$totalGeral"

        val preenchidoParams = barraPreenchida.layoutParams as LinearLayout.LayoutParams
        val restanteParams = barraRestante.layoutParams as LinearLayout.LayoutParams
        if (totalGeral == 0) {
            // Lista vazia: barra 100% "vazia" (nada preenchido), não um meio-a-meio artificial
            preenchidoParams.weight = 0f
            restanteParams.weight = 1f
        } else {
            preenchidoParams.weight = totalComprados.toFloat()
            restanteParams.weight = (totalGeral - totalComprados).toFloat()
        }
        barraPreenchida.layoutParams = preenchidoParams
        barraRestante.layoutParams = restanteParams

        // Filtro de pesquisa: só itens ativos cujo nome contém o texto digitado
        val ativos = todos.filterNot { it.comprado }
            .filter { filtroAtual.isBlank() || it.nome.contains(filtroAtual, ignoreCase = true) }

        containerCategorias.removeAllViews()
        val corTexto = corTextoAtual()
        val density = resources.displayMetrics.density

        if (ativos.isEmpty()) {
            containerCategorias.addView(TextView(this).apply {
                text = when {
                    filtroAtual.isNotBlank() -> "Nenhum item encontrado pra \"$filtroAtual\" 🔍"
                    totalGeral == 0 -> "Sua lista está vazia. Toque no ＋ pra começar! 🛒"
                    else -> "Tudo comprado! ✅ Veja Compras Recorrentes ou adicione mais itens."
                }
                setTextColor(corTexto)
                alpha = 0.7f
                gravity = Gravity.CENTER
                setPadding(0, (40 * density).toInt(), 0, 0)
            })
            return
        }

        val agrupado = ativos.groupBy { it.categoria }
        DadosListaCompras.listarTodasCategorias(this).forEach { categoria ->
            val itensDaCategoria = agrupado[categoria.id] ?: return@forEach
            if (itensDaCategoria.isEmpty()) return@forEach

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = EstiloUi.fundoCategoria(this@ListaComprasActivity, categoria.corHex)
                elevation = 3f
                setPadding((16 * density).toInt(), (16 * density).toInt(), (16 * density).toInt(), (16 * density).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (18 * density).toInt() }
            }

            val headerRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            headerRow.addView(TextView(this).apply {
                text = categoria.emoji
                textSize = 19f
                setPadding(0, 0, (10 * density).toInt(), 0)
            })
            headerRow.addView(TextView(this).apply {
                text = categoria.rotulo
                setTextColor(corTexto)
                setTypeface(null, Typeface.BOLD)
                textSize = 16f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            headerRow.addView(TextView(this).apply {
                text = "0/${itensDaCategoria.size}"
                setTextColor(Color.WHITE)
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                background = EstiloUi.pilulaCategoria(this@ListaComprasActivity, categoria.corHex)
                setPadding((13 * density).toInt(), (5 * density).toInt(), (13 * density).toInt(), (5 * density).toInt())
            })
            card.addView(headerRow)

            // Área de soltar (drop target): destaca a categoria quando um item está sendo
            // arrastado por cima dela, e move o item pra cá ao soltar.
            card.setOnDragListener { view, event ->
                when (event.action) {
                    android.view.DragEvent.ACTION_DRAG_STARTED -> true
                    android.view.DragEvent.ACTION_DRAG_ENTERED -> {
                        view.alpha = 0.6f
                        true
                    }
                    android.view.DragEvent.ACTION_DRAG_EXITED -> {
                        view.alpha = 1f
                        true
                    }
                    android.view.DragEvent.ACTION_DROP -> {
                        view.alpha = 1f
                        val idArrastado = event.localState as? Long
                        if (idArrastado != null) {
                            DadosListaCompras.moverItemParaCategoria(this, idArrastado, categoria.id)
                            Toast.makeText(this, "Movido para ${categoria.emoji} ${categoria.rotulo}", Toast.LENGTH_SHORT).show()
                            renderizarLista()
                        }
                        true
                    }
                    android.view.DragEvent.ACTION_DRAG_ENDED -> {
                        view.alpha = 1f
                        true
                    }
                    else -> true
                }
            }

            itensDaCategoria.forEach { item ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = androidx.core.content.ContextCompat.getDrawable(this@ListaComprasActivity, R.drawable.bg_item_produto)
                    elevation = 1.5f
                    setPadding((14 * density).toInt(), (12 * density).toInt(), (14 * density).toInt(), (12 * density).toInt())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = (12 * density).toInt() }
                }

                val checkbox = CheckBox(this).apply {
                    isChecked = false
                    setOnCheckedChangeListener { _, marcado ->
                        if (marcado) {
                            DadosListaCompras.alternarComprado(this@ListaComprasActivity, item.id)
                            // Se essa era a última coisa que faltava, a compra terminou:
                            // guarda como uma das "Compras Recorrentes" e zera o histórico.
                            val aindaFaltaAlgo = DadosListaCompras.listarItens(this@ListaComprasActivity).any { !it.comprado }
                            if (!aindaFaltaAlgo) {
                                DadosListaCompras.finalizarListaAtual(this@ListaComprasActivity)
                            }
                            renderizarLista()
                        }
                    }
                }
                row.addView(checkbox)

                val rotuloQuantidade = if (item.quantidade > 1) "${item.nome} (${item.quantidade})" else item.nome
                row.addView(TextView(this).apply {
                    text = rotuloQuantidade
                    setTextColor(corTexto)
                    textSize = 15f
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })

                // ✕ pequeno pra apagar diretamente (o toque longo agora é usado pra arrastar)
                row.addView(TextView(this).apply {
                    text = "✕"
                    textSize = 15f
                    alpha = 0.5f
                    setTextColor(corTexto)
                    setPadding((10 * density).toInt(), 0, (4 * density).toInt(), 0)
                    setOnClickListener { confirmarRemocao(item.id, item.nome) }
                })

                // Segurar o item inicia o arrastar-e-soltar pra mover de categoria
                row.setOnLongClickListener { view ->
                    view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                    val sombra = View.DragShadowBuilder(view)
                    view.startDragAndDrop(
                        android.content.ClipData.newPlainText("item_id", item.id.toString()),
                        sombra,
                        item.id,
                        0
                    )
                    true
                }

                card.addView(row)
            }

            containerCategorias.addView(card)
        }
    }

    private fun confirmarRemocao(id: Long, nome: String) {
        AlertDialog.Builder(this)
            .setTitle("Remover item")
            .setMessage("Remover \"$nome\" da lista?")
            .setPositiveButton("Remover") { _, _ ->
                val itemRemovido = DadosListaCompras.listarItens(this).firstOrNull { it.id == id }
                DadosListaCompras.removerItem(this, id)
                renderizarLista()

                if (itemRemovido != null) {
                    com.google.android.material.snackbar.Snackbar
                        .make(containerCategorias, "\"$nome\" removido", com.google.android.material.snackbar.Snackbar.LENGTH_LONG)
                        .setAction("Desfazer") {
                            val itensAtuais = DadosListaCompras.listarItens(this)
                            itensAtuais.add(itemRemovido)
                            DadosListaCompras.salvarItens(this, itensAtuais)
                            renderizarLista()
                        }
                        .show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun corTextoAtual(): Int =
        androidx.core.content.ContextCompat.getColor(this, R.color.texto_app)
}
