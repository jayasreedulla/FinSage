from fastapi import APIRouter, Depends, HTTPException, status
from motor.motor_asyncio import AsyncIOMotorDatabase
from app.database.mongodb import get_database
from app.schemas.auth import UserRegister, UserLogin, Token, TokenRefresh, UserResponse
from app.services.auth_service import AuthService
from app.core.dependencies import get_current_user
from app.utils.response import success_response, error_response
from typing import Dict, Any

router = APIRouter(prefix="/auth", tags=["Authentication"])

@router.post("/register", response_model=Dict[str, Any])
async def register(
    user_in: UserRegister,
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Register a new user account."""
    try:
        user = await AuthService.register_user(db, user_in)
        return success_response(data=user, message="User registered successfully")
    except HTTPException as e:
        raise e
    except Exception as e:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=f"Registration failed: {str(e)}"
        )

@router.post("/login", response_model=Dict[str, Any])
async def login(
    credentials: UserLogin,
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Authenticate credentials and return JWT access/refresh tokens."""
    try:
        tokens = await AuthService.login_user(db, credentials)
        return success_response(data=tokens.model_dump(), message="Logged in successfully")
    except HTTPException as e:
        raise e
    except Exception as e:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=f"Login failed: {str(e)}"
        )

@router.post("/refresh", response_model=Dict[str, Any])
async def refresh_token(
    refresh_in: TokenRefresh,
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Exchange a refresh token for a new access token."""
    try:
        tokens = await AuthService.refresh_access_token(db, refresh_in.refresh_token)
        return success_response(data=tokens.model_dump(), message="Token refreshed successfully")
    except HTTPException as e:
        raise e
    except Exception as e:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Token refresh failed"
        )

@router.get("/me", response_model=Dict[str, Any])
async def get_me(current_user: Dict[str, Any] = Depends(get_current_user)):
    """Fetch current user account information."""
    user_resp = UserResponse.from_db(current_user)
    return success_response(data=user_resp, message="User details retrieved successfully")
