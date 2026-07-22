package com.example.listadecompras

import android.content.Context
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Gera e lê arquivos .xlsx com DUAS abas — "Lista Ativa" e "Compras Recorrentes" —
 * na mão, sem depender de bibliotecas externas como Apache POI (evita risco de erro
 * de dependência no Gradle). Abre normal no Excel/Google Sheets/LibreOffice.
 * A importação funciona de forma confiável com arquivos exportados por este mesmo app.
 */
object ExportadorXlsx {

    private const val CONTENT_TYPES = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
<Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

    private const val RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private const val WORKBOOK = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<sheets>
<sheet name="Lista Ativa" sheetId="1" r:id="rId1"/>
<sheet name="Compras Recorrentes" sheetId="2" r:id="rId2"/>
</sheets>
</workbook>"""

    private const val WORKBOOK_RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
</Relationships>"""

    /** Gera o .xlsx com a lista ativa (aba 1) e as compras recorrentes (aba 2). */
    fun gerarArquivo(context: Context, itens: List<ItemCompra>): File {
        val pasta = File(context.cacheDir, "xlsx").apply { mkdirs() }
        val arquivo = File(pasta, "lista_de_compras.xlsx")
        val listasRecorrentes = DadosListaCompras.listarUltimasListas(context)

        ZipOutputStream(FileOutputStream(arquivo)).use { zip ->
            escreverEntrada(zip, "[Content_Types].xml", CONTENT_TYPES)
            escreverEntrada(zip, "_rels/.rels", RELS)
            escreverEntrada(zip, "xl/workbook.xml", WORKBOOK)
            escreverEntrada(zip, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS)
            escreverEntrada(zip, "xl/worksheets/sheet1.xml", gerarSheetListaAtiva(context, itens))
            escreverEntrada(zip, "xl/worksheets/sheet2.xml", gerarSheetRecorrentes(listasRecorrentes))
        }
        return arquivo
    }

    private fun escreverEntrada(zip: ZipOutputStream, nome: String, conteudo: String) {
        zip.putNextEntry(ZipEntry(nome))
        zip.write(conteudo.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun escaparXml(texto: String): String = texto
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun celulaTexto(ref: String, texto: String) =
        """<c r="$ref" t="inlineStr"><is><t>${escaparXml(texto)}</t></is></c>"""

    private fun celulaNumero(ref: String, numero: Int) = """<c r="$ref"><v>$numero</v></c>"""

    private fun gerarSheetListaAtiva(context: Context, itens: List<ItemCompra>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")

        sb.append("<row r=\"1\">")
        sb.append(celulaTexto("A1", "Nome"))
        sb.append(celulaTexto("B1", "Categoria"))
        sb.append(celulaTexto("C1", "Quantidade"))
        sb.append(celulaTexto("D1", "Comprado"))
        sb.append("</row>")

        itens.forEachIndexed { index, item ->
            val linha = index + 2
            sb.append("<row r=\"$linha\">")
            sb.append(celulaTexto("A$linha", item.nome))
            sb.append(celulaTexto("B$linha", DadosListaCompras.buscarCategoriaPorId(context, item.categoria).rotulo))
            sb.append(celulaNumero("C$linha", item.quantidade))
            sb.append(celulaTexto("D$linha", if (item.comprado) "Sim" else "Não"))
            sb.append("</row>")
        }

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    /** Aba 2: uma linha por item, repetindo a data da lista pra permitir reagrupar na importação. */
    private fun gerarSheetRecorrentes(listas: List<ListaSalva>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")

        sb.append("<row r=\"1\">")
        sb.append(celulaTexto("A1", "Data da Lista"))
        sb.append(celulaTexto("B1", "Nome"))
        sb.append(celulaTexto("C1", "Categoria"))
        sb.append(celulaTexto("D1", "Quantidade"))
        sb.append("</row>")

        var linha = 2
        listas.forEach { lista ->
            lista.itens.forEach { item ->
                sb.append("<row r=\"$linha\">")
                sb.append(celulaTexto("A$linha", lista.dataCriacao))
                sb.append(celulaTexto("B$linha", item.nome))
                sb.append(celulaTexto("C$linha", item.categoria))
                sb.append(celulaNumero("D$linha", item.quantidade))
                sb.append("</row>")
                linha++
            }
        }

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    /** Resultado da leitura: itens da lista ativa + listas recorrentes reconstruídas. */
    data class ConteudoXlsx(val itensAtivos: List<ItemSnapshot>, val listasRecorrentes: List<ListaSalva>)

    /** Lê um .xlsx (exportado por este app) e devolve os itens de ambas as abas. */
    fun lerArquivo(context: Context, inputStream: InputStream): ConteudoXlsx {
        var itensAtivos = listOf<ItemSnapshot>()
        var listasRecorrentes = listOf<ListaSalva>()

        ZipInputStream(inputStream).use { zip ->
            var entrada = zip.nextEntry
            while (entrada != null) {
                when (entrada.name) {
                    "xl/worksheets/sheet1.xml" -> itensAtivos = parsearListaAtiva(context, zip)
                    "xl/worksheets/sheet2.xml" -> listasRecorrentes = parsearRecorrentes(zip)
                }
                entrada = zip.nextEntry
            }
        }
        return ConteudoXlsx(itensAtivos, listasRecorrentes)
    }

    /** Percorre as linhas de uma planilha simples, devolvendo uma lista de colunas por linha. */
    private fun percorrerLinhas(input: InputStream, aoTerminarLinha: (numeroLinha: Int, colunas: List<String>) -> Unit) {
        val parser = Xml.newPullParser()
        parser.setInput(input, "UTF-8")

        var linhaAtual = mutableListOf<String>()
        var dentroDeCelula = false
        var numeroLinha = 0
        var textoCelula = StringBuilder()

        var evento = parser.eventType
        while (evento != XmlPullParser.END_DOCUMENT) {
            when (evento) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> { numeroLinha++; linhaAtual = mutableListOf() }
                    "c" -> { dentroDeCelula = true; textoCelula = StringBuilder() }
                }
                XmlPullParser.TEXT -> if (dentroDeCelula) textoCelula.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "c" -> { dentroDeCelula = false; linhaAtual.add(textoCelula.toString()) }
                    "row" -> aoTerminarLinha(numeroLinha, linhaAtual)
                }
            }
            evento = parser.next()
        }
    }

    private fun parsearListaAtiva(context: Context, input: InputStream): List<ItemSnapshot> {
        val itens = mutableListOf<ItemSnapshot>()
        percorrerLinhas(input) { numeroLinha, colunas ->
            if (numeroLinha > 1 && colunas.isNotEmpty() && colunas[0].isNotBlank()) {
                val nome = colunas.getOrNull(0) ?: ""
                val categoriaRotulo = colunas.getOrNull(1) ?: ""
                val quantidade = colunas.getOrNull(2)?.toIntOrNull() ?: 1
                val categoria = DadosListaCompras.listarTodasCategorias(context)
                    .firstOrNull { it.rotulo == categoriaRotulo }
                    ?: DadosListaCompras.buscarCategoriaPorId(context, Categoria.OUTROS.name)
                itens.add(ItemSnapshot(nome, categoria.id, quantidade))
            }
        }
        return itens
    }

    private fun parsearRecorrentes(input: InputStream): List<ListaSalva> {
        val itensPorData = LinkedHashMap<String, MutableList<ItemSnapshot>>()
        percorrerLinhas(input) { numeroLinha, colunas ->
            if (numeroLinha > 1 && colunas.size >= 4 && colunas[0].isNotBlank()) {
                val data = colunas[0]
                val nome = colunas[1]
                val categoriaId = colunas[2]
                val quantidade = colunas[3].toIntOrNull() ?: 1
                itensPorData.getOrPut(data) { mutableListOf() }.add(ItemSnapshot(nome, categoriaId, quantidade))
            }
        }
        return itensPorData.map { (data, itens) -> ListaSalva(id = 0L, dataCriacao = data, itens = itens) }
    }
}
