<div align="center">

<img src="app/src/main/res/drawable-nodpi/logo.png" alt="Logo do ZenEstoque" width="96" />

# ZenEstoque (Android nativo em Kotlin)

**Seu estoque organizado, em qualquer lugar.**

Aplicativo de controle de estoque, caixa e validade para mercados, mercearias, hortifrútis e padarias.
É a versão **Android nativa**, escrita em **Kotlin** com **Jetpack Compose**, do app ZenEstoque em React Native
(que por sua vez é a versão para celular do sistema web em PHP).

![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Room](https://img.shields.io/badge/banco-Room%20%2F%20SQLite%20v4-6C3FC5)
![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-3DDC84?logo=android&logoColor=white)
![Idioma](https://img.shields.io/badge/idioma-PT--BR-009C3B)

</div>

---

## Sumário

1. [O que é o ZenEstoque](#-o-que-é-o-zenestoque)
2. [Principais funcionalidades](#-principais-funcionalidades)
3. [Como abrir no Android Studio](#-como-abrir-no-android-studio)
4. [Como rodar no celular ou no emulador](#-como-rodar-no-celular-ou-no-emulador)
5. [Gerar o APK](#-gerar-o-apk)
6. [Primeiro acesso](#-primeiro-acesso)
7. [Como usar, passo a passo](#-como-usar-passo-a-passo)
8. [Regras de negócio](#-regras-de-negócio)
9. [Banco de dados](#️-banco-de-dados)
10. [Estrutura do projeto](#-estrutura-do-projeto)
11. [Do React Native para o Kotlin](#-do-react-native-para-o-kotlin)
12. [Testes](#-testes)
13. [Problemas comuns](#️-problemas-comuns)
14. [Próximos passos](#-próximos-passos)

---

## 📦 O que é o ZenEstoque

O ZenEstoque ajuda o pequeno comércio a saber **o que tem**, **onde está**, **quando vence** e **quanto vendeu**.
Tudo roda no próprio celular: os dados ficam num banco SQLite dentro do aparelho e o app funciona sem internet.

Este projeto é a conversão do app React Native (pasta `ZenEstoque-React-Native-main`) para Android nativo.
As **18 telas**, as **regras de negócio**, as **mensagens**, as **cores** e o **banco (versão 4)** são os mesmos;
mudou só a tecnologia por baixo.

## ✨ Principais funcionalidades

| Área | O que faz |
|---|---|
| 🏠 **Início** | Valor do estoque, itens guardados, vendas e faturamento do dia, atalhos e alertas de estoque baixo e de vencimento. |
| 🏷️ **Produtos** | Cadastro com preço, custo, lucro e margem calculados na hora, código de barras, estoque mínimo, fornecedor e **validade padrão**. |
| 📦 **Estoque** | Quantidade por local, ocupação de cada armazenamento, entrada, saída, transferência entre locais e ajuste (perda, avaria, inventário). |
| 🛒 **Vender (caixa)** | Busca por nome ou código de barras, carrinho, desconto, formas de pagamento, troco e recibo. |
| 🧾 **Vendas** | Lista de pedidos com resumo financeiro, recibo e cancelamento com devolução ao estoque. |
| ⏳ **Validades** | Central de avisos com cores: 🟢 mais de 7 dias, 🟡 de 3 a 7 dias, 🔴 até 2 dias, e os vencidos à parte. |
| 💸 **Promoção automática** | Lotes perto de vencer entram sozinhos em promoção no caixa (padrão 15% e 30%), sem nunca vender abaixo do custo. |
| 📊 **Relatórios** | Faturamento por dia, lucro, ticket médio, mais vendidos, formas de pagamento, categorias e dinheiro parado por local. |
| 📤 **Exportação** | Vendas, resumo gerencial e validades em **Excel (CSV)**, enviado pelo menu de compartilhar, e em **PDF** pela impressão do Android ("Salvar como PDF"). |
| 🛍️ **Reposição** | Lista de compras dos produtos abaixo do mínimo, agrupada por fornecedor, com custo estimado. |
| 🔁 **Movimentações** | Histórico de cada entrada e saída, com saldo antes e depois e quem fez. |
| 👥 **Usuários** | O administrador libera cadastros novos, bloqueia acessos e define outros administradores. |
| 🗂️ **Cadastros auxiliares** | Categorias, marcas, tipos, períodos, locais de armazenamento, fornecedores e formas de pagamento. |
| 🎨 **Conforto** | Tema escuro, fonte grande e layout que se adapta a celular, tablet e tela larga. |

O app já vem com os **produtos de exemplo** do app React Native, entre eles **44 perecíveis de mercado e feira**
(banana, alface, pão francês, leite, frango, peixe, ovos...) com a validade padrão de cada um já cadastrada.

## 🧑‍💻 Como abrir no Android Studio

### O que você precisa

- **Android Studio** Ladybug (2024.2) ou mais novo: <https://developer.android.com/studio>
  (ele já traz o **JDK 17** e o **Android SDK**).
- Na primeira abertura, internet para o Gradle baixar as dependências.

### Passo a passo

1. Abra o Android Studio e clique em **Open** (Abrir).
2. Escolha a pasta **`ZenEstoque-Kotlin`** (a que tem o arquivo `settings.gradle.kts`).
3. Espere o **Gradle Sync** terminar (barra de progresso embaixo). Na primeira vez demora alguns minutos.
4. Se o Android Studio pedir para instalar o **SDK 35** ou o **Build Tools**, aceite.

> O arquivo `local.properties` (com o caminho do SDK) é criado pelo próprio Android Studio. Ele não vai no projeto
> porque o caminho muda de um computador para outro.

## ▶️ Como rodar no celular ou no emulador

**No emulador**

1. Menu **Tools › Device Manager › Create Virtual Device**, escolha um Pixel e uma imagem do Android 14 ou 15.
2. Na barra de cima, selecione a configuração **app** e o emulador criado.
3. Clique em **Run ▶** (ou `Shift + F10`).

**No celular Android**

1. No celular, ative as **Opções do desenvolvedor** (toque 7 vezes em *Configurações › Sobre o telefone › Número da versão*)
   e ligue a **Depuração USB**.
2. Conecte o cabo USB, aceite o aviso de depuração no celular e escolha o aparelho na barra do Android Studio.
3. Clique em **Run ▶**.

Na primeira abertura o app cria o banco com os dados de exemplo e mostra a tela de login.

**Pelo terminal** (na pasta do projeto):

```bash
./gradlew installDebug        # instala no celular/emulador conectado (Windows: gradlew.bat installDebug)
```

## 📲 Gerar o APK

| Como | Resultado |
|---|---|
| Android Studio: **Build › Build App Bundle(s) / APK(s) › Build APK(s)** | `app/build/outputs/apk/debug/app-debug.apk` |
| Terminal: `./gradlew assembleDebug` | O mesmo APK de debug, para instalar e testar |
| Android Studio: **Build › Generate Signed App Bundle / APK** | APK ou AAB assinado para distribuir ou publicar na Play Store |

O APK de debug pode ser enviado para o celular (WhatsApp, Drive, cabo) e instalado direto, permitindo
"instalar apps de fontes desconhecidas".

## 🔑 Primeiro acesso

| Campo | Valor |
|---|---|
| Email | `teste@teste.com` |
| Senha | `12345678` |
| Perfil | Administrador |

**Criar conta:** na aba *Criar conta* qualquer pessoa se cadastra, mas entra como **pendente**.
Ela só consegue entrar depois que um administrador libera o acesso em *Mais › Usuários e acessos*.

| Perfil | Pode |
|---|---|
| **Operador** | Vender, dar desconto de até 10%, dar entrada e saída no estoque e consultar tudo. |
| **Administrador** | Tudo do operador, mais desconto de até 50%, vender abaixo do custo, cancelar vendas, liberar e bloquear usuários e configurar a promoção automática. |

## 📱 Como usar, passo a passo

### 1. Cadastrar um produto

*Produtos › Novo › Produto* (ou *Início › Cadastro*). Preencha nome, preço de venda e custo; o app mostra o lucro e a
margem enquanto você digita. Em **Validade padrão (dias)** escolha um atalho (1, 3, 7, 15, 30, 90 ou 180) ou deixe
*Não vence* para produtos que não estragam.

### 2. Dar entrada no estoque

*Início › Entrada*. Escolha o produto, o local e a quantidade. Para perecíveis, a **data de validade já vem
preenchida** com hoje mais a validade padrão do produto. Se você mudar a data, o app cria um **lote novo**, para não
misturar mercadorias com vencimentos diferentes.

### 3. Vender

Toque no botão roxo **Vender**, no centro da barra de baixo.

1. Toque nos produtos para colocá-los no carrinho (ou busque pelo nome; digitar o código de barras e apertar Enter adiciona direto).
2. Toque na barra **Total / Finalizar**, ajuste as quantidades e, se quiser, aplique um desconto.
3. Escolha a forma de pagamento. Em dinheiro, informe o valor recebido e o app calcula o troco.
4. Toque em **Confirmar venda**. O recibo aparece na hora e o estoque é baixado.

Produtos perto de vencer aparecem com a etiqueta **−15%** ou **−30%** e o preço antigo riscado.

### 4. Acompanhar as validades

Toque no **sino** do topo (o número mostra quantos avisos existem) ou em *Mais › Validades*.
Os quadrados coloridos funcionam como filtro. Em cada lote dá para **Vender agora** ou, se já venceu,
**Dar baixa (perda)**.

### 5. Ver relatórios e exportar

*Mais › Relatórios*. Escolha 7 ou 30 dias. No cartão **Exportar relatório** escolha o tipo
(Vendas para o contador, Resumo gerencial ou Validades) e toque em:

- **Excel**: gera um `.csv` (separado por `;`, abre direto no Excel) e abre o menu de compartilhar (WhatsApp, e-mail, Drive...);
- **PDF**: abre a impressão do Android; escolha **Salvar como PDF**.

### 6. Repor mercadoria

*Mais › Reposição* mostra o que está abaixo do mínimo, separado por fornecedor, com a quantidade sugerida
e quanto a compra vai custar.

### 7. Personalizar

Toque na sua inicial no canto superior direito para abrir o menu: perfil, ajuda, **tema escuro**,
**fonte grande**, notificações e sair da conta. As escolhas ficam salvas no aparelho.

## 📏 Regras de negócio

**Estoque**
- Não dá para tirar mais do que existe.
- O estoque baixo é calculado pelo **total do produto** em todos os locais, comparado ao estoque mínimo.
- Toda entrada, saída, transferência e ajuste grava uma linha no histórico de movimentações.
- Não dá para excluir categoria, marca, tipo ou fornecedor que tenha produtos, nem produto ou local com estoque.

**Caixa**
- A forma de pagamento é obrigatória. Em dinheiro, o valor recebido precisa cobrir o total.
- A baixa sai primeiro do lote que **vence antes** (FEFO).
- Desconto de até 10% para operador e de até 50% para administrador.
- Vender abaixo do custo e cancelar uma venda são ações só do administrador. Ao cancelar, o estoque volta.

**Validade e promoção**
- 🟢 Verde: mais de 7 dias · 🟡 Amarelo: de 3 a 7 dias · 🔴 Vermelho: até 2 dias · ⛔ Vencido.
- Lote vencido **não pode ser vendido**; o caminho é dar baixa como perda.
- Promoção automática padrão: **15%** na faixa amarela e **30%** na vermelha. O administrador muda os
  percentuais ou desliga a promoção na tela Validades.
- O preço promocional **nunca fica abaixo do custo**.

Toda operação que mexe em mais de uma tabela (venda, cancelamento, transferência, entrada) roda dentro de uma
**transação do Room** (`db.withTransaction`): ou tudo é gravado, ou nada.

## 🗄️ Banco de dados

O app usa **Room**, a camada oficial do Android sobre o **SQLite**. O arquivo do banco é `zenestoque.db`, dentro da
pasta privada do app no aparelho. As tabelas e colunas têm **os mesmos nomes** do `zenestoque.sql` do sistema PHP
(`produto`, `estoque`, `venda`, `pedido`, `users`, `id_produto`, `data_validade`...), então um SQL escrito para o MySQL
se lê igual aqui.

| Versão | O que trouxe |
|---|---|
| **v1** | Tabelas do PHP: `status`, `categoria`, `tipo`, `marca`, `periodo`, `armazenamento`, `produto`, `estoque`, `venda`, `users` |
| **v2** | `fornecedor`, `forma_pagamento`, `movimentacao`; código de barras, estoque mínimo, lote e validade |
| **v3** | `pedido` (caixa), cancelamento de vendas, status Bloqueado |
| **v4** | `configuracao` (promoção), validade padrão por produto, % de promoção na venda, catálogo de perecíveis |

O app Kotlin já nasce na **versão 4** (`@Database(version = 4)` em `AppDatabase.kt`). Na primeira abertura o
`Seed.popularSeVazio()` grava os dados iniciais. Para uma mudança futura no banco:

1. altere a entidade em `data/local/Entidades.kt`;
2. suba a versão para 5 em `AppDatabase.kt`;
3. escreva uma `Migration(4, 5)` com o `ALTER TABLE` e registre com `.addMigrations(...)` em `AppDatabase.criar()`.

Assim quem já usa o app não perde os dados. As tabelas, colunas e o SQL equivalente para o MySQL do PHP estão em
[BANCO_DE_DADOS.md](BANCO_DE_DADOS.md).

> Os dados do app React Native (AsyncStorage) e os do app Kotlin (SQLite) ficam em lugares diferentes;
> instalar este app não importa os dados do outro.

## 🧱 Estrutura do projeto

```text
ZenEstoque-Kotlin/
├── README.md                     # Este arquivo
├── BANCO_DE_DADOS.md             # Tabelas, versões e SQL equivalente para o MySQL
├── settings.gradle.kts           # Nome do projeto e repositórios
├── build.gradle.kts              # Plugins (Android, Kotlin, Compose, KSP)
├── gradle/libs.versions.toml     # Versões de todas as bibliotecas (version catalog)
├── gradlew / gradlew.bat         # Gradle Wrapper (não precisa instalar o Gradle)
└── app/
    ├── build.gradle.kts          # Configuração do app (SDK, Compose, Room, dependências)
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/              # Logo, ícone do app, cores, tema da janela
        │   └── java/br/com/zenestoque/
        │       ├── MainActivity.kt      # Abre o banco, restaura a sessão e monta as rotas (NavHost)
        │       ├── AppContainer.kt      # Injeção de dependências manual, preferências e sessão
        │       ├── data/
        │       │   ├── local/           # Room: Entidades.kt (tabelas), Daos.kt, AppDatabase.kt,
        │       │   │                    #       Seed.kt (dados iniciais), Catalogo.kt (perecíveis)
        │       │   └── repository/      # Regras de negócio, um repositório por assunto
        │       │                        #   (Produto, Estoque, Pedido/Venda, Validade, Relatório...)
        │       ├── ui/
        │       │   ├── theme/Tema.kt    # Cores (claro e escuro) e fonte grande
        │       │   ├── components/      # Ui.kt (cartões, botões, busca, modais...), AppLayout, Recibo
        │       │   ├── navigation/      # Rotas, Navegador (irPara/voltar/redirecionar)
        │       │   └── screens/         # As 18 telas
        │       └── util/                # Formatação, busca/paginação, validade/FEFO, exportação
        └── test/                        # Testes (regras e fluxo do app)
```

**Tecnologias:** Kotlin 2.0, Jetpack Compose (Material 3), Navigation Compose, Room 2.6 (SQLite) com KSP,
Coroutines, SharedPreferences. `compileSdk`/`targetSdk` 35, `minSdk` 24 (Android 7.0).

**Arquitetura:** cada tela é uma função `@Composable` que lê e grava pelos repositórios. Os repositórios são o
equivalente aos DAOs do app React Native (que por sua vez espelham os `*Dao.php` e `controller*.php` do PHP).

## 🔁 Do React Native para o Kotlin

| React Native | Kotlin / Android |
|---|---|
| `App.js` + React Navigation | `MainActivity.kt` + Navigation Compose (`NavHost`) |
| `src/navigation/rotas.js` (`irPara`, `voltar`, `redirecionar`) | `ui/navigation/Navegacao.kt` (`Navegador`) |
| `src/components/ui.js` | `ui/components/Ui.kt` |
| `src/components/AppLayout.js` / `Recibo.js` | `ui/components/AppLayout.kt` / `Recibo.kt` |
| `src/theme` (ThemeContext) | `ui/theme/Tema.kt` (`ZenEstoqueTheme`, `Zen.cores`, `fs()`) |
| `src/context/AuthContext.js` + `services/session.js` | `Sessao` em `AppContainer.kt` (StateFlow do usuário logado) |
| AsyncStorage (`src/database/db.js`) | Room / SQLite (`data/local/`) |
| `src/database/seed.js` / `catalogo.js` | `data/local/Seed.kt` / `Catalogo.kt` |
| `src/dao/*.js` | `data/repository/*.kt` |
| `src/config/entidades.js` | `ui/screens/ConfigEntidades.kt` |
| `src/utils/*.js` | `util/*.kt` |
| `useFocusEffect` (recarregar ao voltar para a tela) | `LaunchedEffect` (a tela recarrega ao voltar a ser exibida) |
| `Share.share` (relatório em texto) | `Intent.ACTION_SEND` com o arquivo `.csv` e `PrintManager` para o PDF |
| Ionicons | Material Icons (Rounded / Outlined) |

| Tela do app | Arquivo Kotlin | Arquivo no PHP |
|---|---|---|
| Login | `LoginScreen.kt` | login.php |
| Início | `HomeScreen.kt` | index.php |
| Estoque / Adicionar ao estoque | `EstoqueScreen.kt` / `CadastroEstoqueScreen.kt` | estoque.php / cadastroEstoque.php |
| Produtos / Cadastro de produto | `ProdutosScreen.kt` / `ProdutoFormScreen.kt` | produtos.php / cadastroProduto.php / editarProduto.php |
| Vendas | `VendasScreen.kt` | vendas.php |
| Mais | `GerenciarScreen.kt` | editar.php |
| Cadastros auxiliares | `CadastrosScreen.kt` (lista e formulário) | categorias, marcas, tipos, períodos e armazenamentos |
| Ajuda / Perfil | `AjudaScreen.kt` / `PerfilScreen.kt` | ajuda.php / perfil.php |
| Vender, Relatórios, Reposição, Validades, Movimentações, Usuários | `VenderScreen.kt`, `RelatoriosScreen.kt`, `ReposicaoScreen.kt`, `ValidadesScreen.kt`, `MovimentacoesScreen.kt`, `UsuariosScreen.kt` | Novas no app |

## 🧪 Testes

```bash
./gradlew testDebugUnitTest
```

- `RegrasTest`: formatação em reais, datas, faixas de validade, baixa por lote (FEFO) e o CSV do Excel.
- `FluxoAppTest`: abre o app com o **Robolectric** (sem emulador), faz login, passa pelas 18 telas e faz uma venda
  completa no caixa. Na primeira execução o Robolectric baixa uma imagem do Android (cerca de 150 MB).

No Android Studio, clique com o botão direito na pasta `app/src/test` e escolha **Run 'Tests in ...'**.

## 🛠️ Problemas comuns

| Problema | Solução |
|---|---|
| "SDK location not found" | Abra o projeto pelo Android Studio (ele cria o `local.properties`) ou crie o arquivo com `sdk.dir=C:\\Users\\SEU_USUARIO\\AppData\\Local\\Android\\Sdk`. |
| Gradle Sync falha baixando dependências | Confira a internet e clique em **File › Sync Project with Gradle Files**. Atrás de proxy, configure em *Settings › HTTP Proxy*. |
| "Unsupported Java version" | Em *Settings › Build Tools › Gradle › Gradle JDK*, escolha o **JDK 17** (ou o "jbr-17" que vem com o Android Studio). |
| "Seu cadastro ainda não foi liberado" | Entre como administrador e libere em *Mais › Usuários e acessos*. |
| Quero voltar aos dados de exemplo | No celular: *Configurações › Apps › ZenEstoque › Armazenamento › Limpar dados*. No Android Studio: desinstale o app e rode de novo. |
| O PDF não aparece | Na tela de impressão, troque a impressora para **Salvar como PDF** e toque no ícone de PDF. |

## 🧭 Próximos passos

- Ler código de barras com a câmera (CameraX + ML Kit).
- Notificação no celular quando um lote entrar na faixa vermelha (WorkManager + notificações).
- Sincronizar com o banco MySQL do sistema PHP por uma API (Retrofit).
- Foto de perfil (Photo Picker).
- Migrar para ViewModel + Hilt se o app crescer.

---

<div align="center">

Feito por **Eduardo**, **Rafaela** e **Vinicius**.

</div>
