package com.example.listadecompras

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable

/**
 * Gera, em tempo de execução, os fundos coloridos por categoria (cards e chips
 * de seleção), evitando ter que criar um arquivo .xml fixo pra cada combinação
 * de categoria x tema x estado selecionado. Trabalha só com o hex da cor, então
 * serve tanto pras categorias fixas quanto pras personalizadas.
 */
object EstiloUi {

    /** Mistura duas cores. proporcaoB=0 -> corA puro, proporcaoB=1 -> corB puro. */
    private fun misturarCores(corA: Int, corB: Int, proporcaoB: Float): Int {
        val p = proporcaoB.coerceIn(0f, 1f)
        val r = (Color.red(corA) * (1 - p) + Color.red(corB) * p).toInt()
        val g = (Color.green(corA) * (1 - p) + Color.green(corB) * p).toInt()
        val b = (Color.blue(corA) * (1 - p) + Color.blue(corB) * p).toInt()
        return Color.rgb(r, g, b)
    }

    /** Card/chip de categoria: fundo tingido (escuro no dark, pastel no claro) e borda na cor da categoria. */
    fun fundoCategoria(context: Context, corHex: String, selecionado: Boolean = false): GradientDrawable {
        val escuro = DadosListaCompras.temaEscuroAtivo(context)
        val corAccent = try { Color.parseColor(corHex) } catch (e: Exception) { Color.GRAY }
        val corFundo = if (escuro) misturarCores(corAccent, Color.BLACK, 0.87f) else misturarCores(corAccent, Color.WHITE, 0.90f)
        val corBorda = if (selecionado) Color.parseColor("#FFD54F") else corAccent
        val density = context.resources.displayMetrics.density
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 20f * density
            setColor(corFundo)
            setStroke((if (selecionado) 3f else 1.5f).let { (it * density).toInt() }, corBorda)
        }
    }

    /** Pílula sólida com a cor da categoria, usada nos contadores tipo "0/1". */
    fun pilulaCategoria(context: Context, corHex: String): GradientDrawable {
        val density = context.resources.displayMetrics.density
        val cor = try { Color.parseColor(corHex) } catch (e: Exception) { Color.GRAY }
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 20f * density
            setColor(cor)
        }
    }
}
