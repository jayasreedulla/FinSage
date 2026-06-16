from typing import Any, Optional, TypeVar, Generic
from pydantic import BaseModel

T = TypeVar("T")

class APIResponse(BaseModel, Generic[T]):
    success: bool
    message: str
    data: Optional[T] = None

def success_response(data: Any = None, message: str = "Success") -> dict:
    """Return a successful API response dictionary."""
    return {
        "success": True,
        "message": message,
        "data": data
    }

def error_response(message: str = "Error occurred", data: Any = None) -> dict:
    """Return an error API response dictionary."""
    return {
        "success": False,
        "message": message,
        "data": data
    }
