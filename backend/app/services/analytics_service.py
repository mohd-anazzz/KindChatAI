
"""SQLite event store for KindChat AI moderation analytics."""

import sqlite3
from pathlib import Path
from contextlib import contextmanager

from app.core.config import settings


@contextmanager
def _connect():
    """Create a database connection and always close it."""
    path = Path(settings.database_path)
    path.parent.mkdir(parents=True, exist_ok=True)

    connection = sqlite3.connect(path)
    connection.row_factory = sqlite3.Row

    try:
        yield connection
        connection.commit()
    except Exception:
        connection.rollback()
        raise
    finally:
        connection.close()


def initialize_database():
    """Create the moderation events table if it doesn't exist."""
    with _connect() as db:
        db.execute("""
            CREATE TABLE IF NOT EXISTS moderation_events (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                conversation_type TEXT NOT NULL,
                severity TEXT NOT NULL,
                flagged INTEGER NOT NULL,
                created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
        """)


def record_event(result: dict, conversation_type: str = "private"):
    """Store one moderation event."""
    initialize_database()

    with _connect() as db:
        db.execute(
            """
            INSERT INTO moderation_events
            (conversation_type, severity, flagged)
            VALUES (?, ?, ?)
            """,
            (
                conversation_type,
                result["severity"],
                int(result["flagged"]),
            ),
        )


def get_summary():
    """Return moderation analytics summary."""
    initialize_database()

    with _connect() as db:

        total = db.execute(
            "SELECT COUNT(*) FROM moderation_events"
        ).fetchone()[0]

        flagged = db.execute(
            """
            SELECT COUNT(*)
            FROM moderation_events
            WHERE flagged = 1
            """
        ).fetchone()[0]

        rows = db.execute(
            """
            SELECT severity, COUNT(*) AS count
            FROM moderation_events
            GROUP BY severity
            """
        ).fetchall()

    return {
        "total_analyzed": total,
        "flagged_messages": flagged,
        "flagged_percentage": (
            round((flagged / total) * 100, 2)
            if total else 0.0
        ),
        "severity_distribution": {
            row["severity"]: row["count"]
            for row in rows
        },
    }


def reset_analytics():
    """
    Delete all moderation analytics events.

    This does not delete Firebase messages or user accounts.
    """
    initialize_database()

    with _connect() as db:

        db.execute(
            "DELETE FROM moderation_events"
        )

        db.execute(
            """
            DELETE FROM sqlite_sequence
            WHERE name = 'moderation_events'
            """
        )

    return {
        "success": True,
        "message": "Analytics reset successfully.",
    }
