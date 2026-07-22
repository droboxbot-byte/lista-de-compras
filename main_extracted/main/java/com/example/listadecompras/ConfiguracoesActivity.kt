package com.example.listadecompras

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate

class ConfiguracoesActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(
            if (DadosListaCompras.temaEscuroAtivo(this)) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_configuracoes)

        findViewById<Button>(R.id.btnVoltar).setOnClickListener { finish() }

        val switchTema = findViewById<Switch>(R.id.switchTema)
        val txtDescricaoTema = findViewById<TextView>(R.id.txtDescricaoTema)

        val escuroAtivo = DadosListaCompras.temaEscuroAtivo(this)
        switchTema.isChecked = escuroAtivo
        txtDescricaoTema.text = if (escuroAtivo) "Modo escuro ativado" else "Modo claro ativado"

        switchTema.setOnCheckedChangeListener { _, marcado ->
            DadosListaCompras.setTemaEscuro(this, marcado)
            AppCompatDelegate.setDefaultNightMode(
                if (marcado) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
            recreate()
        }

        findViewById<LinearLayout>(R.id.linhaBackup).setOnClickListener {
            startActivity(Intent(this, BackupActivity::class.java))
        }

        findViewById<LinearLayout>(R.id.linhaCategorias).setOnClickListener {
            startActivity(Intent(this, CategoriasActivity::class.java))
        }

        findViewById<LinearLayout>(R.id.linhaSobre).setOnClickListener {
            startActivity(Intent(this, SobreActivity::class.java))
        }
    }
}
