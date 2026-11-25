from __future__ import annotations

import os
from pathlib import Path

from dotenv import load_dotenv

BASE_DIR = Path(__file__).resolve().parent
load_dotenv(BASE_DIR / ".env")

DATABASE_URL = os.getenv("DATABASE_URL", "sqlite:///./etl.db")
ETL_API_KEY = os.getenv("ETL_API_KEY", "softplan-etl-key")
# 127.0.0.1 = aceita conexões só deste computador. Use 0.0.0.0 apenas se o backend estiver em outra máquina.
ETL_HOST = os.getenv("ETL_HOST", "127.0.0.1")
ETL_PORT = int(os.getenv("ETL_PORT", "8000"))
