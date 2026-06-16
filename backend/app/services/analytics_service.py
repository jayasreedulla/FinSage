from datetime import datetime, timezone
import calendar
from typing import Dict, Any, List, Optional
from motor.motor_asyncio import AsyncIOMotorDatabase
from app.database.collections import EXPENSES_COLLECTION, INCOME_COLLECTION
from app.services.budget_service import BudgetService

class AnalyticsService:
    @staticmethod
    def _get_date_limits(start_ts: Optional[float] = None, end_ts: Optional[float] = None):
        """Helper to get timezone-aware start and end datetimes."""
        if start_ts:
            start_date = datetime.fromtimestamp(start_ts / 1000.0, timezone.utc)
        else:
            # Default to start of current month
            start_date = datetime.now(timezone.utc).replace(day=1, hour=0, minute=0, second=0, microsecond=0)
            
        if end_ts:
            end_date = datetime.fromtimestamp(end_ts / 1000.0, timezone.utc)
        else:
            # Default to end of current month
            now = datetime.now(timezone.utc)
            last_day = calendar.monthrange(now.year, now.month)[1]
            end_date = now.replace(day=last_day, hour=23, minute=59, second=59, microsecond=999999)
            
        return start_date, end_date

    @classmethod
    async def get_summary(
        cls,
        db: AsyncIOMotorDatabase,
        user_id: str,
        start_ts: Optional[float] = None,
        end_ts: Optional[float] = None
    ) -> Dict[str, Any]:
        """Calculate total income, total expenses, savings, and savings rate for a given period."""
        start_date, end_date = cls._get_date_limits(start_ts, end_ts)

        # 1. Aggregate Expenses
        expense_pipeline = [
            {
                "$match": {
                    "user_id": user_id,
                    "expense_date": {"$gte": start_date, "$lte": end_date}
                }
            },
            {
                "$group": {
                    "_id": None,
                    "total": {"$sum": "$amount"}
                }
            }
        ]
        expense_cursor = db[EXPENSES_COLLECTION].aggregate(expense_pipeline)
        expense_result = await expense_cursor.to_list(length=1)
        total_expenses = expense_result[0]["total"] if expense_result else 0.0

        # 2. Aggregate Income
        income_pipeline = [
            {
                "$match": {
                    "user_id": user_id,
                    "date": {"$gte": start_date, "$lte": end_date}
                }
            },
            {
                "$group": {
                    "_id": None,
                    "total": {"$sum": "$amount"}
                }
            }
        ]
        income_cursor = db[INCOME_COLLECTION].aggregate(income_pipeline)
        income_result = await income_cursor.to_list(length=1)
        total_income = income_result[0]["total"] if income_result else 0.0

        # 3. Calculate metrics
        savings = total_income - total_expenses
        savings_rate = (savings / total_income * 100.0) if total_income > 0 else 0.0

        return {
            "total_income": total_income,
            "total_expenses": total_expenses,
            "savings": savings,
            "savings_rate": round(savings_rate, 2)
        }

    @classmethod
    async def get_category_breakdown(
        cls,
        db: AsyncIOMotorDatabase,
        user_id: str,
        start_ts: Optional[float] = None,
        end_ts: Optional[float] = None
    ) -> List[Dict[str, Any]]:
        """Calculate total expenses and percentage representation grouped by category."""
        start_date, end_date = cls._get_date_limits(start_ts, end_ts)

        # Get total expenses first
        summary = await cls.get_summary(db, user_id, start_ts, end_ts)
        total_expenses = summary["total_expenses"]

        if total_expenses == 0:
            return []

        pipeline = [
            {
                "$match": {
                    "user_id": user_id,
                    "expense_date": {"$gte": start_date, "$lte": end_date}
                }
            },
            {
                "$group": {
                    "_id": "$category",
                    "amount": {"$sum": "$amount"}
                }
            },
            {
                "$sort": {"amount": -1}
            }
        ]
        
        cursor = db[EXPENSES_COLLECTION].aggregate(pipeline)
        results = await cursor.to_list(length=100)

        breakdown = []
        for item in results:
            cat = item["_id"]
            amount = item["amount"]
            pct = (amount / total_expenses * 100.0) if total_expenses > 0 else 0.0
            breakdown.append({
                "category": cat,
                "amount": amount,
                "percentage": round(pct, 2)
            })

        return breakdown

    @classmethod
    async def get_monthly_trends(cls, db: AsyncIOMotorDatabase, user_id: str) -> List[Dict[str, Any]]:
        """Fetch history of income vs expenses grouped by calendar month."""
        # 1. Aggregate expenses grouped by month
        expense_pipeline = [
            {"$match": {"user_id": user_id}},
            {
                "$group": {
                    "_id": {
                        "year": {"$year": "$expense_date"},
                        "month": {"$month": "$expense_date"}
                    },
                    "total": {"$sum": "$amount"}
                }
            }
        ]
        expense_cursor = db[EXPENSES_COLLECTION].aggregate(expense_pipeline)
        expense_results = await expense_cursor.to_list(length=120)

        # 2. Aggregate income grouped by month
        income_pipeline = [
            {"$match": {"user_id": user_id}},
            {
                "$group": {
                    "_id": {
                        "year": {"$year": "$date"},
                        "month": {"$month": "$date"}
                    },
                    "total": {"$sum": "$amount"}
                }
            }
        ]
        income_cursor = db[INCOME_COLLECTION].aggregate(income_pipeline)
        income_results = await income_cursor.to_list(length=120)

        # Combine results by month key e.g. "YYYY-MM"
        monthly_data = {}
        
        for item in expense_results:
            year = item["_id"]["year"]
            month = item["_id"]["month"]
            key = f"{year}-{month:02d}"
            monthly_data[key] = {"month": key, "expenses": item["total"], "income": 0.0}

        for item in income_results:
            year = item["_id"]["year"]
            month = item["_id"]["month"]
            key = f"{year}-{month:02d}"
            if key not in monthly_data:
                monthly_data[key] = {"month": key, "expenses": 0.0, "income": item["total"]}
            else:
                monthly_data[key]["income"] = item["total"]

        # Calculate savings and sort months chronologically
        trends = []
        for key in sorted(monthly_data.keys(), reverse=True):
            data = monthly_data[key]
            data["savings"] = data["income"] - data["expenses"]
            trends.append(data)

        return trends
