from datetime import datetime, timezone
from pydantic import BaseModel, Field, ConfigDict

class IncomeDB(BaseModel):
    model_config = ConfigDict(
        populate_by_name=True,
        arbitrary_types_allowed=True
    )

    id: str = Field(alias="_id")
    user_id: str
    source: str
    amount: float
    date: datetime
    notes: str = ""
    created_at: datetime = Field(default_factory=lambda: datetime.now(timezone.utc))
