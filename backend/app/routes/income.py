from fastapi import APIRouter, Depends, HTTPException, status
from motor.motor_asyncio import AsyncIOMotorDatabase
from app.database.mongodb import get_database
from app.core.dependencies import get_current_user
from app.schemas.income import IncomeCreate, IncomeUpdate, IncomeResponse
from app.services.income_service import IncomeService
from app.utils.response import success_response
from typing import Dict, Any, List

router = APIRouter(prefix="/income", tags=["Income"])

@router.post("", response_model=Dict[str, Any], status_code=status.HTTP_201_CREATED)
async def create_income(
    income_in: IncomeCreate,
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Create a new income entry."""
    user_id = current_user["_id"]
    income = await IncomeService.create_income(db, user_id, income_in)
    return success_response(data=income, message="Income created successfully")

@router.get("", response_model=Dict[str, Any])
async def get_incomes(
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Retrieve all income transactions for the authenticated user."""
    user_id = current_user["_id"]
    incomes = await IncomeService.get_incomes(db, user_id)
    return success_response(data=incomes, message="Incomes retrieved successfully")

@router.get("/{id}", response_model=Dict[str, Any])
async def get_income(
    id: str,
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Fetch details of a single income entry by ID."""
    user_id = current_user["_id"]
    income = await IncomeService.get_income_by_id(db, user_id, id)
    return success_response(data=income, message="Income entry retrieved successfully")

@router.put("/{id}", response_model=Dict[str, Any])
async def update_income(
    id: str,
    income_in: IncomeUpdate,
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Update details of an existing income entry."""
    user_id = current_user["_id"]
    income = await IncomeService.update_income(db, user_id, id, income_in)
    return success_response(data=income, message="Income entry updated successfully")

@router.delete("/{id}", response_model=Dict[str, Any])
async def delete_income(
    id: str,
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Delete an income entry."""
    user_id = current_user["_id"]
    await IncomeService.delete_income(db, user_id, id)
    return success_response(message="Income entry deleted successfully")
