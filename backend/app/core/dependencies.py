from fastapi import Depends, HTTPException, status
from fastapi.security import OAuth2PasswordBearer
from app.core.config import settings
from app.core.security import decode_token
from app.database.mongodb import get_database
from app.database.collections import USERS_COLLECTION
from motor.motor_asyncio import AsyncIOMotorDatabase
from typing import Dict, Any

# Token URL corresponds to the POST register/login endpoint
oauth2_scheme = OAuth2PasswordBearer(tokenUrl="/api/auth/login")

async def get_current_user(
    token: str = Depends(oauth2_scheme),
    db: AsyncIOMotorDatabase = Depends(get_database)
) -> Dict[str, Any]:
    """
    Dependency to fetch the currently authenticated user from the database.
    Raises HTTPException (401 Unauthorized) if validation fails.
    """
    credentials_exception = HTTPException(
        status_code=status.HTTP_401_UNAUTHORIZED,
        detail="Could not validate credentials",
        headers={"WWW-Authenticate": "Bearer"},
    )
    
    payload = decode_token(token, settings.JWT_SECRET_KEY)
    if payload is None:
        raise credentials_exception
        
    user_id: str = payload.get("sub")
    token_type: str = payload.get("type")
    
    if user_id is None or token_type != "access":
        raise credentials_exception
        
    user = await db[USERS_COLLECTION].find_one({"_id": user_id})
    if user is None:
        raise credentials_exception
        
    return user
