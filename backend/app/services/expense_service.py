import uuid
from datetime import datetime, timezone
from typing import List, Optional
from fastapi import HTTPException, status
from motor.motor_asyncio import AsyncIOMotorDatabase
from app.database.collections import EXPENSES_COLLECTION
from app.schemas.expense import ExpenseCreate, ExpenseUpdate, ExpenseResponse
from app.models.expense import ExpenseDB
from app.services.budget_service import BudgetService

class ExpenseService:
    @staticmethod
    def _ts_to_datetime(ts_ms: float) -> datetime:
        """Helper to convert epoch millisecond timestamp to timezone-aware datetime."""
        # Convert ms to seconds
        return datetime.fromtimestamp(ts_ms / 1000.0, timezone.utc)

    @classmethod
    async def create_expense(cls, db: AsyncIOMotorDatabase, user_id: str, expense_in: ExpenseCreate) -> ExpenseResponse:
        """Create a new expense entry and update the category budget spent."""
        expense_id = expense_in.id or str(uuid.uuid4())
        expense_date_dt = cls._ts_to_datetime(expense_in.expense_date)
        
        expense_db = ExpenseDB(
            id=expense_id,
            user_id=user_id,
            title=expense_in.title,
            category=expense_in.category,
            amount=expense_in.amount,
            description=expense_in.description,
            payment_method=expense_in.payment_method,
            expense_date=expense_date_dt
        )
        
        await db[EXPENSES_COLLECTION].insert_one(expense_db.model_dump(by_alias=True))
        
        # Trigger budget recalculation for this category
        await BudgetService.recalculate_budget_spent(db, user_id, expense_in.category)
        
        return ExpenseResponse.from_db(expense_db.model_dump(by_alias=True))

    @classmethod
    async def get_expenses(
        cls,
        db: AsyncIOMotorDatabase,
        user_id: str,
        start_date: Optional[float] = None,
        end_date: Optional[float] = None,
        category: Optional[str] = None,
        min_amount: Optional[float] = None,
        max_amount: Optional[float] = None
    ) -> List[ExpenseResponse]:
        """Fetch filtered list of expenses."""
        query = {"user_id": user_id}
        
        # Filtering by date range (expressed in milliseconds)
        if start_date or end_date:
            date_filter = {}
            if start_date:
                date_filter["$gte"] = cls._ts_to_datetime(start_date)
            if end_date:
                date_filter["$lte"] = cls._ts_to_datetime(end_date)
            query["expense_date"] = date_filter
            
        # Filtering by category
        if category:
            query["category"] = category
            
        # Filtering by amount range
        if min_amount or max_amount:
            amount_filter = {}
            if min_amount is not None:
                amount_filter["$gte"] = min_amount
            if max_amount is not None:
                amount_filter["$lte"] = max_amount
            query["amount"] = amount_filter

        cursor = db[EXPENSES_COLLECTION].find(query).sort("expense_date", -1)
        expenses_list = await cursor.to_list(length=1000)
        return [ExpenseResponse.from_db(exp) for exp in expenses_list]

    @staticmethod
    async def get_expense_by_id(db: AsyncIOMotorDatabase, user_id: str, expense_id: str) -> ExpenseResponse:
        """Fetch a single expense by ID."""
        expense = await db[EXPENSES_COLLECTION].find_one({"_id": expense_id, "user_id": user_id})
        if not expense:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Expense not found."
            )
        return ExpenseResponse.from_db(expense)

    @classmethod
    async def update_expense(
        cls,
        db: AsyncIOMotorDatabase,
        user_id: str,
        expense_id: str,
        expense_in: ExpenseUpdate
    ) -> ExpenseResponse:
        """Update an existing expense and trigger budget syncs."""
        existing_expense = await db[EXPENSES_COLLECTION].find_one({"_id": expense_id, "user_id": user_id})
        if not existing_expense:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Expense not found."
            )
            
        old_category = existing_expense["category"]
        update_data = expense_in.model_dump(exclude_unset=True)
        
        # Handle date conversion if updated
        if "expense_date" in update_data and update_data["expense_date"] is not None:
            update_data["expense_date"] = cls._ts_to_datetime(update_data["expense_date"])
            
        # Update the document
        if update_data:
            await db[EXPENSES_COLLECTION].update_one(
                {"_id": expense_id},
                {"$set": update_data}
            )
            
        # Recalculate budget spent for old category and new category (if changed)
        new_category = update_data.get("category", old_category)
        await BudgetService.recalculate_budget_spent(db, user_id, old_category)
        if new_category != old_category:
            await BudgetService.recalculate_budget_spent(db, user_id, new_category)
            
        updated_expense = await db[EXPENSES_COLLECTION].find_one({"_id": expense_id})
        return ExpenseResponse.from_db(updated_expense)

    @staticmethod
    async def delete_expense(db: AsyncIOMotorDatabase, user_id: str, expense_id: str) -> bool:
        """Delete an expense entry and update the category budget."""
        expense = await db[EXPENSES_COLLECTION].find_one({"_id": expense_id, "user_id": user_id})
        if not expense:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Expense not found."
            )
            
        category = expense["category"]
        await db[EXPENSES_COLLECTION].delete_one({"_id": expense_id})
        
        # Recalculate budget spent
        await BudgetService.recalculate_budget_spent(db, user_id, category)
        return True
