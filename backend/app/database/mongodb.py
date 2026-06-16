import logging
from motor.motor_asyncio import AsyncIOMotorClient, AsyncIOMotorDatabase
from app.core.config import settings
from app.database.collections import (
    USERS_COLLECTION,
    EXPENSES_COLLECTION,
    INCOME_COLLECTION,
    BUDGETS_COLLECTION
)

logger = logging.getLogger(__name__)

class MongoClientManager:
    client: AsyncIOMotorClient = None
    db: AsyncIOMotorDatabase = None

db_manager = MongoClientManager()

async def connect_to_mongo():
    """Establish connection to MongoDB and assign the database instance."""
    logger.info(f"Connecting to MongoDB at {settings.MONGODB_URL}...")
    db_manager.client = AsyncIOMotorClient(settings.MONGODB_URL)
    db_manager.db = db_manager.client[settings.DATABASE_NAME]
    logger.info("Connected to MongoDB successfully.")
    
    # Create indexes automatically on startup
    await create_db_indexes()

async def close_mongo_connection():
    """Disconnect from MongoDB."""
    if db_manager.client:
        logger.info("Closing MongoDB connection...")
        db_manager.client.close()
        logger.info("MongoDB connection closed.")

async def get_database() -> AsyncIOMotorDatabase:
    """Dependency helper to get the database instance."""
    if db_manager.db is None:
        # Fallback in case main lifespans didn't run (e.g. testing)
        db_manager.client = AsyncIOMotorClient(settings.MONGODB_URL)
        db_manager.db = db_manager.client[settings.DATABASE_NAME]
    return db_manager.db

async def create_db_indexes():
    """Create indexes for performance and constraint guarantees."""
    db = db_manager.db
    if db is None:
        return

    try:
        # Users Collection Indexes
        # Unique index on email
        await db[USERS_COLLECTION].create_index("email", unique=True)
        
        # Expenses Collection Indexes
        # Regular/compound indexes for searching and sorting by date/category
        await db[EXPENSES_COLLECTION].create_index([("user_id", 1), ("expense_date", -1)])
        await db[EXPENSES_COLLECTION].create_index("category")
        
        # Income Collection Indexes
        await db[INCOME_COLLECTION].create_index([("user_id", 1), ("date", -1)])
        await db[INCOME_COLLECTION].create_index("source")
        
        # Budgets Collection Indexes
        # Ensure a user has at most one budget per category
        await db[BUDGETS_COLLECTION].create_index([("user_id", 1), ("category", 1)], unique=True)
        
        logger.info("MongoDB database indexes successfully created/verified.")
    except Exception as e:
        logger.error(f"Failed to create database indexes: {e}")
