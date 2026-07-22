package com.example.listadecompras

import android.content.Context
import java.io.File

/**
 * Gera e lê o formato TXT (o XLSX fica em ExportadorXlsx.kt, o JSON é feito
 * direto por DadosListaCompras.exportarBackup/importarBackup).
 * O TXT usa um formato simples baseado em colchetes e "|", pra ser legível
 * mas também dar pra importar de volta com confiança.
 */
object ExportadorArquivos {

    data class ConteudoTxt(val itensAtivos: List<ItemSnapshot>, val listasRecorrentes: List<ListaSalva>)

    fun gerarJson(context: Context, itens: List<ItemCompra>): File {
        val pasta = File(context.cacheDir, "backup").apply { mkdirs() }
        val arquivo = File(pasta, "backup_lista_compras.json")
        arquivo.writeText(DadosListaCompras.exportarBackup(context))
        return arquivo
    }

    fun gerarTxt(context: Context, itens: List<ItemCompra>): File {
        val pasta = File(context.cacheDir, "backup").apply { mkdirs() }
        val arquivo = File(pasta, "lista_de_compras.txt")

        val sb = StringBuilder()
        sb.append("LISTA DE COMPRAS\n")
        sb.append("================\n\n")

        val agrupado = itens.groupBy { it.categoria }
        DadosListaCompras.listarTodasCategorias(context).forEach { categoria ->
            val itensCategoria = agrupado[categoria.id] ?: return@forEach
            if (itensCategoria.isEmpty()) return@forEach

            sb.append("[${categoria.emoji} ${categoria.rotulo}]\n")
            itensCategoria.forEach { item ->
                val marcado = if (item.comprado) "x" else " "
                sb.append("[$marcado] ${item.nome} | ${item.quantidade}\n")
            }
            sb.append("\n")
        }

        val listasRecorrentes = DadosListaCompras.listarUltimasListas(context)
        if (listasRecorrentes.isNotEmpty()) {
            sb.append("COMPRAS RECORRENTES\n")
            sb.append("===================\n\n")
            listasRecorrentes.forEach { lista ->
                sb.append("[🛍️ ${lista.dataCriacao}]\n")
                lista.itens.forEach { item ->
                    val categoriaRotulo = DadosListaCompras.buscarCategoriaPorId(context, item.categoria).rotulo
                    sb.append("- ${item.nome} | ${item.quantidade} | $categoriaRotulo\n")
                }
                sb.append("\n")
            }
        }

        arquivo.writeText(sb.toString())
        return arquivo
    }

    /** Lê de volta um .txt gerado por gerarTxt(). */
    fun lerTxt(context: Context, texto: String): ConteudoTxt {
        val categorias = DadosListaCompras.listarTodasCategorias(context)
        val itensAtivos = mutableListOf<ItemSnapshot>()
        val recorrentes = mutableListOf<ListaSalva>()

        var modo = 0 // 0=nada ainda, 1=lista ativa, 2=compras recorrentes
        var categoriaAtualId = Categoria.OUTROS.name
        var dataAtual: String? = null
        var itensDataAtual = mutableListOf<ItemSnapshot>()

        fun finalizarRecorrente() {
            if (dataAtual != null) {
                recorrentes.add(ListaSalva(id = 0L, dataCriacao = dataAtual!!, itens = itensDataAtual.toList()))
            }
            itensDataAtual = mutableListOf()
        }

        texto.lines().forEach { linhaBruta ->
            val linha = linhaBruta.trim()
            when {
                linha == "LISTA DE COMPRAS" -> modo = 1
                linha == "COMPRAS RECORRENTES" -> { finalizarRecorrente(); modo = 2; dataAtual = null }
                linha.startsWith("====") -> { /* linha decorativa, ignora */ }
                linha.isBlank() -> { /* ignora */ }
                modo == 1 && linha.startsWith("[🛍️") -> { /* nunca deveria ocorrer no modo 1 */ }
                modo == 1 && linha.startsWith("[") && !linha.startsWith("[ ]") && !linha.startsWith("[x]") -> {
                    val semColchetes = linha.removePrefix("[").removeSuffix("]").trim()
                    val rotulo = semColchetes.substringAfter(" ", semColchetes)
                    categoriaAtualId = categorias.firstOrNull { it.rotulo == rotulo }?.id ?: Categoria.OUTROS.name
                }
                modo == 1 && (linha.startsWith("[ ]") || linha.startsWith("[x]")) -> {
                    val resto = linha.substringAfter("]").trim()
                    val partes = resto.split("|").map { it.trim() }
                    val nome = partes.getOrNull(0)
                    if (!nome.isNullOrBlank()) {
                        val quantidade = partes.getOrNull(1)?.toIntOrNull() ?: 1
                        itensAtivos.add(ItemSnapshot(nome, categoriaAtualId, quantidade))
                    }
                }
                modo == 2 && linha.startsWith("[🛍️") -> {
                    finalizarRecorrente()
                    dataAtual = linha.removePrefix("[🛍️").removeSuffix("]").trim()
                }
                modo == 2 && linha.startsWith("-") -> {
                    val resto = linha.removePrefix("-").trim()
                    val partes = resto.split("|").map { it.trim() }
                    val nome = partes.getOrNull(0)
                    if (!nome.isNullOrBlank()) {
                        val quantidade = partes.getOrNull(1)?.toIntOrNull() ?: 1
                        val categoriaRotulo = partes.getOrNull(2) ?: ""
                        val categoriaId = categorias.firstOrNull { it.rotulo == categoriaRotulo }?.id ?: Categoria.OUTROS.name
                        itensDataAtual.add(ItemSnapshot(nome, categoriaId, quantidade))
                    }
                }
            }
        }
        finalizarRecorrente()

        return ConteudoTxt(itensAtivos, recorrentes)
    }
}
