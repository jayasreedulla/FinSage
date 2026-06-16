import uuid
from datetime import datetime, timezone
from fastapi import HTTPException, status
from motor.motor_asyncio import AsyncIOMotorDatabase
from app.core.config import settings
from app.core.security import (
    hash_password,
    verify_password,
    create_access_token,
    create_refresh_token,
    decode_token
)
from app.database.collections import USERS_COLLECTION
from app.schemas.auth import UserRegister, UserLogin, Token, UserResponse
from app.models.user import UserDB

class AuthService:
    @staticmethod
    async def register_user(db: AsyncIOMotorDatabase, user_in: UserRegister) -> UserResponse:
        """Register a new user in the database."""
        # Check if email is already taken
        existing_user = await db[USERS_COLLECTION].find_one({"email": user_in.email})
        if existing_user:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="A user with this email already exists."
            )
            
        # Create user database representation
        user_id = str(uuid.uuid4())
        hashed_pwd = hash_password(user_in.password)
        created_at_dt = datetime.now(timezone.utc)
        
        user_db = UserDB(
            id=user_id,
            name=user_in.name,
            email=user_in.email,
            hashed_password=hashed_pwd,
            created_at=created_at_dt
        )
        
        # Insert into MongoDB
        await db[USERS_COLLECTION].insert_one(user_db.model_dump(by_alias=True))
        
        # Return serialized schema representation
        return UserResponse(
            id=user_id,
            name=user_in.name,
            email=user_in.email,
            created_at=created_at_dt.timestamp()
        )

    @staticmethod
    async def login_user(db: AsyncIOMotorDatabase, credentials: UserLogin) -> Token:
        """Authenticate user and return JWT access and refresh tokens."""
        user = await db[USERS_COLLECTION].find_one({"email": credentials.email})
        if not user or not verify_password(credentials.password, user["hashed_password"]):
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Incorrect email or password",
                headers={"WWW-Authenticate": "Bearer"},
            )
            
        user_id = user["_id"]
        access_token = create_access_token(subject=user_id)
        refresh_token = create_refresh_token(subject=user_id)
        
        return Token(
            access_token=access_token,
            refresh_token=refresh_token
        )

    @staticmethod
    async def refresh_access_token(db: AsyncIOMotorDatabase, refresh_token_str: str) -> Token:
        """Issue a new access token using a valid refresh token."""
        payload = decode_token(refresh_token_str, settings.JWT_REFRESH_SECRET_KEY)
        if not payload or payload.get("type") != "refresh":
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Invalid or expired refresh token",
                headers={"WWW-Authenticate": "Bearer"},
            )
            
        user_id = payload.get("sub")
        if not user_id:
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Invalid token payload",
            )
            
        # Verify user still exists in the database
        user = await db[USERS_COLLECTION].find_one({"_id": user_id})
        if not user:
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="User not found",
            )
            
        # Issue new tokens
        access_token = create_access_token(subject=user_id)
        new_refresh_token = create_refresh_token(subject=user_id)
        
        return Token(
            access_token=access_token,
            refresh_token=new_refresh_token
        )
