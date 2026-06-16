import os
from typing import List
from pydantic_settings import BaseSettings, SettingsConfigDict
from pydantic import Field

class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(__file__))), ".env"),
        env_file_encoding="utf-8",
        extra="ignore"
    )

    # Server Configuration
    PROJECT_NAME: str = "FinSage API"
    VERSION: str = "1.0.0"
    ENVIRONMENT: str = "development"
    PORT: int = 8000
    HOST: str = "0.0.0.0"

    # MongoDB Configuration
    MONGODB_URL: str = "mongodb://localhost:27017"
    DATABASE_NAME: str = "finsage_db"

    # JWT Authentication Configuration
    JWT_SECRET_KEY: str = "9a7c36a445dbe19e0789ad4db23db8d5300062a4f6cf7d8fe9e8e25d2ea99a0f"
    JWT_REFRESH_SECRET_KEY: str = "df39f379685a420b991b15c7ee0dfcbb3f5e04278453b3b2be0e87d00f86cb32"
    ACCESS_TOKEN_EXPIRE_MINUTES: int = 1440  # 24 hours (convenient for mobile clients)
    REFRESH_TOKEN_EXPIRE_DAYS: int = 30
    ALGORITHM: str = "HS256"

    # AI Advisors
    GEMINI_API_KEY: str = ""
    OPENAI_API_KEY: str = ""
    AI_PROVIDER: str = "gemini"  # "gemini" or "openai"

    # CORS Allowed Origins
    # Include localhost, typical android emulator host IP, and standard local networks
    CORS_ORIGINS: List[str] = [
        "http://localhost",
        "http://localhost:8000",
        "http://127.0.0.1",
        "http://127.0.0.1:8000",
        "http://10.0.2.2",         # Standard Android Emulator Loopback
        "http://10.0.2.2:8000",
        "*"                        # Wildcard allowed in development
    ]

settings = Settings()
