[Readme versão em PT-BR](https://github.com/ThayronyVonHeld/UtilityTools_v1/blob/master/README-PT.md)

---
# 🛠️ UtilityTools Project

Desktop application developed based on real-world experience in technical operations, simulating a support environment that centralizes tools used in professional routines.

> ⚠️ Project under continuous development, with incremental implementation of features.

---

# 🚀 Technologies Used

### Desktop Application

* Java
* JavaFX

### Tools

* IntelliJ IDEA
* Git / GitHub
* Figma (UI prototyping)

---

# 🏗️ Architecture

The project follows the **MVC (Model-View-Controller)** pattern to ensure clear separation of concerns and improve scalability.

Additionally, the application is structured into independent modules, allowing incremental evolution without excessive coupling.

---

# 💡 Features

### Already implemented

* Dashboard with customizable quick-access shortcuts, upcoming agenda, active alarms and recent notes
* Quick notes (create, edit, pin, search, delete with confirmation)
* Clock: Timer (clock-based, mouse-wheel adjustment), Stopwatch (laps and splits) and Alarm (one-time or weekly, snooze)
* Calendar with events, tasks and reminders (reminders fire from app start, even if the Calendar screen was never opened)
* Password vault (local, AES-256-GCM, PBKDF2 with the iteration count stored in the file header)
* Contacts and extensions with search
* Documents library (PDF, DOCX, PPTX, TXT) with previews, filters and sorting
* Notification center (toasts and sound)

### In development

* Visible notification panel / history
* Vault: auto-lock, master password change, backup, password generator
* Settings screen
* Integration with external systems

---

# ⚙️ How to Run

```bash
# Clone the repository
git clone https://github.com/ThayronyVonHeld/UtilityTools_v1.git
cd UtilityTools_v1/legacy-javafx

# Run (Maven downloads JavaFX automatically)
./mvnw clean javafx:run        # Windows: mvnw.cmd clean javafx:run

# Tests + coverage report (target/site/jacoco/index.html)
./mvnw verify
```

Or open `legacy-javafx` in IntelliJ IDEA and run `com.sgr.utilitytools_v1.app.MainApp`.

Requirements:

* Java 21+ (JavaFX 21 comes through Maven)

### Interface

* The window has its own title bar (drag it to move, double-click to maximize, resize from the edges). Maximizing respects the taskbar.
* The sidebar highlights the open screen, shows tooltips when collapsed and can be collapsed with the menu button.
* All colors and shared components (buttons, fields, dialogs, tooltips) live in `app/theme.css`; every window, dialog and the alarm editor loads it through `Theme.apply(...)`. Screen CSS files only override what is specific to that screen.
* Java code does not set visual styles: it adds style classes. Only user-chosen colors (calendar categories, shortcut accent) are passed as CSS variables (`-category-color`, `-accent-color`).

### Where data is stored

Everything lives in a single folder inside your Documents folder: `Documents/UtilityTools/`
(calendar, quick notes, dashboard, alarms, contacts, documents, encrypted vault and `config.properties`).
The Documents folder is found automatically (it also works when it is redirected to OneDrive or has a translated name).
To use another location, start the app with `-Dutilitytools.dataDir=/some/path` or set `UTILITYTOOLS_DATA_DIR`.

Data from older versions (`~/.utilitytools/` and `~/.utility-tools/`) is moved there automatically on the first run,
and nothing that already exists in the new folder is overwritten.

The Intranet and Timesheet addresses come from `config.properties`; to override the defaults, create
`Documents/UtilityTools/config.properties` with `intranet.url=...` and `timesheet.url=...`.

---

# 📚 Concepts Applied

* Object-Oriented Programming (OOP)
* MVC Architecture
* System modularization
* Layered architecture
* UI development with JavaFX

---

# 🧠 Project Challenges

* Modular organization of multiple features within a single application
* State management across different modules
* Designing a scalable UI with JavaFX
* Planning an architecture that supports continuous growth

---

# 🎨 Prototype

Initial prototype developed in Figma:

[https://www.figma.com/board/5xvkGaAKX3YyR5xrYYP1T8/Projeto-Utility-Tools](https://www.figma.com/board/5xvkGaAKX3YyR5xrYYP1T8/Projeto-Utility-Tools)

---

# 👨‍💻 Author

**Thayrony Kayke Ferreira Von Held**
Systems Analysis and Development student
Focused on backend and software architecture

LinkedIn:
[https://www.linkedin.com/in/thayrony-von-held-b14ba7256/](https://www.linkedin.com/in/thayrony-von-held-b14ba7256/)

