# Campus Lost & Found System (WIX1002 Track 2)

## Setup (Required After Cloning)
The Gemini API key is stored in a local `.env` file at the project root, which is **not** pushed to GitHub. After cloning or pulling:
1. Create a file named `.env` in the project root (same folder as this README).
2. Paste your Gemini API key into it as a single line, with no quotes or extra text.
3. The backend reads this file at startup (`AIHelper.loadApiKey()`); without it, AI matching will fail.

## Folder Structure
- `backend/FOP_Hackathon/` : NetBeans Java project. Its `src/` contains the `model/`, `manager/`, `persistence/` (`FileHandler`), `service/` (`AIHelper`), `exception/`, and `util/` packages.
- `frontend/`: Web UI (`index.html`, `style.css`) and Fetch API controller (`app.js`).
- `data/`    : Pipe-delimited text persistence (`items.txt`).
- `images/`  : Local item photos referenced by `imgPath`.

## Team Roles
- **Member 1**: Backend Architect (`Item`, `LostItem`, `FoundItem`, `ItemManager`, Exceptions)
- **Member 2**: Data & AI Lead (`FileHandler`, `items.txt`, `AIHelper`, `MainApp` HttpServer)
- **Member 3**: UI/UX Designer (`index.html`, `style.css`, alert banners, report screenshots)
- **Member 4**: Repo & Docs Lead (GitHub setup, `BackendTestRunner`, `app.js`, Final Report PDF & Video Packaging)
