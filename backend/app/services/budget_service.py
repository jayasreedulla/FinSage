import uuid
from datetime import datetime, timezone
import calendar
from typing import List, Optional
from fastapi import HTTPException, status
from motor.motor_asyncio import AsyncIOMotorDatabase
from app.database.collections import BUDGETS_COLLECTION, EXPENSES_COLLECTION
from app.schemas.budget import BudgetCreate, BudgetUpdate, BudgetResponse
from app.models.budget import BudgetDB

class BudgetService:
    @staticmethod
    def get_current_month_range():
        """Get the start and end datetime of the current calendar month."""
        now = datetime.now(timezone.utc)
        start_date = now.replace(day=1, hour=0, minute=0, second=0, microsecond=0)
        
        last_day = calendar.monthrange(now.year, now.month)[1]
        end_date = now.replace(day=last_day, hour=23, minute=59, second=59, microsecond=999999)
        return start_date, end_date

    @classmethod
    async def recalculate_budget_spent(cls, db: AsyncIOMotorDatabase, user_id: str, category: str) -> float:
        """Calculate total expenses in the current month for a category."""
        start_date, end_date = cls.get_current_month_range()
        
        pipeline = [
            {
                "$match": {
                    "user_id": user_id,
                    "category": category,
                    "expense_date": {
                        "$gte": start_date,
                        "$lte": end_date
                    }
                }
            },
            {
                "$group": {
                    "_id": None,
                    "total_spent": {"$sum": "$amount"}
                }
            }
        ]
        
        cursor = db[EXPENSES_COLLECTION].aggregate(pipeline)
        result = await cursor.to_list(length=1)
        
        spent = result[0]["total_spent"] if result else 0.0
        
        # Update budget record in DB
        await db[BUDGETS_COLLECTION].update_one(
            {"user_id": user_id, "category": category},
            {"$set": {"spent_amount": spent}},
            upsert=False
        )
        return spent

    @classmethod
    async def create_or_update_budget(cls, db: AsyncIOMotorDatabase, user_id: str, budget_in: BudgetCreate) -> BudgetResponse:
        """Create a new budget or overwrite/update an existing budget for a category."""
        # Find if budget already exists for this category
        existing = await db[BUDGETS_COLLECTION].find_one({
            "user_id": user_id,
            "category": budget_in.category
        })
        
        # Calculate currently spent amount in current month
        start_date, end_date = cls.get_current_month_range()
        expenses_cursor = db[EXPENSES_COLLECTION].find({
            "user_id": user_id,
            "category": budget_in.category,
            "expense_date": {"$gte": start_date, "$lte": end_date}
        })
        expenses_list = await expenses_cursor.to_list(length=None)
        spent = sum(exp["amount"] for exp in expenses_list)
        
        budget_id = budget_in.id or existing["_id"] if existing else str(uuid.uuid4())
        
        budget_db = BudgetDB(
            id=budget_id,
            user_id=user_id,
            category=budget_in.category,
            monthly_limit=budget_in.monthly_limit,
            spent_amount=spent
        )
        
        if existing:
            await db[BUDGETS_COLLECTION].replace_one(
                {"_id": existing["_id"]},
                budget_db.model_dump(by_alias=True)
            )
        else:
            await db[BUDGETS_COLLECTION].insert_one(budget_db.model_dump(by_alias=True))
            
        return BudgetResponse.from_db(budget_db.model_dump(by_alias=True))

    @staticmethod
    async def get_budgets(db: AsyncIOMotorDatabase, user_id: str) -> List[BudgetResponse]:
        """Get all budgets set by a user."""
        cursor = db[BUDGETS_COLLECTION].find({"user_id": user_id})
        budgets_list = await cursor.to_list(length=100)
        return [BudgetResponse.from_db(b) for b in budgets_list]

    @classmethod
    async def update_budget(cls, db: AsyncIOMotorDatabase, user_id: str, budget_id: str, budget_in: BudgetUpdate) -> BudgetResponse:
        """Update the monthly limit of an existing budget."""
        budget = await db[BUDGETS_COLLECTION].find_one({"_id": budget_id, "user_id": user_id})
        if not budget:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Budget not found."
            )
            
        # Update limit and recalculate
        await db[BUDGETS_COLLECTION].update_one(
            {"_id": budget_id},
            {"$set": {"monthly_limit": budget_in.monthly_limit}}
        )
        
        updated_budget = await db[BUDGETS_COLLECTION].find_one({"_id": budget_id})
        # Recalculate spent to ensure accuracy
        await cls.recalculate_budget_spent(db, user_id, updated_budget["category"])
        
        final_budget = await db[BUDGETS_COLLECTION].find_one({"_id": budget_id})
        return BudgetResponse.from_db(final_budget)

    @staticmethod
    async def delete_budget(db: AsyncIOMotorDatabase, user_id: str, budget_id: str) -> bool:
        """Delete a budget item."""
        result = await db[BUDGETS_COLLECTION].delete_one({"_id": budget_id, "user_id": user_id})
        if result.deleted_count == 0:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Budget not found."
            )
        return True
