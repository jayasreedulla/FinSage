from datetime import datetime, timezone
from pydantic import BaseModel, Field, ConfigDict

class BudgetDB(BaseModel):
    model_config = ConfigDict(
        populate_by_name=True,
        arbitrary_types_allowed=True
    )

    id: str = Field(alias="_id")
    user_id: str
    category: str
    monthly_limit: float
    spent_amount: float = 0.0
    
    @property
    def remaining_amount(self) -> float:
        return max(0.0, self.monthly_limit - self.spent_amount)
    
    created_at: datetime = Field(default_factory=lambda: datetime.now(timezone.utc))
