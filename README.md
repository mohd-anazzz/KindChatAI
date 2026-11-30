# KindChat AI

**Communicate Better. Connect Smarter.**

KindChat AI is a multi-user messaging application concept with AI-assisted toxic-message screening and context-aware message rephrasing. The planned platform supports private conversations, group chats, and communities.

## Project status

The repository is being rebuilt in phases. Phase 1 establishes a clean Android/backend foundation and versioned backend API. Authentication, production-grade ML moderation, full chat flows, group/community permissions, and end-to-end deployment are not yet complete.

## Technology

- Android: Java, XML, Material Components
- Backend: Python, Flask, REST API
- Authentication target: Firebase Phone Authentication (OTP)
- Chat and profile data target: Cloud Firestore
- AI rephrasing: Gemini API (server-side key only)
- Analytics foundation: SQLite for local development; PostgreSQL migration planned

## Repository layout

```text
KindChatAI/
├── android-app/       # Android Studio project (Java)
├── backend/           # Flask API and AI services
├── docs/              # Architecture and API notes
├── screenshots/       # Product screenshots
├── .gitignore
└── README.md
```

## Run the backend locally

Requirements: Python 3.10+.

```bash
cd backend
python -m venv .venv
```

Windows PowerShell:

```powershell
.venv\Scripts\Activate.ps1
```

macOS/Linux:

```bash
source .venv/bin/activate
```

Install and configure:

```bash
pip install -r requirements.txt
copy .env.example .env   # Windows
# cp .env.example .env   # macOS/Linux
```

Add your own Gemini API key to `backend/.env` as `GEMINI_API_KEY`. Never commit `.env` or put the provider key in the Android app.

Start the API:

```bash
python run.py
```

The API listens on `http://127.0.0.1:5000`.

## API endpoints (Phase 1)

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/health` | Health check |
| POST | `/api/v1/moderation/analyze` | Starter moderation screening |
| POST | `/api/v1/ai/rephrase` | Gemini-backed rephrasing |
| GET | `/api/v1/analytics/summary` | Basic aggregate moderation counts |

Example moderation request:

```json
{
  "message": "Could we review this together?",
  "conversation_type": "group"
}
```

Allowed conversation types: `private`, `group`, `community`.

Example rephrasing request:

```json
{
  "message": "You never listen to my concerns.",
  "tone": "empathetic",
  "count": 3
}
```

Supported tones: `polite`, `professional`, `friendly`, `empathetic`, `neutral`, `assertive`, `concise`.

## Important limitations

- The current toxicity service is a conservative lexical baseline, **not** a trained machine-learning model. It can miss harmful content and can flag context-dependent language incorrectly. Do not use it as the sole basis for punitive moderation.
- AI rephrasing requires a configured Gemini API key. The backend returns a clear configuration error rather than pretending a static sentence is AI-generated.
- API authentication and authorization are not yet enabled in this foundation phase. Do not expose this API publicly until Firebase ID-token verification, rate limiting, and authorization are implemented.
- Firestore security rules, Firebase phone OTP configuration, and Android integration are upcoming phases.
- The starter Android project currently retains the original Firebase Android package ID `com.example.aichatapp` so its existing local `google-services.json` still matches. The root `.gitignore` excludes that file from Git. Before publishing or distributing, register the final Android package ID in your own Firebase project, download its matching configuration, and keep the configuration file out of the repository.

## Tests

```bash
cd backend
pip install -r requirements.txt
pytest -q
```

## Privacy and safety direction

Messages should be processed only for the features users have enabled and with clear disclosure. Avoid logging raw message content in analytics. Group/community moderation should distinguish ordinary tone suggestions from high-risk threat escalation and provide transparent appeal/review paths.

## License

License selection is pending. Add a license only after deciding how you want others to reuse the project.
