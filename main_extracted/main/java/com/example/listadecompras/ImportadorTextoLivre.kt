package com.example.listadecompras

import android.content.Context
import org.json.JSONArray

/**
 * Importa uma lista de itens "solta" (sem estrutura formal) vinda de um arquivo
 * .txt, .csv ou .json qualquer — não precisa ser exportado por este app.
 *
 * Funciona procurando o NOME de qualquer categoria que você já tenha (as que vêm
 * prontas ou as suas próprias, mesmo renomeadas) na sequência de itens. Tudo que
 * aparecer DEPOIS de um nome de categoria entra nela, até achar o próximo. Itens
 * que apareçam ANTES de qualquer categoria (ou se nenhuma bater) vão para uma
 * categoria "📋 Lista de Compras", criada automaticamente na primeira vez que
 * for necessária.
 *
 * Só afeta a lista ativa — nunca mexe em Compras Recorrentes.
 */
object ImportadorTextoLivre {

    private const val MARCADOR_GENERICA = "\u0000GENERICA\u0000"

    /** Retorna (itens adicionados, itens que já existiam e foram ignorados). */
    fun importar(context: Context, texto: String): Pair<Int, Int> {
        val tokens = tokenizar(texto)
        if (tokens.isEmpty()) return 0 to 0

        // Mapa nome-da-categoria (minúsculo) -> id, com as categorias que existem AGORA
        val categoriasPorNome = DadosListaCompras.listarTodasCategorias(context)
            .associateBy { it.rotulo.trim().lowercase() }

        var categoriaAtual: String? = null
        val brutos = mutableListOf<Pair<String, String>>() // nome -> categoriaId (ou marcador)

        tokens.forEach { tokenBruto ->
            val token = tokenBruto.trim()
            if (token.isBlank()) return@forEach

            val categoriaEncontrada = categoriasPorNome[token.lowercase()]
            if (categoriaEncontrada != null) {
                // é o nome de uma categoria, não um item — só muda o "modo atual"
                categoriaAtual = categoriaEncontrada.id
            } else {
                brutos.add(token to (categoriaAtual ?: MARCADOR_GENERICA))
            }
        }

        if (brutos.isEmpty()) return 0 to 0

        val precisaCategoriaGenerica = brutos.any { it.second == MARCADOR_GENERICA }
        val idCategoriaGenerica = if (precisaCategoriaGenerica) {
            DadosListaCompras.obterOuCriarCategoriaListaDeCompras(context)
        } else null

        val itensFinal = brutos.map { (nome, categoriaId) ->
            ItemSnapshot(
                nome = nome,
                categoria = if (categoriaId == MARCADOR_GENERICA) idCategoriaGenerica!! else categoriaId,
                quantidade = 1
            )
        }

        return DadosListaCompras.importarItensNaAtiva(context, itensFinal)
    }

    /** Quebra o texto numa sequência ordenada de itens. Tenta primeiro como array JSON
     * de strings; se não for, separa por vírgula e por quebra de linha (cobre TXT e CSV). */
    private fun tokenizar(texto: String): List<String> {
        try {
            val array = JSONArray(texto.trim())
            val tokens = mutableListOf<String>()
            for (i in 0 until array.length()) {
                val valor = array.optString(i, "")
                if (valor.isNotBlank()) tokens.add(valor)
            }
            if (tokens.isNotEmpty()) return tokens
        } catch (e: Exception) {
            // não é um JSON array válido — segue pro fallback de texto solto
        }

        return texto.split(",", "\n", "\r")
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }
}
