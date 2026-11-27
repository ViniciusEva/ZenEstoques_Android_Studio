package com.example.zenestoques

import android.os.Bundle
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doOnTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class CadastroActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cadastro)

        dbHelper = DatabaseHelper(this)

        val btnVoltar = findViewById<ImageButton>(R.id.btnVoltar)

        val tilNome = findViewById<TextInputLayout>(R.id.tilNome)
        val etNome = findViewById<TextInputEditText>(R.id.etNome)

        val tilEmail = findViewById<TextInputLayout>(R.id.tilEmailCadastro)
        val etEmail = findViewById<TextInputEditText>(R.id.etEmailCadastro)

        val tilTelefone = findViewById<TextInputLayout>(R.id.tilTelefone)
        val etTelefone = findViewById<TextInputEditText>(R.id.etTelefone)

        val tilEmpresa = findViewById<TextInputLayout>(R.id.tilEmpresa)
        val etEmpresa = findViewById<TextInputEditText>(R.id.etEmpresa)

        val tilSenha = findViewById<TextInputLayout>(R.id.tilSenhaCadastro)
        val etSenha = findViewById<TextInputEditText>(R.id.etSenhaCadastro)

        val tilConfirmarSenha = findViewById<TextInputLayout>(R.id.tilConfirmarSenha)
        val etConfirmarSenha = findViewById<TextInputEditText>(R.id.etConfirmarSenha)

        val btnConfirmar = findViewById<MaterialButton>(R.id.btnConfirmarCadastro)

        // Limpar mensagens de erro ao digitar
        etNome.doOnTextChanged { _, _, _, _ -> tilNome.error = null }
        etEmail.doOnTextChanged { _, _, _, _ -> tilEmail.error = null }
        etTelefone.doOnTextChanged { _, _, _, _ -> tilTelefone.error = null }
        etEmpresa.doOnTextChanged { _, _, _, _ -> tilEmpresa.error = null }
        etSenha.doOnTextChanged { _, _, _, _ -> tilSenha.error = null }
        etConfirmarSenha.doOnTextChanged { _, _, _, _ -> tilConfirmarSenha.error = null }

        btnVoltar.setOnClickListener {
            finish()
        }

        btnConfirmar.setOnClickListener {
            val nome = etNome.text?.toString()?.trim().orEmpty()
            val email = etEmail.text?.toString()?.trim().orEmpty()
            val telefone = etTelefone.text?.toString()?.trim().orEmpty()
            val empresa = etEmpresa.text?.toString()?.trim().orEmpty()
            val senha = etSenha.text?.toString()?.trim().orEmpty()
            val confirmarSenha = etConfirmarSenha.text?.toString()?.trim().orEmpty()

            var temErro = false

            if (nome.isEmpty()) {
                tilNome.error = "Nome é obrigatório"
                temErro = true
            }
            if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                tilEmail.error = "Insira um e-mail válido"
                temErro = true
            }
            if (telefone.isEmpty()) {
                tilTelefone.error = "Telefone é obrigatório"
                temErro = true
            }
            if (empresa.isEmpty()) {
                tilEmpresa.error = "Nome da empresa é obrigatório"
                temErro = true
            }
            if (senha.length < 6) {
                tilSenha.error = "A senha deve ter pelo menos 6 caracteres"
                temErro = true
            }
            if (senha != confirmarSenha) {
                tilConfirmarSenha.error = "As senhas não coincidem"
                temErro = true
            }

            if (temErro) return@setOnClickListener

            val resultado = dbHelper.addUser(
                email = email,
                pass = senha,
                nome = nome,
                telefone = telefone,
                empresa = empresa
            )

            if (resultado > -1) {
                SessionManager(this).saveUserEmail(email)
                Toast.makeText(this, "Conta criada com sucesso!", Toast.LENGTH_LONG).show()
                finish()
            } else {
                Toast.makeText(this, "Erro ao criar conta. Tente novamente.", Toast.LENGTH_LONG).show()
            }
        }
    }
}