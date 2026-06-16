from pydantic import BaseModel, Field
from typing import Optional

class BudgetCreate(BaseModel):
    id: Optional[str] = Field(None, description="Optional custom ID from Android client (UUID)", examples=["880e8400-e29b-41d4-a716-446655440000"])
    category: str = Field(..., examples=["Food"])
    monthly_limit: float = Field(..., gt=0, examples=[600.00])

class BudgetUpdate(BaseModel):
    monthly_limit: float = Field(..., gt=0, examples=[800.00])

class BudgetResponse(BaseModel):
    id: str
    user_id: str
    category: str
    monthly_limit: float
    spent_amount: float
    remaining_amount: float

    @classmethod
    def from_db(cls, db_budget: dict) -> "BudgetResponse":
        spent = float(db_budget.get("spent_amount") or 0.0)
        limit = float(db_budget.get("monthly_limit") or db_budget.get("limitAmount") or 0.0)
        remaining = max(0.0, limit - spent)
        
        return cls(
            id=db_budget.get("_id") or db_budget.get("id"),
            user_id=db_budget.get("user_id") or db_budget.get("userId"),
            category=db_budget.get("category") or "",
            monthly_limit=limit,
            spent_amount=spent,
            remaining_amount=remaining
        )
