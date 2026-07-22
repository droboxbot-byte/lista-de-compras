package com.example.listadecompras

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Camada central de dados do app: guarda os itens da lista de compras e o
 * tema (claro/escuro) escolhido, tudo em SharedPreferences como JSON.
 */
object DadosListaCompras {

    private const val PREFS = "lista_compras_prefs"
    private const val CHAVE_ITENS = "itens"
    private const val CHAVE_TEMA_ESCURO = "tema_escuro"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private const val CHAVE_PROXIMO_ID = "proximo_id"

    /**
     * Gera um ID realmente único, via contador persistido — diferente de usar
     * System.currentTimeMillis(), que pode gerar o MESMO id pra vários itens quando
     * criados rapidamente em sequência (ex: recarregar uma lista inteira de uma vez),
     * causando itens "grudados" que reagem junto ao tocar em um deles.
     */
    private fun proximoId(context: Context): Long {
        val atual = prefs(context).getLong(CHAVE_PROXIMO_ID, System.currentTimeMillis())
        val novo = atual + 1
        prefs(context).edit().putLong(CHAVE_PROXIMO_ID, novo).apply()
        return novo
    }

    fun listarItens(context: Context): MutableList<ItemCompra> {
        val json = prefs(context).getString(CHAVE_ITENS, null) ?: return mutableListOf()
        val lista = mutableListOf<ItemCompra>()
        try {
            val array = JSONArray(json)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                lista.add(
                    ItemCompra(
                        id = obj.getLong("id"),
                        nome = obj.getString("nome"),
                        categoria = obj.getString("categoria"),
                        quantidade = obj.optInt("quantidade", 1),
                        comprado = obj.optBoolean("comprado", false),
                        dataComprado = if (obj.has("dataComprado") && !obj.isNull("dataComprado")) obj.getString("dataComprado") else null
                    )
                )
            }
        } catch (e: Exception) {
            // Se o JSON estiver corrompido por algum motivo, começa uma lista limpa
        }

        // Auto-reparo: se ainda houver ids duplicados salvos de uma versão antiga do app
        // (de antes da correção), reatribui um id novo e único pra cada duplicata na hora,
        // e já salva corrigido — sem precisar apagar nada manualmente.
        val idsVistos = mutableSetOf<Long>()
        var precisaSalvar = false
        for (i in lista.indices) {
            if (!idsVistos.add(lista[i].id)) {
                lista[i] = lista[i].copy(id = proximoId(context))
                precisaSalvar = true
            }
        }
        if (precisaSalvar) salvarItens(context, lista)

        return lista
    }

    fun salvarItens(context: Context, itens: List<ItemCompra>) {
        val array = JSONArray()
        itens.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("nome", item.nome)
            obj.put("categoria", item.categoria)
            obj.put("quantidade", item.quantidade)
            obj.put("comprado", item.comprado)
            obj.put("dataComprado", item.dataComprado)
            array.put(obj)
        }
        prefs(context).edit().putString(CHAVE_ITENS, array.toString()).apply()
    }

    fun adicionarItem(context: Context, nome: String, categoriaId: String, quantidade: Int) {
        val itens = listarItens(context)
        itens.add(ItemCompra(id = proximoId(context), nome = nome, categoria = categoriaId, quantidade = quantidade))
        salvarItens(context, itens)
    }

    /** Alterna comprado/não-comprado, registrando (ou limpando) a data/hora da compra. */
    fun alternarComprado(context: Context, id: Long) {
        val itens = listarItens(context)
        val index = itens.indexOfFirst { it.id == id }
        if (index >= 0) {
            val item = itens[index]
            val novoEstado = !item.comprado
            itens[index] = item.copy(
                comprado = novoEstado,
                dataComprado = if (novoEstado) formatoDataHora.format(Date()) else null
            )
            salvarItens(context, itens)
        }
    }

    fun removerItem(context: Context, id: Long) {
        val itens = listarItens(context)
        itens.removeAll { it.id == id }
        salvarItens(context, itens)
    }

    /** Move um item pra outra categoria — usado no arrastar-e-soltar da tela principal. */
    fun moverItemParaCategoria(context: Context, id: Long, novaCategoria: String) {
        val itens = listarItens(context)
        val index = itens.indexOfFirst { it.id == id }
        if (index >= 0 && itens[index].categoria != novaCategoria) {
            itens[index] = itens[index].copy(categoria = novaCategoria)
            salvarItens(context, itens)
        }
    }

    /** Apaga TODOS os itens da lista ativa (comprados ou não) — reinicia do zero. */
    fun apagarListaAtiva(context: Context) {
        salvarItens(context, mutableListOf())
    }

    /** Todos os itens já marcados como comprados, mais recentes primeiro — usado no Histórico. */
    fun listarComprados(context: Context): List<ItemCompra> =
        listarItens(context).filter { it.comprado }.sortedByDescending { it.dataComprado ?: "" }

    fun limparHistoricoDeComprados(context: Context) {
        val itens = listarItens(context).filterNot { it.comprado }
        salvarItens(context, itens)
    }

    /** Volta um item comprado pra lista ativa (desmarca), a partir da tela de Histórico. */
    fun desmarcarComprado(context: Context, id: Long) {
        val itens = listarItens(context)
        val index = itens.indexOfFirst { it.id == id }
        if (index >= 0) {
            itens[index] = itens[index].copy(comprado = false, dataComprado = null)
            salvarItens(context, itens)
        }
    }

    private val formatoDataHora = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    /** Igual ao carregarListaSalvaNaAtiva, mas pra uma lista solta de itens (ex: vindos de um XLSX importado). */
    fun importarItensNaAtiva(context: Context, itens: List<ItemSnapshot>): Pair<Int, Int> {
        val itensAtuais = listarItens(context)
        val nomesExistentes = itensAtuais.map { it.nome.trim().lowercase() }.toMutableSet()

        var adicionados = 0
        var jaExistiam = 0
        itens.forEach { snapshot ->
            val nomeNormalizado = snapshot.nome.trim().lowercase()
            if (nomeNormalizado in nomesExistentes) {
                jaExistiam++
            } else {
                itensAtuais.add(ItemCompra(id = proximoId(context), nome = snapshot.nome, categoria = snapshot.categoria, quantidade = snapshot.quantidade))
                nomesExistentes.add(nomeNormalizado)
                adicionados++
            }
        }
        salvarItens(context, itensAtuais)
        return adicionados to jaExistiam
    }

    /** Mescla listas recorrentes importadas (de um XLSX, por ex) com as que já existem,
     * colocando as importadas primeiro e respeitando o limite de 5 no total. */
    fun importarListasRecorrentes(context: Context, listasImportadas: List<ListaSalva>) {
        if (listasImportadas.isEmpty()) return
        val comIdsNovos = listasImportadas.map { it.copy(id = proximoId(context)) }
        val atualizada = (comIdsNovos + listarUltimasListas(context)).take(MAXIMO_ULTIMAS_LISTAS)
        salvarUltimasListas(context, atualizada)
    }

    // ---------- Backup ----------

    /** Gera um texto JSON com tudo (itens da lista ativa + compras recorrentes), pra copiar/guardar. */
    fun exportarBackup(context: Context): String {
        val obj = JSONObject()
        obj.put("itens", JSONArray(prefs(context).getString(CHAVE_ITENS, "[]")))
        obj.put("ultimasListas", JSONArray(prefs(context).getString(CHAVE_ULTIMAS_LISTAS, "[]")))
        return obj.toString(2)
    }

    /** Restaura um backup gerado por exportarBackup(). Retorna true se deu certo. */
    fun importarBackup(context: Context, json: String): Boolean {
        return try {
            val obj = JSONObject(json)
            val itensJson = obj.getJSONArray("itens")
            val listasJson = obj.optJSONArray("ultimasListas") ?: JSONArray()
            prefs(context).edit()
                .putString(CHAVE_ITENS, itensJson.toString())
                .putString(CHAVE_ULTIMAS_LISTAS, listasJson.toString())
                .apply()
            true
        } catch (e: Exception) {
            false
        }
    }

    // ---------- Compras Recorrentes (últimas 3 listas finalizadas) ----------

    private const val CHAVE_ULTIMAS_LISTAS = "ultimas_listas"
    private const val MAXIMO_ULTIMAS_LISTAS = 5

    fun listarUltimasListas(context: Context): List<ListaSalva> {
        val json = prefs(context).getString(CHAVE_ULTIMAS_LISTAS, null) ?: return emptyList()
        val lista = mutableListOf<ListaSalva>()
        try {
            val arrayListas = JSONArray(json)
            for (i in 0 until arrayListas.length()) {
                val obj = arrayListas.getJSONObject(i)
                val itensJson = obj.getJSONArray("itens")
                val itens = mutableListOf<ItemSnapshot>()
                for (j in 0 until itensJson.length()) {
                    val itemObj = itensJson.getJSONObject(j)
                    itens.add(ItemSnapshot(itemObj.getString("nome"), itemObj.getString("categoria"), itemObj.optInt("quantidade", 1)))
                }
                lista.add(ListaSalva(obj.getLong("id"), obj.getString("dataCriacao"), itens))
            }
        } catch (e: Exception) {
            // JSON corrompido: ignora e começa vazio
        }
        return lista
    }

    fun salvarUltimasListas(context: Context, listas: List<ListaSalva>) {
        val arrayListas = JSONArray()
        listas.forEach { listaSalva ->
            val obj = JSONObject()
            obj.put("id", listaSalva.id)
            obj.put("dataCriacao", listaSalva.dataCriacao)
            val itensJson = JSONArray()
            listaSalva.itens.forEach { item ->
                val itemObj = JSONObject()
                itemObj.put("nome", item.nome)
                itemObj.put("categoria", item.categoria)
                itemObj.put("quantidade", item.quantidade)
                itensJson.put(itemObj)
            }
            obj.put("itens", itensJson)
            arrayListas.put(obj)
        }
        prefs(context).edit().putString(CHAVE_ULTIMAS_LISTAS, arrayListas.toString()).apply()
    }

    /** Remove uma lista salva específica (usado no botão de apagar em Compras Recorrentes). */
    fun removerListaSalva(context: Context, id: Long) {
        val listas = listarUltimasListas(context).filterNot { it.id == id }
        salvarUltimasListas(context, listas)
    }

    /**
     * Quando a lista ativa fica totalmente vazia (última compra finalizada), tudo que estava
     * marcado como comprado vira uma nova entrada em "Compras Recorrentes" (a mais antiga sai se
     * já tiver 3), e o histórico de comprados é limpo pra começar do zero na próxima compra.
     */
    fun finalizarListaAtual(context: Context) {
        val comprados = listarComprados(context)
        if (comprados.isEmpty()) return

        val novaLista = ListaSalva(
            id = proximoId(context),
            dataCriacao = formatoDataHora.format(Date()),
            itens = comprados.map { ItemSnapshot(it.nome, it.categoria, it.quantidade) }
        )
        val atualizada = (listOf(novaLista) + listarUltimasListas(context)).take(MAXIMO_ULTIMAS_LISTAS)
        salvarUltimasListas(context, atualizada)
        limparHistoricoDeComprados(context)
    }

    /**
     * Recarrega os itens de uma lista salva de volta pra lista ativa — mas só os que AINDA
     * não estão lá. Compara pelo nome (ignorando maiúsculas/minúsculas e espaços), então se
     * "Arroz" já estiver na lista, não duplica; só entra o que realmente falta (ex: "Leite").
     * Retorna (quantos foram adicionados, quantos já existiam e foram ignorados).
     */
    fun carregarListaSalvaNaAtiva(context: Context, listaSalva: ListaSalva): Pair<Int, Int> {
        val itensAtuais = listarItens(context)
        val nomesExistentes = itensAtuais.map { it.nome.trim().lowercase() }.toMutableSet()

        var adicionados = 0
        var jaExistiam = 0
        listaSalva.itens.forEach { snapshot ->
            val nomeNormalizado = snapshot.nome.trim().lowercase()
            if (nomeNormalizado in nomesExistentes) {
                jaExistiam++
            } else {
                itensAtuais.add(ItemCompra(id = proximoId(context), nome = snapshot.nome, categoria = snapshot.categoria, quantidade = snapshot.quantidade))
                nomesExistentes.add(nomeNormalizado)
                adicionados++
            }
        }
        salvarItens(context, itensAtuais)
        return adicionados to jaExistiam
    }

    // ---------- Categorias ----------

    private const val CHAVE_CATEGORIAS = "categorias"

    /** As 5 categorias usadas só pra semear a lista na primeira vez que o app abre. */
    private fun categoriasIniciais(): List<CategoriaInfo> =
        Categoria.values().map { CategoriaInfo(it.name, it.emoji, it.rotulo, it.corHex) }

    private fun salvarCategorias(context: Context, categorias: List<CategoriaInfo>) {
        val array = JSONArray()
        categorias.forEach { categoria ->
            val obj = JSONObject()
            obj.put("id", categoria.id)
            obj.put("emoji", categoria.emoji)
            obj.put("rotulo", categoria.rotulo)
            obj.put("corHex", categoria.corHex)
            array.put(obj)
        }
        prefs(context).edit().putString(CHAVE_CATEGORIAS, array.toString()).apply()
    }

    /** Todas as categorias disponíveis — totalmente editáveis e apagáveis pelo usuário,
     * incluindo as 5 que vêm por padrão. Na primeira vez que o app abre, semeia com elas. */
    fun listarTodasCategorias(context: Context): List<CategoriaInfo> {
        val json = prefs(context).getString(CHAVE_CATEGORIAS, null)
        if (json == null) {
            // Primeira vez: começa com as 5 categorias padrão, já salvas como categorias normais
            val iniciais = categoriasIniciais()
            salvarCategorias(context, iniciais)
            return iniciais
        }
        val lista = mutableListOf<CategoriaInfo>()
        try {
            val array = JSONArray(json)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                lista.add(
                    CategoriaInfo(
                        id = obj.getString("id"),
                        emoji = obj.getString("emoji"),
                        rotulo = obj.getString("rotulo"),
                        corHex = obj.getString("corHex")
                    )
                )
            }
        } catch (e: Exception) {
            // JSON corrompido: volta pras 5 padrão
            val iniciais = categoriasIniciais()
            salvarCategorias(context, iniciais)
            return iniciais
        }
        return lista
    }

    /** Busca uma categoria pelo id. Se não encontrar (ex: foi apagada), cai na primeira
     * categoria disponível, pra nunca deixar um item "sem lar". */
    fun buscarCategoriaPorId(context: Context, id: String): CategoriaInfo {
        val todas = listarTodasCategorias(context)
        return todas.firstOrNull { it.id == id } ?: todas.first()
    }

    fun adicionarCategoria(context: Context, emoji: String, rotulo: String, corHex: String) {
        val novaCategoria = CategoriaInfo(
            id = "cat_${proximoId(context)}",
            emoji = emoji,
            rotulo = rotulo,
            corHex = corHex
        )
        salvarCategorias(context, listarTodasCategorias(context) + novaCategoria)
    }

    fun editarCategoria(context: Context, id: String, novoEmoji: String, novoRotulo: String, novaCor: String) {
        val categorias = listarTodasCategorias(context).map {
            if (it.id == id) it.copy(emoji = novoEmoji, rotulo = novoRotulo, corHex = novaCor) else it
        }
        salvarCategorias(context, categorias)
    }

    /** Remove uma categoria (qualquer uma, incluindo as que vêm por padrão). Itens que
     * estavam nela são movidos pra outra categoria que ainda exista, pra não sumir.
     * Sempre precisa sobrar pelo menos 1 categoria — retorna false se não deixar apagar. */
    fun removerCategoria(context: Context, id: String): Boolean {
        val categorias = listarTodasCategorias(context)
        if (categorias.size <= 1) return false // precisa sobrar sempre ao menos uma

        val restantes = categorias.filterNot { it.id == id }
        salvarCategorias(context, restantes)

        val categoriaSubstituta = restantes.first().id
        val itens = listarItens(context)
        var precisaSalvar = false
        for (i in itens.indices) {
            if (itens[i].categoria == id) {
                itens[i] = itens[i].copy(categoria = categoriaSubstituta)
                precisaSalvar = true
            }
        }
        if (precisaSalvar) salvarItens(context, itens)
        return true
    }

    /** Categoria de fallback usada pela importação de texto livre, quando o item aparece
     * antes de qualquer palavra-chave (ou o arquivo não tem nenhuma). Criada uma única vez. */
    fun obterOuCriarCategoriaListaDeCompras(context: Context): String {
        val existente = listarTodasCategorias(context).firstOrNull { it.rotulo == "Lista de Compras" }
        if (existente != null) return existente.id
        adicionarCategoria(context, "📋", "Lista de Compras", "#607D8B")
        return listarTodasCategorias(context).first { it.rotulo == "Lista de Compras" }.id
    }

    // ---------- Tema ----------

    fun temaEscuroAtivo(context: Context): Boolean =
        prefs(context).getBoolean(CHAVE_TEMA_ESCURO, true) // dark por padrão, como no modelo de referência

    fun setTemaEscuro(context: Context, ativo: Boolean) {
        prefs(context).edit().putBoolean(CHAVE_TEMA_ESCURO, ativo).apply()
    }
}
