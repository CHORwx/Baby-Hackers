# Campus Lost & Found System (WIX1002 Track 2)

## How to Run (from the submitted ZIP)

### 1. Extract the ZIP
Extract the whole ZIP file anywhere on your computer. Keep the folder structure intact — `backend/`, `frontend/`, `data/`, `images/`, and `lib/` must sit next to each other, because the server locates them by walking up from its working directory.

### 2. Create the `.env` API key file (required)
The Gemini API key is **not** included in the ZIP or on GitHub. You must create it manually:
1. In the extracted project **root** (the same folder as this `README.md`, *not* inside `backend/`), create a new plain-text file named exactly `.env` (no `.txt` extension — rename it if your editor appends one).
2. Get a free key at https://aistudio.google.com/apikey (Google AI Studio).
3. Paste the key into the file as a **single line**, with no quotes, spaces, or extra text. The file content should look like:
   ```
   AQ.Ab8RN6JHxK...your...key...here
   ```
4. The backend reads this file at startup (`AIHelper.loadApiKey()`). Without it, everything else still works, but the **Gemini AI Smart Match** feature will fail.

### 3. Compile the backend
Open a terminal in the extracted project root and run:
```
cd backend/FOP_Hackathon
javac -d ../../bin -sourcepath src src/server/MainApp.java
```
This compiles all classes into the project's `bin/` folder. (Requires JDK 26 or later, matching the NetBeans project target. Opening the project in NetBeans and pressing F6 "Run Project" also works.)

### 4. Start the server
From the **project root** (important: `findRepoRoot` searches upward from the working directory for `data/` and `frontend/`):
```
cd ../..          (back to the extracted root, if you are still in backend/)
java -cp bin server.MainApp
```
You should see:
```
Boot complete: 7 item(s) loaded.
====================================================
Website & API running at: http://localhost:8080
====================================================
```

### 5. Open the website
Visit **http://localhost:8080/** in any browser. The full portal loads from the Java backend — no separate web server or `npm install` is needed.

### Troubleshooting
- **"Cannot reach Java backend at localhost:8080"** — `MainApp` is not running, or it was started from the wrong folder (see step 4).
- **AI Match fails / "MISSING_API_KEY"** — the `.env` file is missing, misnamed (watch for a hidden `.txt`), or placed in the wrong folder (it belongs in the root next to `README.md`).
- **Port already in use** — another program occupies port 8080; close it or change `PORT` in `MainApp.java`.
- **Nothing works after editing code** — re-run step 3 (compile) before step 4.

## Folder Structure
- `backend/FOP_Hackathon/` : NetBeans Java project. Its `src/` contains the `model/`, `manager/`, `persistence/` (`FileHandler`), `service/` (`AIHelper`), `exception/`, and `util/` packages.
- `frontend/`: Web UI (`index.html`, `style.css`) and Fetch API controller (`app.js`).
- `data/`    : Pipe-delimited text persistence (`items.txt`).
- `images/`  : Local item photos referenced by `imgPath`.
- `bin/`     : Compiled `.class` files (safe to delete; rebuild with step 3).

## Team Roles
- **Member 1**: Backend Architect (`Item`, `LostItem`, `FoundItem`, `ItemManager`, Exceptions)
- **Member 2**: Data & AI Lead (`FileHandler`, `items.txt`, `AIHelper`, `MainApp` HttpServer)
- **Member 3**: UI/UX Designer (`index.html`, `style.css`, alert banners, report screenshots)
- **Member 4**: Repo & Docs Lead (GitHub setup, `BackendTestRunner`, `app.js`, Final Report PDF & Video Packaging)
