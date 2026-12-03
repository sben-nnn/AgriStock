# AgriStock — How to Extract, Open, and Run

This guide is for a fresh computer. Follow the steps in order.

---

## 1. Software you need to install

| Software | Why it is needed | Recommended version |
|---|---|---|
| **Java JDK** | Compiles and runs the program | **JDK 21 (LTS)** — Java 17 or newer also works |
| **IntelliJ IDEA** | The IDE used to write and run this project | Community Edition is enough (2024.1 or newer) |
| **Internet connection** | IntelliJ/Maven downloads JavaFX the first time | — |

**You do NOT need to install Maven separately.** IntelliJ IDEA includes its own copy of Maven, and this project uses that.

> 💡 **Important:** Do not use JDK 25 if you can avoid it — it caused a JVM crash during testing. JDK 21 is the safest choice.

### How to check Java is installed

Open **PowerShell** and type:

```powershell
java -version
```

You should see something like `openjdk version "21..."`. If you see an error, install the JDK first.

---

## 2. Extract the project

If you received the project as a **ZIP file** (for example `AgriStock.zip`):

1. Find the ZIP file in **Downloads** or wherever you saved it.
2. **Right-click** the ZIP file → **Extract All…**
3. Choose a destination, for example `C:\Users\<YourName>\Documents\`.
4. Click **Extract**.
5. Open the extracted folder — you should see files like `pom.xml`, `README.md`, and a folder named `src`.

> ⚠️ Put the folder somewhere you can write to (like Documents or Desktop). Do **not** extract it into `C:\Program Files` — Windows may block saving data there.

The final folder path might look like:

```
C:\Users\<YourName>\Documents\AgriStock
```

---

## 3. Open the project in IntelliJ IDEA

1. Open **IntelliJ IDEA**.
2. Click **File → Open…**
3. Select the **AgriStock** folder (the one that contains `pom.xml`) and click **OK**.
4. If IntelliJ asks *"Trust this project?"*, click **Trust Project**.
5. Wait for the loading bar at the bottom to finish.

**The first time takes a few minutes** because IntelliJ downloads JavaFX from the internet. Just wait until it finishes.

6. If IntelliJ asks to set the Project SDK, select **JDK 21**. You can check/change it later at:
   **File → Project Structure → Project → SDK**

---

## 4. Run the program

1. On the right side of IntelliJ, click the **Maven** tab.
   *(If you don't see it: **View → Tool Windows → Maven**)*
2. In the Maven panel, expand:

   ```
   agristock → Plugins → javafx
   ```

3. **Double-click `javafx:run`**.
4. Wait a few seconds — the **AgriStock login window** should appear.

---

## 5. Log in

Use one of these default accounts:

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | Farm Owner (full access) |
| `manager` | `manager123` | Farm Manager |
| `inventory` | `inventory123` | Inventory Staff |
| `sales` | `sales123` | Sales / Dispatch |

Type the username and password, then click **Sign in**.

> Use `admin` / `admin123` for the demo — it has access to every module.

---

## 6. (Optional) Run from the command line

If you prefer PowerShell instead of IntelliJ:

1. Open **PowerShell** in the project folder:
   - In File Explorer, right-click the **AgriStock** folder → **Open in Terminal**, or
   - In PowerShell, run `cd C:\Users\<YourName>\Documents\AgriStock`

2. Run:

   ```powershell
   mvn javafx:run
   ```

3. If `mvn` is not recognized, you either don't have Maven installed or it isn't on your PATH. In that case, just use IntelliJ (step 4) — it already has Maven built in.

---

## 7. Where is the saved data?

The program saves everything automatically to:

```
<project folder>\data\agristock_state.csv
```

- The `data` folder is created automatically the first time the program saves.
- Data is saved when you exit the program, when you log out, or when you click **Save data** in the top bar.
- **To start fresh**, close the program, delete the `data` folder, and run again.

> ⚠️ If you see **"Saved data could not be read"**, just delete `data\agristock_state.csv` and restart — the program will create a new, correctly formatted file.

---

## 8. Common problems

| Problem | Fix |
|---|---|
| "mvn is not recognized" | Use IntelliJ's Maven panel instead (step 4), or install Maven and add it to PATH. |
| "Java error when starting" | Install JDK 17 or newer (JDK 21 recommended) and set it as the Project SDK. |
| IntelliJ is stuck downloading | Check your internet connection; wait a few minutes on the first run. |
| Login window doesn't appear | Check the IntelliJ **Run** console for errors and make sure you ran `javafx:run` (not just `compile`). |
| "Saved data could not be read" | Delete `data\agristock_state.csv` and restart. |
| JVM crash / `hs_err_pid...log` | Use JDK 21 instead of JDK 25, and run from IntelliJ or a plain terminal. |

---

## Quick checklist

- [ ] JDK 21 installed (`java -version` works)
- [ ] IntelliJ IDEA installed
- [ ] ZIP extracted to a writable folder
- [ ] Project opened in IntelliJ (`pom.xml` visible)
- [ ] Maven finished downloading dependencies
- [ ] `javafx:run` double-clicked
- [ ] Logged in with `admin` / `admin123`
