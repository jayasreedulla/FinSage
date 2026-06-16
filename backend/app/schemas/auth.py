from pydantic import BaseModel, EmailStr, Field
from typing import Optional

class UserRegister(BaseModel):
    name: str = Field(..., min_length=2, max_length=50, examples=["John Doe"])
    email: EmailStr = Field(..., examples=["john.doe@example.com"])
    password: str = Field(..., min_length=6, max_length=100, examples=["securepassword123"])

class UserLogin(BaseModel):
    email: EmailStr = Field(..., examples=["john.doe@example.com"])
    password: str = Field(..., examples=["securepassword123"])

class Token(BaseModel):
    access_token: str
    refresh_token: str
    token_type: str = "bearer"

class TokenRefresh(BaseModel):
    refresh_token: str

class UserResponse(BaseModel):
    id: str
    name: str
    email: EmailStr
    created_at: float  # Epoch timestamp in seconds or milliseconds for easy Kotlin mapping

    @classmethod
    def from_db(cls, db_user: dict) -> "UserResponse":
        # Handle string or datetime created_at field
        created_at_dt = db_user.get("created_at")
        if hasattr(created_at_dt, "timestamp"):
            created_at_ts = created_at_dt.timestamp()
        else:
            created_at_ts = float(created_at_dt) if created_at_dt else 0.0
            
        return cls(
            id=db_user.get("_id") or db_user.get("id"),
            name=db_user.get("name"),
            email=db_user.get("email"),
            created_at=created_at_ts
        )
