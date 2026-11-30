# Banco de dados (versão Kotlin)

> **Nota sobre a versão Kotlin:** neste projeto o banco é Room sobre SQLite, no arquivo `zenestoque.db`, e já começa na versão 4 (com todas as tabelas e colunas descritas abaixo). Onde este documento cita `src/database/db.js`, o equivalente no Kotlin fica em `app/src/main/java/br/com/zenestoque/data/local/` (entidades, DAOs, `AppDatabase` e `Seed`).

---

# Banco de dados do ZenEstoque (versão 4)

O app guarda o banco no próprio aparelho (AsyncStorage), com as mesmas tabelas do `zenestoque.sql` do sistema PHP.
A versão 2 acrescenta 3 tabelas e novas colunas. A ideia é que o app controle melhor **de quem a mercadoria vem**,
**quando ela vence**, **quanto cada venda rendeu** e **quem mexeu no estoque**.

## Atualização automática

Quem já usa o app não perde nada. Na primeira abertura depois da atualização, o app percebe que o banco
está na versão 1 e roda a migração (`MIGRACOES[2]` em `src/database/db.js`):

- cria as tabelas novas com os dados iniciais;
- coloca valores padrão nas colunas novas (estoque mínimo 30, lote vazio, sem validade);
- completa as vendas antigas com o preço e o custo atuais do produto.

Instalação nova já começa direto na versão 2. Futuras mudanças entram como `MIGRACOES[3]`, `MIGRACOES[4]`...

## Tabelas novas

| Tabela | Para que serve | Colunas |
|---|---|---|
| `fornecedor` | Quem abastece a loja | id_fornecedor, nome, cnpj, telefone, email, contato, id_status |
| `forma_pagamento` | Como o cliente pagou | id_forma_pagamento, nome (Dinheiro, Pix, Cartão de débito, Cartão de crédito, Vale-alimentação) |
| `movimentacao` | Histórico de tudo que entra e sai do estoque | id_movimentacao, id_estoque, id_produto, id_armazenamento, tipo (entrada/saida/ajuste), quantidade, saldo_anterior, saldo_atual, id_user, id_venda, observacao, created_at |

## Colunas novas

| Tabela | Coluna | Uso |
|---|---|---|
| `produto` | `codigo_barras` | EAN ou código interno; não pode repetir |
| `produto` | `estoque_minimo` | Abaixo disso o item aparece como "estoque baixo" (antes era fixo em 30 para tudo) |
| `produto` | `id_fornecedor` | FK para `fornecedor` |
| `produto` | `created_at`, `updated_at` | Datas de cadastro e da última alteração |
| `estoque` | `lote`, `data_validade` | Controle de validade; itens a 30 dias ou menos do vencimento geram alerta |
| `estoque` | `updated_at` | Última mudança de quantidade |
| `venda` | `valor_unitario`, `custo_unitario`, `valor_total` | Preço e custo **do momento da venda**: se o preço do produto mudar depois, o faturamento antigo não muda |
| `venda` | `id_forma_pagamento` | FK para `forma_pagamento` |
| `venda` | `id_user` | Quem registrou a venda |
| `venda` | `observacao` | Texto livre |
| `users` | `created_at` | Data do cadastro |

## Regras de exclusão (chaves estrangeiras)

- Fornecedor com produtos não pode ser excluído.
- Forma de pagamento usada em vendas não pode ser excluída.
- As regras que já existiam continuam (produto com estoque ou vendas, local com estoque etc.).

## Onde aparece no app

- **Estoque:** filtros Todos / Baixo / Validade com contadores, lote e validade no cartão, forma de pagamento na saída, observação na entrada e um botão de relógio que abre o histórico.
- **Movimentações:** tela nova com cada entrada e saída, o saldo antes e depois, quem fez e quando.
- **Vendas:** faturamento e lucro totais e do dia, valor de cada venda, forma de pagamento e vendedor.
- **Início:** estoque baixo pelo mínimo de cada produto e a nova seção "Vencendo em breve".
- **Produtos:** código de barras, fornecedor, estoque mínimo e quantidade total em estoque.
- **Gerenciar:** cadastros de Fornecedores e Formas de Pagamento, além do atalho para o histórico.

## Mesma mudança no MySQL do sistema PHP

Se quiser levar a estrutura para o banco do PHP, este é o SQL equivalente. Ele só altera a estrutura, as telas PHP continuam iguais.

```sql
CREATE TABLE fornecedor (
  id_fornecedor INT AUTO_INCREMENT PRIMARY KEY,
  nome VARCHAR(150) NOT NULL,
  cnpj VARCHAR(18),
  telefone VARCHAR(20),
  email VARCHAR(120),
  contato VARCHAR(100),
  id_status INT,
  FOREIGN KEY (id_status) REFERENCES status(id_status)
);

CREATE TABLE forma_pagamento (
  id_forma_pagamento INT AUTO_INCREMENT PRIMARY KEY,
  nome VARCHAR(60) NOT NULL
);

ALTER TABLE produto
  ADD codigo_barras VARCHAR(50) NULL UNIQUE,
  ADD estoque_minimo INT NOT NULL DEFAULT 30,
  ADD id_fornecedor INT NULL,
  ADD created_at DATETIME NULL,
  ADD updated_at DATETIME NULL,
  ADD FOREIGN KEY (id_fornecedor) REFERENCES fornecedor(id_fornecedor);

ALTER TABLE estoque
  ADD lote VARCHAR(40) NULL,
  ADD data_validade DATE NULL,
  ADD updated_at DATETIME NULL;

ALTER TABLE venda
  ADD valor_unitario DECIMAL(10,2) NULL,
  ADD custo_unitario DECIMAL(10,2) NULL,
  ADD valor_total DECIMAL(10,2) NULL,
  ADD id_forma_pagamento INT NULL,
  ADD id_user INT NULL,
  ADD observacao VARCHAR(255) NULL,
  ADD FOREIGN KEY (id_forma_pagamento) REFERENCES forma_pagamento(id_forma_pagamento),
  ADD FOREIGN KEY (id_user) REFERENCES users(id_user);

ALTER TABLE users ADD created_at DATETIME NULL;

CREATE TABLE movimentacao (
  id_movimentacao INT AUTO_INCREMENT PRIMARY KEY,
  id_estoque INT,
  id_produto INT,
  id_armazenamento INT,
  tipo ENUM('entrada','saida','ajuste') NOT NULL,
  quantidade INT NOT NULL,
  saldo_anterior INT NOT NULL,
  saldo_atual INT NOT NULL,
  id_user INT NULL,
  id_venda INT NULL,
  observacao VARCHAR(255),
  created_at DATETIME NOT NULL,
  FOREIGN KEY (id_estoque) REFERENCES estoque(id_estoque),
  FOREIGN KEY (id_produto) REFERENCES produto(id_produto),
  FOREIGN KEY (id_armazenamento) REFERENCES armazenamento(id_armazenamento),
  FOREIGN KEY (id_user) REFERENCES users(id_user),
  FOREIGN KEY (id_venda) REFERENCES venda(id_venda)
);

INSERT INTO forma_pagamento (nome) VALUES
  ('Dinheiro'), ('Pix'), ('Cartão de débito'), ('Cartão de crédito'), ('Vale-alimentação');

-- Vendas antigas: guarda o preço e o custo atuais
UPDATE venda v JOIN produto p ON p.id_produto = v.id_produto
SET v.valor_unitario = p.preco, v.custo_unitario = p.custo, v.valor_total = p.preco * v.quantidade
WHERE v.valor_unitario IS NULL;
```

Os nomes das colunas do SQL acima são os mesmos do app, mas o SQL não foi rodado num MySQL de verdade. Teste numa cópia do banco antes.

---

# Versão 3: pedidos, caixa e controle de acesso

A versão 3 transforma a saída de estoque num **caixa de verdade** (um pedido com vários itens, desconto e troco) e
coloca regras de **quem pode fazer o quê**. A migração (`MIGRACOES[3]` em `src/database/db.js`) roda sozinha na
primeira abertura e não perde dados:

- cria a tabela `pedido`;
- cada venda antiga vira um pedido de um item (com o mesmo valor, data e forma de pagamento);
- acrescenta o status "Bloqueado" (id 5);
- usuários sem nível viram operador, sem status viram ativos; se não houver administrador, o primeiro usuário ativo vira administrador.

## Tabela nova

| Tabela | Para que serve | Colunas |
|---|---|---|
| `pedido` | Uma venda do caixa (cupom), com um ou mais itens | id_pedido, data_pedido, created_at, id_user, id_forma_pagamento, id_periodo, subtotal, desconto, total, valor_recebido, troco, quantidade_itens, status (concluido/cancelado), observacao, cancelado_em, cancelado_por, motivo_cancelamento |

## Colunas e valores novos

| Tabela | Coluna / valor | Uso |
|---|---|---|
| `venda` | `id_pedido` | Cada linha de `venda` agora é um item do pedido |
| `venda` | `cancelada` | Item de pedido cancelado; não entra no faturamento |
| `status` | id 5 "Bloqueado" | Usuário bloqueado não entra no sistema |
| `movimentacao.tipo` | `perda`, `transferencia`, `estorno` | Avaria/vencido/furto, troca de local e devolução de venda cancelada |

## Regras de negócio

- **Caixa:** forma de pagamento obrigatória; em dinheiro, o valor recebido precisa cobrir o total e o troco é calculado.
- **Estoque na venda:** não vende mais do que existe; a baixa sai primeiro do lote que vence antes (FEFO).
- **Desconto:** operador até 10%, administrador até 50%. Só o administrador vende abaixo do custo.
- **Cancelamento:** só o administrador cancela, com motivo; o estoque volta e fica registrado como estorno.
- **Período:** escolhido automaticamente pela hora da venda.
- **Transferência:** move entre locais levando lote e validade, sem gerar venda.
- **Ajuste/inventário:** exige motivo; perdas (avaria, vencido, furto, uso interno) aparecem separadas no histórico.
- **Estoque mínimo:** vale para o total do produto somando todos os locais.
- **Usuários:** cadastro novo fica pendente até o administrador liberar; bloqueado não entra; ninguém altera o próprio acesso e sempre sobra pelo menos um administrador ativo.

## Telas novas da versão 3

- **Vender (botão do meio):** grade de produtos, busca por nome ou código de barras, carrinho, desconto, troco e recibo.
- **Vendas:** lista de pedidos com recibo e cancelamento.
- **Relatórios:** faturamento por dia, lucro e margem, ticket médio, mais vendidos, formas de pagamento, categorias e dinheiro parado por local.
- **Reposição:** lista de compras por fornecedor com a quantidade sugerida (até o dobro do mínimo) e o custo estimado.
- **Usuários:** liberar, recusar, bloquear e definir administrador.
- **Mais:** central com operações, cadastros e conta.

## SQL equivalente para o MySQL do PHP (versão 3)

```sql
INSERT INTO status (id_status, nome) VALUES (5, 'Bloqueado');

CREATE TABLE pedido (
  id_pedido INT AUTO_INCREMENT PRIMARY KEY,
  data_pedido DATE NOT NULL,
  created_at DATETIME NOT NULL,
  id_user INT NULL,
  id_forma_pagamento INT NULL,
  id_periodo INT NULL,
  subtotal DECIMAL(10,2) NOT NULL,
  desconto DECIMAL(10,2) NOT NULL DEFAULT 0,
  total DECIMAL(10,2) NOT NULL,
  valor_recebido DECIMAL(10,2) NULL,
  troco DECIMAL(10,2) NOT NULL DEFAULT 0,
  quantidade_itens INT NOT NULL,
  status ENUM('concluido','cancelado') NOT NULL DEFAULT 'concluido',
  observacao VARCHAR(255),
  cancelado_em DATETIME NULL,
  cancelado_por INT NULL,
  motivo_cancelamento VARCHAR(255) NULL,
  FOREIGN KEY (id_user) REFERENCES users(id_user),
  FOREIGN KEY (id_forma_pagamento) REFERENCES forma_pagamento(id_forma_pagamento),
  FOREIGN KEY (id_periodo) REFERENCES periodo(id_periodo),
  FOREIGN KEY (cancelado_por) REFERENCES users(id_user)
);

ALTER TABLE venda
  ADD id_pedido INT NULL,
  ADD cancelada TINYINT(1) NOT NULL DEFAULT 0,
  ADD FOREIGN KEY (id_pedido) REFERENCES pedido(id_pedido);

ALTER TABLE movimentacao
  MODIFY tipo ENUM('entrada','saida','ajuste','perda','transferencia','estorno') NOT NULL;

-- Vendas antigas: um pedido por venda (rodar uma vez)
INSERT INTO pedido (data_pedido, created_at, id_user, id_forma_pagamento, id_periodo,
                    subtotal, total, quantidade_itens, observacao)
SELECT data_venda, NOW(), id_user, id_forma_pagamento, id_periodo,
       valor_total, valor_total, quantidade, CONCAT('venda#', id_venda)
FROM venda WHERE id_pedido IS NULL;
UPDATE venda v JOIN pedido p ON p.observacao = CONCAT('venda#', v.id_venda)
SET v.id_pedido = p.id_pedido;
UPDATE pedido SET observacao = '' WHERE observacao LIKE 'venda#%';
```

Como na versão 2, este SQL não foi rodado num MySQL de verdade. Teste numa cópia do banco antes.

---

# Versão 4: validade de perecíveis, promoção automática e exportação

A migração `MIGRACOES[4]` roda sozinha na primeira abertura. Ela cria a tabela `configuracao` e põe o prazo de validade nos produtos que já existiam. Também cadastra o catálogo de perecíveis (44 produtos de mercado e feira), mais as categorias Legumes, Peixes e Ovos, três fornecedores e os locais Bancada Hortifruti e Câmara Fria. Nada é duplicado, porque tudo é procurado pelo nome antes de ser criado. A migração não mexe no estoque de quem já usa o app: os lotes de exemplo só aparecem numa instalação nova.

## Tabela e colunas novas

| Tabela | Coluna | Uso |
|---|---|---|
| `produto` | `validade_dias` | Prazo padrão em dias (banana 7, alface 4, pão francês 1...). Vazio = não perecível |
| `venda` | `promocao_pct` | Percentual da promoção de validade aplicada naquele lote |
| `configuracao` (nova) | `id_configuracao`, `promo_ativa`, `promo_amarelo`, `promo_vermelho` | Liga/desliga a promoção automática e define os descontos (padrão 15% e 30%) |

## Regras

- **Entrada no estoque:** a validade já vem preenchida com hoje + `validade_dias` (pode ser alterada). Perecível sem lote ganha lote automático `Laammdd`. Se a validade for diferente da do lote que já está no local, vira **lote novo**, para cada lote manter a própria data. Validade já vencida é recusada.
- **Cores:** verde = mais de 7 dias, amarelo = 3 a 7 dias, vermelho = até 2 dias, e vencido aparece à parte. O pedido falava em amarelo até 3 dias e vermelho até 2, e a faixa de 4 a 7 dias não tinha cor; ela ficou no amarelo, como "atenção".
- **Avisos:** o sino no topo de todas as telas mostra quantos lotes venceram ou vencem em até 7 dias e abre a tela Validades.
- **Vencido não vende:** lote vencido não conta como estoque no caixa e não sai na baixa automática. Ele tem o botão "Dar baixa (perda)", que vai para o histórico como perda por vencimento.
- **Promoção automática:** no caixa, o lote em vermelho sai com 30% e o lote em amarelo com 15% (o administrador ajusta). O preço nunca fica abaixo do custo. Como a baixa segue a ordem FEFO, os lotes em promoção são os primeiros a sair. O recibo mostra a economia.
- **Exportar (Relatórios):** gera três relatórios: Vendas (para o contador, com pedidos, total por dia e por forma de pagamento), Resumo gerencial e Validades. **Excel** baixa um `.csv` com `;` e acentos, que abre direto no Excel. **PDF** abre a impressão com o relatório formatado; é só escolher "Salvar como PDF". No celular, o conteúdo vai pelo menu de compartilhar.

## SQL equivalente para o MySQL do PHP (versão 4)

```sql
ALTER TABLE produto ADD validade_dias INT NULL;
ALTER TABLE venda ADD promocao_pct INT NOT NULL DEFAULT 0;

CREATE TABLE configuracao (
  id_configuracao INT AUTO_INCREMENT PRIMARY KEY,
  promo_ativa TINYINT(1) NOT NULL DEFAULT 1,
  promo_amarelo INT NOT NULL DEFAULT 15,
  promo_vermelho INT NOT NULL DEFAULT 30
);
INSERT INTO configuracao (promo_ativa, promo_amarelo, promo_vermelho) VALUES (1, 15, 30);

-- Exemplos de prazos padrão
UPDATE produto SET validade_dias = 7 WHERE nome LIKE 'Banana%';
UPDATE produto SET validade_dias = 4 WHERE nome LIKE 'Alface%';
```

O catálogo completo dos 44 produtos, com preço, custo e prazo, está em `src/database/catalogo.js`. Os prazos são estimativas comuns para o produto bem armazenado e podem ser ajustados no cadastro de cada produto.
