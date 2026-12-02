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

### Onde ficam os dados

Tudo fica em uma única pasta, `~/.utilitytools/` (calendário, notas rápidas, dashboard, alarmes, contatos, documentos, cofre criptografado e `config.properties`).
Os dados de versões antigas, que ficavam em `~/.utility-tools/`, são movidos para lá automaticamente na primeira execução.

Os botões Intranet e Folha de Ponto pedem o endereço no primeiro uso e o guardam em `config.properties`;
clique com o botão direito no botão e escolha "Alterar endereço..." para mudar depois.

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

