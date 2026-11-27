package com.example.zenestoques

import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doOnTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class FormProdutoActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private var produtoId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_form_produto)

        dbHelper = DatabaseHelper(this)

        val btnVoltar = findViewById<ImageButton>(R.id.btnVoltarFormProduto)
        val tvTituloForm = findViewById<TextView>(R.id.tvTituloForm)

        val tilNome = findViewById<TextInputLayout>(R.id.tilNomeProduto)
        val etNome = findViewById<TextInputEditText>(R.id.etNomeProduto)

        val tilNumero = findViewById<TextInputLayout>(R.id.tilNumeroProduto)
        val etNumero = findViewById<TextInputEditText>(R.id.etNumeroProduto)

        val tilCodigo = findViewById<TextInputLayout>(R.id.tilCodigoProduto)
        val etCodigo = findViewById<TextInputEditText>(R.id.etCodigoProduto)

        val tilPrecoCompra = findViewById<TextInputLayout>(R.id.tilPrecoCompra)
        val etPrecoCompra = findViewById<TextInputEditText>(R.id.etPrecoCompra)

        val tilPrecoVenda = findViewById<TextInputLayout>(R.id.tilPrecoVenda)
        val etPrecoVenda = findViewById<TextInputEditText>(R.id.etPrecoVenda)

        val btnSalvar = findViewById<MaterialButton>(R.id.btnSalvarProduto)

        etNome.doOnTextChanged { _, _, _, _ -> tilNome.error = null }
        etNumero.doOnTextChanged { _, _, _, _ -> tilNumero.error = null }
        etCodigo.doOnTextChanged { _, _, _, _ -> tilCodigo.error = null }
        etPrecoCompra.doOnTextChanged { _, _, _, _ -> tilPrecoCompra.error = null }
        etPrecoVenda.doOnTextChanged { _, _, _, _ -> tilPrecoVenda.error = null }

        produtoId = intent.getIntExtra("PRODUTO_ID", -1)

        if (produtoId != -1) {
            tvTituloForm.text = "Editar Produto"
            carregarDadosProduto(produtoId, etNome, etNumero, etCodigo, etPrecoCompra, etPrecoVenda)
        }

        btnVoltar.setOnClickListener {
            finish()
        }

        btnSalvar.setOnClickListener {
            val nome = etNome.text?.toString()?.trim().orEmpty()
            val numero = etNumero.text?.toString()?.trim().orEmpty()
            val codigo = etCodigo.text?.toString()?.trim().orEmpty()
            val precoCompraStr = etPrecoCompra.text?.toString()?.trim().orEmpty()
            val precoVendaStr = etPrecoVenda.text?.toString()?.trim().orEmpty()

            var temErro = false
            if (nome.isEmpty()) {
                tilNome.error = "Nome é obrigatório"
                temErro = true
            }
            if (numero.isEmpty()) {
                tilNumero.error = "Quantidade é obrigatória"
                temErro = true
            }
            if (codigo.isEmpty()) {
                tilCodigo.error = "Código é obrigatório"
                temErro = true
            }
            if (precoCompraStr.isEmpty()) {
                tilPrecoCompra.error = "Preço de compra é obrigatório"
                temErro = true
            }
            if (precoVendaStr.isEmpty()) {
                tilPrecoVenda.error = "Preço de venda é obrigatório"
                temErro = true
            }

            if (temErro) return@setOnClickListener

            val precoCompra = precoCompraStr.toDoubleOrNull() ?: 0.0
            val precoVenda = precoVendaStr.toDoubleOrNull() ?: 0.0

            if (produtoId == -1) {
                val idInserido = dbHelper.addProduct(nome, numero, codigo, precoCompra, precoVenda)
                if (idInserido > -1) {
                    Toast.makeText(this, "Produto salvo com sucesso!", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this, "Erro ao salvar", Toast.LENGTH_SHORT).show()
                }
            } else {
                val atualizado = dbHelper.updateProduct(produtoId, nome, numero, codigo, precoCompra, precoVenda)
                if (atualizado) {
                    Toast.makeText(this, "Produto atualizado!", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this, "Erro ao atualizar", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun carregarDadosProduto(
        id: Int,
        etNome: TextInputEditText,
        etNumero: TextInputEditText,
        etCodigo: TextInputEditText,
        etPrecoCompra: TextInputEditText,
        etPrecoVenda: TextInputEditText
    ) {
        val produtos = dbHelper.getAllProducts()
        val produto = produtos.find { it.id == id }

        if (produto != null) {
            etNome.setText(produto.nome)
            etNumero.setText(produto.numero)
            etCodigo.setText(produto.codigo)
            etPrecoCompra.setText(produto.precoCompra.toString())
            etPrecoVenda.setText(produto.precoVenda.toString())
        }
    }
}