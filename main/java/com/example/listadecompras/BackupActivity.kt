package com.example.listadecompras

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.FileProvider
import java.io.ByteArrayInputStream
import java.io.File

class BackupActivity : AppCompatActivity() {

    private val REQUISICAO_ABRIR_ARQUIVO = 501
    private val REQUISICAO_LISTA_SIMPLES = 502

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(
            if (DadosListaCompras.temaEscuroAtivo(this)) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_backup)

        findViewById<Button>(R.id.btnVoltar).setOnClickListener { finish() }

        findViewById<Button>(R.id.btnExportar).setOnClickListener {
            mostrarEscolhaDeFormato()
        }

        findViewById<Button>(R.id.btnImportar).setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*" // alguns gerenciadores de arquivo não marcam .xlsx/.json com o mime certo
            }
            startActivityForResult(intent, REQUISICAO_ABRIR_ARQUIVO)
        }

        findViewById<Button>(R.id.btnImportarListaSimples).setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
            startActivityForResult(intent, REQUISICAO_LISTA_SIMPLES)
        }
    }

    private fun mostrarEscolhaDeFormato() {
        val formatos = arrayOf("📊 Excel (.xlsx)", "📝 Texto (.txt)", "🗂️ JSON")
        AlertDialog.Builder(this)
            .setTitle("Exportar como...")
            .setItems(formatos) { _, qual ->
                when (qual) {
                    0 -> exportarArquivo("xlsx")
                    1 -> exportarArquivo("txt")
                    2 -> exportarArquivo("json")
                }
            }
            .show()
    }

    private fun exportarArquivo(formato: String) {
        val itens = DadosListaCompras.listarItens(this)
        if (itens.isEmpty() && formato != "json") {
            Toast.makeText(this, "Sua lista está vazia, nada pra exportar", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val arquivo: File
            val mimeType: String
            when (formato) {
                "xlsx" -> {
                    arquivo = ExportadorXlsx.gerarArquivo(this, itens)
                    mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                }
                "txt" -> {
                    arquivo = ExportadorArquivos.gerarTxt(this, itens)
                    mimeType = "text/plain"
                }
                "json" -> {
                    arquivo = ExportadorArquivos.gerarJson(this, itens)
                    mimeType = "application/json"
                }
                else -> return
            }

            val uri: Uri = FileProvider.getUriForFile(this, "com.example.listadecompras.fileprovider", arquivo)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Salvar/compartilhar lista"))
        } catch (e: Exception) {
            Toast.makeText(this, "Não foi possível gerar o arquivo agora", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return

        when (requestCode) {
            REQUISICAO_ABRIR_ARQUIVO -> processarArquivoDeBackup(uri)
            REQUISICAO_LISTA_SIMPLES -> processarListaSimples(uri)
        }
    }

    private fun processarListaSimples(uri: Uri) {
        try {
            val texto = contentResolver.openInputStream(uri)?.use { it.readBytes() }?.toString(Charsets.UTF_8)
            if (texto.isNullOrBlank()) {
                Toast.makeText(this, "Não consegui ler esse arquivo", Toast.LENGTH_SHORT).show()
                return
            }
            val (adicionados, jaExistiam) = ImportadorTextoLivre.importar(this, texto)
            val mensagem = when {
                adicionados == 0 && jaExistiam == 0 -> "Não encontrei nenhum item nesse arquivo."
                adicionados == 0 -> "Todos os itens já estavam na lista."
                jaExistiam == 0 -> "$adicionados ${if (adicionados == 1) "item importado" else "itens importados"} pra lista!"
                else -> "$adicionados novo(s) importado(s), $jaExistiam já estavam na lista."
            }
            Toast.makeText(this, mensagem, Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Não consegui processar esse arquivo.", Toast.LENGTH_LONG).show()
        }
    }

    private fun processarArquivoDeBackup(uri: Uri) {
        try {
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes == null || bytes.isEmpty()) {
                Toast.makeText(this, "Não consegui ler esse arquivo", Toast.LENGTH_SHORT).show()
                return
            }

            val inicioTexto = String(bytes, 0, minOf(4, bytes.size), Charsets.UTF_8)
            when {
                // Arquivos .xlsx são um ZIP por dentro; todo ZIP começa com a assinatura "PK"
                bytes.size >= 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte() -> {
                    val conteudo = ExportadorXlsx.lerArquivo(this, ByteArrayInputStream(bytes))
                    if (conteudo.itensAtivos.isEmpty() && conteudo.listasRecorrentes.isEmpty()) {
                        Toast.makeText(this, "Não encontrei itens nesse arquivo .xlsx", Toast.LENGTH_LONG).show()
                        return
                    }
                    val (adicionados, jaExistiam) = DadosListaCompras.importarItensNaAtiva(this, conteudo.itensAtivos)
                    DadosListaCompras.importarListasRecorrentes(this, conteudo.listasRecorrentes)
                    mostrarResultadoImportacao(adicionados, jaExistiam, conteudo.listasRecorrentes.size)
                }
                inicioTexto.trim().startsWith("{") -> {
                    val texto = String(bytes, Charsets.UTF_8)
                    val sucesso = DadosListaCompras.importarBackup(this, texto)
                    if (sucesso) {
                        Toast.makeText(this, "Backup JSON restaurado com sucesso!", Toast.LENGTH_LONG).show()
                        finish()
                    } else {
                        Toast.makeText(this, "Esse JSON não parece ser um backup válido", Toast.LENGTH_LONG).show()
                    }
                }
                else -> {
                    // Tenta como .txt (nosso formato de exportação em texto)
                    val texto = String(bytes, Charsets.UTF_8)
                    if (!texto.contains("LISTA DE COMPRAS") && !texto.contains("COMPRAS RECORRENTES")) {
                        Toast.makeText(this, "Formato não suportado pra importar. Use um arquivo .xlsx, .txt ou .json exportado por este app.", Toast.LENGTH_LONG).show()
                        return
                    }
                    val conteudo = ExportadorArquivos.lerTxt(this, texto)
                    if (conteudo.itensAtivos.isEmpty() && conteudo.listasRecorrentes.isEmpty()) {
                        Toast.makeText(this, "Não encontrei itens nesse arquivo .txt", Toast.LENGTH_LONG).show()
                        return
                    }
                    val (adicionados, jaExistiam) = DadosListaCompras.importarItensNaAtiva(this, conteudo.itensAtivos)
                    DadosListaCompras.importarListasRecorrentes(this, conteudo.listasRecorrentes)
                    mostrarResultadoImportacao(adicionados, jaExistiam, conteudo.listasRecorrentes.size)
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Não consegui ler esse arquivo.", Toast.LENGTH_LONG).show()
        }
    }

    private fun mostrarResultadoImportacao(adicionados: Int, jaExistiam: Int, listasRecorrentesImportadas: Int = 0) {
        val mensagemItens = when {
            adicionados == 0 && jaExistiam == 0 -> null
            adicionados == 0 -> "Todos os itens já estavam na lista."
            jaExistiam == 0 -> "$adicionados ${if (adicionados == 1) "item importado" else "itens importados"} pra lista."
            else -> "$adicionados novo(s) importado(s), $jaExistiam já estavam na lista."
        }
        val mensagemRecorrentes = if (listasRecorrentesImportadas > 0) {
            "$listasRecorrentesImportadas ${if (listasRecorrentesImportadas == 1) "compra recorrente restaurada" else "compras recorrentes restauradas"}."
        } else null

        val mensagem = listOfNotNull(mensagemItens, mensagemRecorrentes).joinToString(" ").ifBlank { "Nada novo pra importar." }
        Toast.makeText(this, mensagem, Toast.LENGTH_LONG).show()
    }
}
