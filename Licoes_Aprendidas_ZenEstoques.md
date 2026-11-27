# ZenEstoques - Lições Aprendidas & Resolução de Problemas
**Relatório Técnico de Desenvolvimento Android | Versão 1.0**

---

## 1. Resumo Executivo
Este documento apresenta uma síntese das **lições aprendidas**, decisões de arquitetura e **resolução de problemas enfrentados** durante o desenvolvimento do aplicativo móvel Android **ZenEstoques**.

O aplicativo tem como objetivo o gerenciamento de estoque de produtos, registro e histórico de vendas, autenticação de usuários e controle de perfil. Toda a solução foi desenvolvida com foco em modernização de interface, acessibilidade (WCAG), usabilidade e robustez no tratamento de dados com SQLite.

---

## 2. Lições Aprendidas

### • Arquitetura e Persistência SQLite (`DatabaseHelper`)
A gestão de estoque exige operações atômicas. Durante a venda de um produto, o abate no saldo de estoque deve ocorrer de forma síncrona com o registro do histórico. O uso de transações no SQLite evita inconsistências de dados caso haja falhas no meio do processo.

### • Design System & Modo Escuro (Material Design 3)
A hardcodificação de cores hexadecimais em layouts XML impede o funcionamento correto do Modo Escuro. A principal lição aprendida foi centralizar as cores em `colors.xml` e utilizar atributos semânticos do tema (como `?attr/colorSurface` e `?attr/colorPrimary`) em `themes.xml` para alternância automática e harmoniosa de temas.

### • Usabilidade Avançada com `TextInputLayout`
O uso de `EditText` brutos exige desenvolvimento manual para exibir rótulos e erros. A adoção do `TextInputLayout` do Material Design proporciona *Floating Labels*, alternadores de visibilidade de senha, botão de limpar texto e suporte nativo a mensagens de erro inline em tempo real.

### • Acessibilidade (WCAG 2.1 e Guidelines Android)
A acessibilidade não é opcional. Implementar áreas mínimas de toque de 48x48dp, incluir `contentDescription` explicativos em ícones para leitores de tela (TalkBack) e utilizar alturas adaptativas (`wrap_content` com `minHeight`) garante que o app funcione perfeitamente com fontes ampliadas.

---

## 3. Resolução de Problemas Enfrentados (Estudos de Caso)

### 📌 Caso 1: Erro de Linking de Recursos Android (`resource style/LabelStyle not found`)
- **Problema:** O build do aplicativo falhava com erro de linkagem de recursos, pois layouts XML (como `activity_cadastro.xml` e `activity_editar_perfil.xml`) referenciavam o estilo `@style/LabelStyle` que não estava definido no arquivo de temas.
- **Causa Raiz:** Falta de declaração centralizada do estilo no arquivo `res/values/themes.xml`.
- **Solução Aplicada:** Declaração e implementação dos estilos globais `LabelStyle` e `InputStyle` no `themes.xml` e posterior refatoração para componentes nativos do Material Design 3.

---

### 📌 Caso 2: Validação de Formulários com Toast vs. Mensagens de Erro Inline
- **Problema:** O aplicativo exibia mensagens genéricas via *Toast* apenas ao clicar no botão de confirmação, prejudicando a usabilidade quando o usuário errava um campo.
- **Causa Raiz:** Falta de tratamento de validação em tempo real e campos de texto sem suporte a estado de erro.
- **Solução Aplicada:** Substituição por `TextInputLayout` e adição de ouvintes de texto (`doOnTextChanged`) nos arquivos Kotlin para limpar mensagens de erro imediatamente quando o usuário começa a corrigir o campo.

---

### 📌 Caso 3: Quebra de Layout com Fontes Grandes e Modos de Acessibilidade
- **Problema:** Com campos de entrada configurados com altura fixa de 50dp/60dp, ao aumentar a fonte nas configurações do dispositivo, o texto do usuário ficava cortado.
- **Causa Raiz:** Definição rígida de dimensões de altura em *dp* nos contêineres de texto.
- **Solução Aplicada:** Redefinição das alturas para `wrap_content` combinadas com `android:minHeight="48dp"`, permitindo expansão proporcional conforme o tamanho da fonte do sistema.

---

## 4. Conclusão & Melhores Práticas Adotadas
A evolução do projeto **ZenEstoques** demonstrou a importância de seguir os padrões oficiais do ecossistema Android (Material Design 3, WCAG 2.1 e arquitetura orientada a componentes). A eliminação de erros de build, aliada à introdução de temas adaptativos e validação em tempo real, resultou em um produto robusto, altamente acessível e visualmente moderno.
