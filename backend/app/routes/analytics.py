from fastapi import APIRouter, Depends, Query, status
from motor.motor_asyncio import AsyncIOMotorDatabase
from app.database.mongodb import get_database
from app.core.dependencies import get_current_user
from app.services.analytics_service import AnalyticsService
from app.utils.response import success_response
from typing import Dict, Any, Optional

router = APIRouter(prefix="/analytics", tags=["Analytics"])

@router.get("/summary", response_model=Dict[str, Any])
async def get_summary(
    start_date: Optional[float] = Query(None, description="Start date timestamp in ms"),
    end_date: Optional[float] = Query(None, description="End date timestamp in ms"),
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Retrieve financial summary: total income, expenses, and savings for the period."""
    user_id = current_user["_id"]
    summary = await AnalyticsService.get_summary(db, user_id, start_date, end_date)
    return success_response(data=summary, message="Analytics summary retrieved successfully")

@router.get("/monthly", response_model=Dict[str, Any])
async def get_monthly_trends(
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Retrieve monthly trends (historical income vs expenses grouping)."""
    user_id = current_user["_id"]
    trends = await AnalyticsService.get_monthly_trends(db, user_id)
    return success_response(data=trends, message="Monthly trends retrieved successfully")

@router.get("/category-breakdown", response_model=Dict[str, Any])
async def get_category_breakdown(
    start_date: Optional[float] = Query(None, description="Start date timestamp in ms"),
    end_date: Optional[float] = Query(None, description="End date timestamp in ms"),
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Retrieve category wise spending breakdown (amount and percentages)."""
    user_id = current_user["_id"]
    breakdown = await AnalyticsService.get_category_breakdown(db, user_id, start_date, end_date)
    return success_response(data=breakdown, message="Category breakdown retrieved successfully")
