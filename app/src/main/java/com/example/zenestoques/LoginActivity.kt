package com.example.zenestoques

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doOnTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class LoginActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        dbHelper = DatabaseHelper(this)

        val btnVoltar = findViewById<ImageButton>(R.id.btnVoltarLogin)
        val tilEmail = findViewById<TextInputLayout>(R.id.tilEmailLogin)
        val etEmail = findViewById<TextInputEditText>(R.id.etEmailLogin)
        val tilSenha = findViewById<TextInputLayout>(R.id.tilSenhaLogin)
        val etSenha = findViewById<TextInputEditText>(R.id.etSenhaLogin)
        val btnEntrar = findViewById<MaterialButton>(R.id.btnEntrar)

        etEmail.doOnTextChanged { _, _, _, _ -> tilEmail.error = null }
        etSenha.doOnTextChanged { _, _, _, _ -> tilSenha.error = null }

        btnVoltar.setOnClickListener {
            finish()
        }

        btnEntrar.setOnClickListener {
            val email = etEmail.text?.toString()?.trim().orEmpty()
            val senha = etSenha.text?.toString()?.trim().orEmpty()

            var temErro = false

            if (email.isEmpty()) {
                tilEmail.error = "Preencha o e-mail"
                temErro = true
            }
            if (senha.isEmpty()) {
                tilSenha.error = "Preencha a senha"
                temErro = true
            }

            if (temErro) return@setOnClickListener

            val loginSucesso = dbHelper.checkUser(email, senha)
            if (loginSucesso) {
                SessionManager(this).saveUserEmail(email)
                Toast.makeText(this, "Sessão iniciada com sucesso!", Toast.LENGTH_SHORT).show()

                val intent = Intent(this, HomeActivity::class.java)
                startActivity(intent)
                finish()
            } else {
                tilSenha.error = "E-mail ou senha incorretos."
            }
        }
    }
}