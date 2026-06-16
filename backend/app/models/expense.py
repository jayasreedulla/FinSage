from datetime import datetime, timezone
from pydantic import BaseModel, Field, ConfigDict

class ExpenseDB(BaseModel):
    model_config = ConfigDict(
        populate_by_name=True,
        arbitrary_types_allowed=True
    )

    id: str = Field(alias="_id")
    user_id: str
    title: str
    category: str
    amount: float
    description: str
    payment_method: str = "Cash"
    expense_date: datetime
    created_at: datetime = Field(default_factory=lambda: datetime.now(timezone.utc))
