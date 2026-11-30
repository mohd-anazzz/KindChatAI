"""Development entry point for KindChat AI."""

from dotenv import load_dotenv

load_dotenv()

from app import create_app
from app.core.config import settings


app = create_app()


if __name__ == "__main__":
    app.run(
        host=settings.host,
        port=settings.port,
        debug=settings.debug,
    )