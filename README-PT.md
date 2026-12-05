[Readme versão em EN](https://github.com/ThayronyVonHeld/UtilityTools_v1/blob/master/README.md)

# 🛠️ UtilityTools (Projeto Canivete)

Aplicação desktop desenvolvida com base em experiências reais na área de operações técnicas, simulando um ambiente de suporte e centralização de ferramentas utilizado em rotinas profissionais.

> ⚠️ Projeto em desenvolvimento contínuo, com implementação incremental de funcionalidades.

---

# 🚀 Tecnologias Utilizadas

### Aplicação Desktop

* Java
* JavaFX

### Ferramentas

* IntelliJ IDEA
* Git / GitHub
* Figma (prototipação de interface)

---

# 🏗️ Arquitetura

O projeto utiliza o padrão **MVC (Model-View-Controller)** para garantir separação de responsabilidades e facilitar a escalabilidade da aplicação.

Além disso, a estrutura é organizada em módulos independentes, permitindo evolução incremental sem acoplamento excessivo.

---

# 💡 Funcionalidades

### Já implementadas

* Dashboard com atalhos rápidos personalizáveis, próximos eventos, alarmes ativos e notas recentes
* Notas rápidas (criar, editar, fixar, buscar, excluir com confirmação)
* Relógio: Timer (baseado no relógio, ajuste pela roda do mouse), Stopwatch (voltas e parciais) e Alarme (único ou semanal, soneca)
* Agenda com eventos, tarefas e lembretes (os lembretes disparam desde a abertura do app, mesmo sem abrir a tela do Calendário)
* Cofre de senhas (local, AES-256-GCM, PBKDF2 com o número de iterações gravado no cabeçalho do arquivo)
* Contatos e ramais com busca
* Biblioteca de documentos (PDF, DOCX, PPTX, TXT) com miniaturas, filtros e ordenação
* Central de notificações (avisos e som)

### Em desenvolvimento

* Painel/histórico visível de notificações
* Cofre: bloqueio por inatividade, troca da senha mestra, backup, gerador de senhas
* Tela de configurações
* Integração com sistemas externos

---

# ⚙️ Como executar o projeto

```bash
# Clone o repositório
git clone https://github.com/ThayronyVonHeld/UtilityTools_v1.git
cd UtilityTools_v1/legacy-javafx

# Execute (o Maven baixa o JavaFX automaticamente)
./mvnw clean javafx:run        # Windows: mvnw.cmd clean javafx:run

# Testes + relatório de cobertura (target/site/jacoco/index.html)
./mvnw verify
```

Ou abra a pasta `legacy-javafx` no IntelliJ IDEA e execute `com.sgr.utilitytools_v1.app.MainApp`.

Requisitos:

* Java 21+ (o JavaFX 21 vem pelo Maven)

### Interface

* A janela tem barra de título própria (arraste para mover, duplo clique para maximizar, redimensione pelas bordas). Maximizar respeita a barra de tarefas.
* A barra lateral destaca a tela aberta, mostra dicas ao recolher e é recolhida pelo botão de menu.
* Todas as cores e os componentes compartilhados (botões, campos, diálogos, dicas) ficam em `app/theme.css`; toda janela, diálogo e o editor de alarme carregam o tema por `Theme.apply(...)`. Os CSS das telas só sobrescrevem o que é específico delas.
* O código Java não define estilos visuais: ele adiciona classes de estilo. Só as cores escolhidas pelo usuário (categorias do calendário, cor dos atalhos) vão como variáveis CSS (`-category-color`, `-accent-color`).

### Onde ficam os dados

Tudo fica em uma única pasta dentro de Documentos: `Documentos/UtilityTools/`
(calendário, notas rápidas, dashboard, alarmes, contatos, documentos, cofre criptografado e `config.properties`).
A pasta Documentos é descoberta automaticamente (funciona também quando ela está redirecionada para o OneDrive ou tem o nome traduzido).
Para usar outro local, inicie o app com `-Dutilitytools.dataDir=/caminho` ou defina a variável `UTILITYTOOLS_DATA_DIR`.

Os dados de versões antigas (`~/.utilitytools/` e `~/.utility-tools/`) são movidos para lá automaticamente na primeira execução,
e nada que já exista na pasta nova é sobrescrito.

Os endereços da Intranet e da Folha de Ponto vêm do `config.properties`; para trocar os padrões, crie
`Documentos/UtilityTools/config.properties` com `intranet.url=...` e `timesheet.url=...`.

---

# 📚 Conceitos Aplicados

* Programação Orientada a Objetos (POO)
* Arquitetura MVC
* Modularização de sistemas
* Separação de camadas
* Desenvolvimento de interfaces com JavaFX

---

# 🧠 Desafios do Projeto

* Organização modular de múltiplas funcionalidades em uma única aplicação
* Gerenciamento de estado entre diferentes módulos
* Estruturação de interface escalável com JavaFX
* Planejamento de arquitetura para crescimento contínuo

---

# 🎨 Protótipo

Protótipo desenvolvido no Figma:

[https://www.figma.com/board/5xvkGaAKX3YyR5xrYYP1T8/Projeto-Utility-Tools](https://www.figma.com/board/5xvkGaAKX3YyR5xrYYP1T8/Projeto-Utility-Tools)

---

# 👨‍💻 Autor

**Thayrony Kayke Ferreira Von Held**
Estudante de Análise e Desenvolvimento de Sistemas
Foco em backend e arquitetura de software

LinkedIn:
[https://www.linkedin.com/in/thayrony-von-held-b14ba7256/](https://www.linkedin.com/in/thayrony-von-held-b14ba7256/)

