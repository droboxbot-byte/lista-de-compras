package com.example.listadecompras

/**
 * Categorias fixas de itens, cada uma com emoji e cor de destaque próprios —
 * usadas tanto no seletor de categoria quanto nos cards agrupados da lista.
 * Continuam existindo pra sempre; categorias PERSONALIZADAS (criadas pelo
 * usuário) ficam guardadas à parte, em DadosListaCompras.
 */
enum class Categoria(val emoji: String, val rotulo: String, val corHex: String) {
    ALIMENTOS("🍞", "Alimentos", "#FF8F00"),
    HIGIENE("🧴", "Higiene", "#29B6F6"),
    LIMPEZA("🧹", "Limpeza", "#43A047"),
    FRUTAS("🍎", "Frutas", "#E53935"),
    OUTROS("📦", "Outros", "#7E57C2");

    companion object {
        fun porNome(nome: String): Categoria = values().firstOrNull { it.name == nome } ?: ALIMENTOS
    }
}

/**
 * Representação única de uma categoria — todas são igualmente editáveis e apagáveis
 * pelo usuário, incluindo as 5 que vêm por padrão na primeira vez que o app abre.
 */
data class CategoriaInfo(
    val id: String,
    val emoji: String,
    val rotulo: String,
    val corHex: String
)

data class ItemCompra(
    val id: Long,
    val nome: String,
    val categoria: String,       // nome do enum Categoria
    val quantidade: Int = 1,
    val comprado: Boolean = false,
    val dataComprado: String? = null // preenchido quando marcado como comprado
)

/** Um item "congelado" dentro de uma lista salva em Compras Recorrentes (sem estado de comprado). */
data class ItemSnapshot(val nome: String, val categoria: String, val quantidade: Int)

/** Uma "foto" de uma compra inteira já finalizada, guardada pra poder recarregar depois. */
data class ListaSalva(
    val id: Long,
    val dataCriacao: String,
    val itens: List<ItemSnapshot>
)
