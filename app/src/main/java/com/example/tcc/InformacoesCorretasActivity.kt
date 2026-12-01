package com.example.tcc

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText

class InformacoesCorretasActivity : ApiActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.informacoes_corretas)
        val nomeOriginal = intent.getStringExtra("nome").orEmpty()
        val emailOriginal = intent.getStringExtra("email").orEmpty()
        val nome = findViewById<EditText>(R.id.etNome).apply { setText(nomeOriginal) }
        val email = findViewById<EditText>(R.id.etEmail).apply { setText(emailOriginal) }
        val cpf = findViewById<EditText>(R.id.etCpf)
        findViewById<Button>(R.id.btnVoltar).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnContinuar).setOnClickListener {
            val novoNome = nome.text.toString().trim()
            val novoEmail = email.text.toString().trim()
            val novoCpf = cpf.text.toString().trim()
            when {
                novoNome.length < 2 -> nome.error = getString(R.string.erro_nome_invalido)
                !Validators.isEmailValid(novoEmail) -> email.error = getString(R.string.erro_email_invalido)
                novoCpf.isNotEmpty() && !Validators.isCpfValid(novoCpf) -> cpf.error = getString(R.string.erro_cpf_invalido)
                else -> {
                    val correcoes = Bundle().apply {
                        if (novoNome != nomeOriginal) putString("nome", novoNome)
                        if (!novoEmail.equals(emailOriginal, ignoreCase = true)) putString("email", novoEmail)
                        if (novoCpf.isNotEmpty()) putString("cpf", novoCpf)
                    }
                    val proxima = Intent(this, SenhaActivity::class.java)
                        .putExtra(ConfirmarActivity.EXTRA_CODIGO, intent.getStringExtra(ConfirmarActivity.EXTRA_CODIGO))
                    if (!correcoes.isEmpty) proxima.putExtra(Ativacao.CORRECOES, correcoes)
                    startActivity(proxima)
                }
            }
        }
    }
}
