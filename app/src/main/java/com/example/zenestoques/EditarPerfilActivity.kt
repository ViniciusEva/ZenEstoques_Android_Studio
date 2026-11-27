package com.example.zenestoques

import android.os.Bundle
import android.widget.ImageButton
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doOnTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class EditarPerfilActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_editar_perfil)

        dbHelper = DatabaseHelper(this)
        sessionManager = SessionManager(this)

        val btnVoltar = findViewById<ImageButton>(R.id.btnVoltarEditarPerfil)
        val tilNome = findViewById<TextInputLayout>(R.id.tilNomeCompleto)
        val etNomeCompleto = findViewById<TextInputEditText>(R.id.etNomeCompleto)

        val tilEmail = findViewById<TextInputLayout>(R.id.tilEmailEditar)
        val etEmail = findViewById<TextInputEditText>(R.id.etEmailEditar)

        val tilTelefone = findViewById<TextInputLayout>(R.id.tilTelefoneEditar)
        val etTelefone = findViewById<TextInputEditText>(R.id.etTelefoneEditar)

        val tilCpf = findViewById<TextInputLayout>(R.id.tilCpfEditar)
        val etCpf = findViewById<TextInputEditText>(R.id.etCpfEditar)

        val layoutAlterarSenha = findViewById<RelativeLayout>(R.id.layoutAlterarSenha)
        val btnAlterarSenhaArrow = findViewById<ImageButton>(R.id.btnAlterarSenhaArrow)
        val btnSalvar = findViewById<MaterialButton>(R.id.btnSalvarAlteracoes)
        val btnCancelar = findViewById<MaterialButton>(R.id.btnCancelarEditarPerfil)

        etNomeCompleto.doOnTextChanged { _, _, _, _ -> tilNome.error = null }
        etEmail.doOnTextChanged { _, _, _, _ -> tilEmail.error = null }
        etTelefone.doOnTextChanged { _, _, _, _ -> tilTelefone.error = null }
        etCpf.doOnTextChanged { _, _, _, _ -> tilCpf.error = null }

        // Preencher com os dados do usuário logado
        val loggedEmail = sessionManager.getLoggedUserEmail()
        if (loggedEmail != null) {
            val user = dbHelper.getUserData(loggedEmail)
            if (user != null) {
                if (user.nome.isNotEmpty()) etNomeCompleto.setText(user.nome)
                etEmail.setText(user.email)
                if (user.telefone.isNotEmpty()) etTelefone.setText(user.telefone)
                if (user.cpf.isNotEmpty()) etCpf.setText(user.cpf)
            } else {
                etEmail.setText(loggedEmail)
            }
        }

        btnVoltar.setOnClickListener {
            finish()
        }

        btnCancelar.setOnClickListener {
            finish()
        }

        val acaoAlterarSenha = {
            Toast.makeText(this, "A abrir alteração de senha...", Toast.LENGTH_SHORT).show()
        }

        layoutAlterarSenha.setOnClickListener { acaoAlterarSenha() }
        btnAlterarSenhaArrow.setOnClickListener { acaoAlterarSenha() }

        btnSalvar.setOnClickListener {
            val nome = etNomeCompleto.text?.toString()?.trim().orEmpty()
            val email = etEmail.text?.toString()?.trim().orEmpty()
            val telefone = etTelefone.text?.toString()?.trim().orEmpty()
            val cpf = etCpf.text?.toString()?.trim().orEmpty()

            if (email.isEmpty()) {
                tilEmail.error = "Preencha o e-mail."
                return@setOnClickListener
            }

            if (loggedEmail != null) {
                dbHelper.updateUserData(loggedEmail, nome, telefone, cpf)
            }

            Toast.makeText(this, "Alterações salvas com sucesso!", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}