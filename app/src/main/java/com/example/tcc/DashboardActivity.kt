package com.example.tcc

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import com.example.tcc.api.model.UsuarioResponse
import com.example.tcc.api.model.calcularProgresso
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class DashboardActivity : ApiActivity() {
    private var alunos = emptyList<UsuarioResponse>()
    private var selecionado = 0L
    private var cargaPainel = 0
    private var cargaMetas = 0
    private var seletor: Button? = null
    private var primeiroAcesso: Button? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!sessaoValida()) return
        setContentView(R.layout.dashboard)
        selecionado = savedInstanceState?.getLong("selecionado") ?: 0
        findViewById<ImageButton>(R.id.btnConfig).setOnClickListener { abrir(ConfiguracoesActivity::class.java) }
        findViewById<Button>(R.id.btnVerMais).isEnabled = false
        findViewById<Button>(R.id.btnVerApontamentos).isEnabled = false
        findViewById<TextView>(R.id.tvProgresso).text = "Carregando metas..."
        findViewById<Button>(R.id.btnVerMais).setOnClickListener { abrir(ProgressoActivity::class.java, selecionado) }
        findViewById<Button>(R.id.btnVerApontamentos).setOnClickListener { abrir(ApontamentosActivity::class.java, selecionado) }
        findViewById<Button>(R.id.btnAcompanharEquipe).setOnClickListener { abrir(EquipeActivity::class.java, selecionado) }
        if (profissional()) {
            val nome = findViewById<TextView>(R.id.tvNomeUsuario)
            val pai = nome.parent as LinearLayout
            seletor = modelo<Button>(R.layout.progresso, R.id.btnSelecionarArea).apply {
                text = "Selecionar aluno"
                setOnClickListener {
                    if (alunos.isEmpty()) { aviso("Nenhum aluno vinculado."); return@setOnClickListener }
                    dialogo(MaterialAlertDialogBuilder(this@DashboardActivity).setTitle("Selecione o aluno")
                        .setItems(alunos.map { it.nome() }.toTypedArray()) { _, pos ->
                            selecionado = alunos[pos].id; carregarMetas()
                        })
                }
            }
            pai.addView(seletor, pai.indexOfChild(nome) + 1)
            primeiroAcesso = modelo<Button>(R.layout.progresso, R.id.btnSelecionarArea).apply {
                id = View.NO_ID
                text = "Gerar código de primeiro acesso"
                visibility = View.GONE
                setOnClickListener { alunos.find { it.id == selecionado }?.let { gerarCodigo(it) } }
            }
            pai.addView(primeiroAcesso, pai.indexOfChild(nome) + 2)
        }
    }
    override fun onResume() {
        super.onResume()
        if (isFinishing || Sessao.token(this).isBlank()) return
        val geracao = ++cargaPainel
        chamar(api.me()) { u ->
            if (geracao != cargaPainel) return@chamar
            if (u == null) { aviso("Resposta inválida do servidor."); return@chamar }
            Sessao.atualizar(this, u)
            findViewById<TextView>(R.id.tvNomeUsuario).text = getString(R.string.ola_usuario, u.nome())
            if (u.tipoUsuario == "PACIENTE") {
                selecionado = u.id
                carregarMetas()
                return@chamar
            }
            chamar(api.pacientes(), aoErro = {
                if (geracao == cargaPainel) {
                    alunos = emptyList(); selecionado = 0; carregarMetas(); aviso(it.mensagem)
                }
            }) { lista ->
                if (geracao == cargaPainel) {
                    alunos = lista.orEmpty()
                    if (alunos.none { it.id == selecionado }) selecionado = alunos.firstOrNull()?.id ?: 0
                    carregarMetas()
                }
            }
        }
    }
    private fun carregarMetas() {
        val id = selecionado
        val geracao = ++cargaMetas
        val resumo = findViewById<TextView>(R.id.tvProgresso)
        val aluno = alunos.find { it.id == id }
        seletor?.text = aluno?.nome() ?: "Selecionar aluno"
        primeiroAcesso?.visibility = if (aluno?.acessoHabilitado == false &&
            aluno.criadoPorId == Sessao.usuario(this)?.id) View.VISIBLE else View.GONE
        findViewById<Button>(R.id.btnVerMais).isEnabled = id > 0
        findViewById<Button>(R.id.btnVerApontamentos).isEnabled = id > 0
        if (id == 0L) { resumo.text = "Nenhum aluno vinculado. Consulte os convites em Equipe."; return }
        resumo.text = "Carregando metas..."
        chamar(api.metas(id), aoErro = { if (geracao == cargaMetas) resumo.text = it.mensagem }) { lista ->
            if (selecionado != id || geracao != cargaMetas) return@chamar
            val progresso = calcularProgresso(lista.orEmpty())
            resumo.text = if (progresso.total == 0) "Nenhuma meta cadastrada."
                else getString(R.string.resumo_metas, progresso.concluidas, progresso.total, progresso.percentual)
        }
    }
    private fun gerarCodigo(aluno: UsuarioResponse) {
        dialogo(MaterialAlertDialogBuilder(this)
            .setTitle("Primeiro acesso de ${aluno.nome()}")
            .setMessage("O novo código substitui o anterior e vale por 24 horas.")
            .setNegativeButton(R.string.cancelar, null)
            .setPositiveButton("Gerar código") { _, _ ->
                chamar(api.gerarAtivacao(aluno.id), botao = primeiroAcesso) { resposta ->
                    val codigo = resposta?.token
                    if (codigo.isNullOrBlank()) {
                        aviso("O servidor não retornou o código de ativação.")
                        return@chamar
                    }
                    val janela = dialogo(MaterialAlertDialogBuilder(this)
                        .setTitle("Código de primeiro acesso de ${aluno.nome()}")
                        .setMessage(codigo)
                        .setPositiveButton(R.string.ok, null))
                    janela.findViewById<TextView>(android.R.id.message)?.setTextIsSelectable(true)
                }
            })
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong("selecionado", selecionado); super.onSaveInstanceState(outState)
    }
}
