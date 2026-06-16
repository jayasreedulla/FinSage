import uuid
from datetime import datetime, timezone
from typing import List, Optional
from fastapi import HTTPException, status
from motor.motor_asyncio import AsyncIOMotorDatabase
from app.database.collections import INCOME_COLLECTION
from app.schemas.income import IncomeCreate, IncomeUpdate, IncomeResponse
from app.models.income import IncomeDB

class IncomeService:
    @staticmethod
    def _ts_to_datetime(ts_ms: float) -> datetime:
        """Helper to convert epoch millisecond timestamp to timezone-aware datetime."""
        return datetime.fromtimestamp(ts_ms / 1000.0, timezone.utc)

    @classmethod
    async def create_income(cls, db: AsyncIOMotorDatabase, user_id: str, income_in: IncomeCreate) -> IncomeResponse:
        """Create a new income entry in the database."""
        income_id = income_in.id or str(uuid.uuid4())
        income_date_dt = cls._ts_to_datetime(income_in.date)
        
        income_db = IncomeDB(
            id=income_id,
            user_id=user_id,
            source=income_in.source,
            amount=income_in.amount,
            date=income_date_dt,
            notes=income_in.notes
        )
        
        await db[INCOME_COLLECTION].insert_one(income_db.model_dump(by_alias=True))
        return IncomeResponse.from_db(income_db.model_dump(by_alias=True))

    @classmethod
    async def get_incomes(cls, db: AsyncIOMotorDatabase, user_id: str) -> List[IncomeResponse]:
        """Get all income records for a user."""
        cursor = db[INCOME_COLLECTION].find({"user_id": user_id}).sort("date", -1)
        incomes_list = await cursor.to_list(length=1000)
        return [IncomeResponse.from_db(inc) for inc in incomes_list]

    @staticmethod
    async def get_income_by_id(db: AsyncIOMotorDatabase, user_id: str, income_id: str) -> IncomeResponse:
        """Fetch a single income by ID."""
        income = await db[INCOME_COLLECTION].find_one({"_id": income_id, "user_id": user_id})
        if not income:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Income entry not found."
            )
        return IncomeResponse.from_db(income)

    @classmethod
    async def update_income(
        cls,
        db: AsyncIOMotorDatabase,
        user_id: str,
        income_id: str,
        income_in: IncomeUpdate
    ) -> IncomeResponse:
        """Update an existing income entry."""
        existing_income = await db[INCOME_COLLECTION].find_one({"_id": income_id, "user_id": user_id})
        if not existing_income:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Income entry not found."
            )
            
        update_data = income_in.model_dump(exclude_unset=True)
        
        if "date" in update_data and update_data["date"] is not None:
            update_data["date"] = cls._ts_to_datetime(update_data["date"])
            
        if update_data:
            await db[INCOME_COLLECTION].update_one(
                {"_id": income_id},
                {"$set": update_data}
            )
            
        updated_income = await db[INCOME_COLLECTION].find_one({"_id": income_id})
        return IncomeResponse.from_db(updated_income)

    @staticmethod
    async def delete_income(db: AsyncIOMotorDatabase, user_id: str, income_id: str) -> bool:
        """Delete an income entry."""
        result = await db[INCOME_COLLECTION].delete_one({"_id": income_id, "user_id": user_id})
        if result.deleted_count == 0:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Income entry not found."
            )
        return True
