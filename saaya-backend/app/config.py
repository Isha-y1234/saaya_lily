import os
from dataclasses import dataclass
from pathlib import Path

from dotenv import load_dotenv


@dataclass(frozen=True)
class Settings:
    mongodb_uri: str
    mongodb_database: str
    google_web_client_id: str


def load_settings() -> Settings:
    load_dotenv(Path(__file__).resolve().parents[1] / ".env")
    uri = os.getenv("MONGODB_URI", "").strip()
    database = os.getenv("MONGODB_DATABASE", "").strip()
    google_client_id = os.getenv("GOOGLE_WEB_CLIENT_ID", "").strip()
    if not uri or not database:
        raise RuntimeError("MONGODB_URI and MONGODB_DATABASE must be configured")
    if not google_client_id.endswith(".apps.googleusercontent.com"):
        raise RuntimeError("GOOGLE_WEB_CLIENT_ID must be configured with the Web OAuth client ID")
    return Settings(mongodb_uri=uri, mongodb_database=database, google_web_client_id=google_client_id)
