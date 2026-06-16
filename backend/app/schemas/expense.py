from pydantic import BaseModel, Field, field_validator
from typing import Optional
from datetime import datetime, timezone

class ExpenseCreate(BaseModel):
    id: Optional[str] = Field(None, description="Optional custom ID from Android client (UUID)", examples=["550e8400-e29b-41d4-a716-446655440000"])
    title: str = Field(..., min_length=1, examples=["Starbucks Coffee"])
    category: str = Field(..., examples=["Food"])
    amount: float = Field(..., gt=0, examples=[12.50])
    description: Optional[str] = Field("", examples=["Morning latte with muffin"])
    payment_method: Optional[str] = Field("Cash", examples=["Credit Card"])
    expense_date: float = Field(
        default_factory=lambda: datetime.now(timezone.utc).timestamp() * 1000.0,
        description="Date of expense as epoch timestamp (milliseconds or seconds)",
        examples=[1718536000000.0]
    )

    @field_validator("expense_date")
    @classmethod
    def validate_timestamp(cls, v: float) -> float:
        # If timestamp is in seconds, convert to milliseconds internally
        # 1e11 is a boundary. 1e11 seconds is in the year 5138.
        if v < 1e11:
            return v * 1000.0
        return v

class ExpenseUpdate(BaseModel):
    title: Optional[str] = Field(None, examples=["Starbucks Coffee"])
    category: Optional[str] = Field(None, examples=["Food"])
    amount: Optional[float] = Field(None, gt=0, examples=[15.00])
    description: Optional[str] = Field(None, examples=["Extra double shot latte"])
    payment_method: Optional[str] = Field(None, examples=["Debit Card"])
    expense_date: Optional[float] = Field(None, description="Date of expense as epoch timestamp", examples=[1718536000000.0])

    @field_validator("expense_date")
    @classmethod
    def validate_timestamp(cls, v: Optional[float]) -> Optional[float]:
        if v is None:
            return None
        if v < 1e11:
            return v * 1000.0
        return v

class ExpenseResponse(BaseModel):
    id: str
    user_id: str
    title: str
    category: str
    amount: float
    description: str
    payment_method: str
    expense_date: float  # Timestamp in milliseconds
    created_at: float    # Timestamp in milliseconds

    @classmethod
    def from_db(cls, db_expense: dict) -> "ExpenseResponse":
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
            id=db_expense.get("_id") or db_expense.get("id"),
            user_id=db_expense.get("user_id") or db_expense.get("userId"),
            title=db_expense.get("title") or "",
            category=db_expense.get("category") or "",
            amount=float(db_expense.get("amount") or 0.0),
            description=db_expense.get("description") or "",
            payment_method=db_expense.get("payment_method") or "Cash",
            expense_date=to_ms(db_expense.get("expense_date") or db_expense.get("date")),
            created_at=to_ms(db_expense.get("created_at"))
        )
