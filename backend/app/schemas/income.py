from pydantic import BaseModel, Field, field_validator
from typing import Optional
from datetime import datetime, timezone

class IncomeCreate(BaseModel):
    id: Optional[str] = Field(None, description="Optional custom ID from Android client (UUID)", examples=["770e8400-e29b-41d4-a716-446655440000"])
    source: str = Field(..., min_length=1, examples=["Salary"])
    amount: float = Field(..., gt=0, examples=[4500.00])
    date: float = Field(
        default_factory=lambda: datetime.now(timezone.utc).timestamp() * 1000.0,
        description="Date of income as epoch timestamp (milliseconds or seconds)",
        examples=[1718536000000.0]
    )
    notes: Optional[str] = Field("", examples=["Monthly primary salary"])

    @field_validator("date")
    @classmethod
    def validate_timestamp(cls, v: float) -> float:
        if v < 1e11:
            return v * 1000.0
        return v

class IncomeUpdate(BaseModel):
    source: Optional[str] = Field(None, examples=["Freelance Project"])
    amount: Optional[float] = Field(None, gt=0, examples=[600.00])
    date: Optional[float] = Field(None, description="Date of income as epoch timestamp", examples=[1718536000000.0])
    notes: Optional[str] = Field(None, examples=["Completed UI design consultation"])

    @field_validator("date")
    @classmethod
    def validate_timestamp(cls, v: Optional[float]) -> Optional[float]:
        if v is None:
            return None
        if v < 1e11:
            return v * 1000.0
        return v

class IncomeResponse(BaseModel):
    id: str
    user_id: str
    source: str
    amount: float
    date: float      # Timestamp in milliseconds
    notes: str
    created_at: float # Timestamp in milliseconds

    @classmethod
    def from_db(cls, db_income: dict) -> "IncomeResponse":
        def to_ms(dt_val) -> float:
            if dt_val is None:
                return 0.0
            if hasattr(dt_val, "timestamp"):
                return dt_val.timestamp() * 1000.0
            val = float(dt_val)
            if val < 1e11:
                return val * 1000.0
            return val

        return cls(
            id=db_income.get("_id") or db_income.get("id"),
            user_id=db_income.get("user_id") or db_income.get("userId"),
            source=db_income.get("source") or "",
            amount=float(db_income.get("amount") or 0.0),
            date=to_ms(db_income.get("date")),
            notes=db_income.get("notes") or "",
            created_at=to_ms(db_income.get("created_at"))
        )
