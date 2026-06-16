import sys
import os

# Add the backend folder to path
sys.path.insert(0, os.path.dirname(__file__))

print("Verifying FinSage backend codebase compilation...")

try:
    print("1. Importing configurations and core dependencies...")
    from app.core.config import settings
    from app.core import security, dependencies
    
    print("2. Importing database collection helpers...")
    from app.database import collections, mongodb
    
    print("3. Importing models...")
    from app.models import user, expense, income, budget
    
    print("4. Importing schemas...")
    from app.schemas import auth, expense, income, budget, advisor
    
    print("5. Importing services...")
    from app.services.auth_service import AuthService
    from app.services.expense_service import ExpenseService
    from app.services.income_service import IncomeService
    from app.services.budget_service import BudgetService
    from app.services.analytics_service import AnalyticsService
    from app.services.ai_advisor_service import AIAdvisorService
    
    print("6. Importing routes...")
    from app.routes import auth, expenses, income, budget, analytics, advisor
    
    print("7. Importing main application configurations...")
    from app.main import app
    from app.utils.response import APIResponse
    
    print("\nSUCCESS: All FinSage backend modules compiled and imported successfully without errors!")
    sys.exit(0)
except Exception as e:
    print(f"\nERROR: Validation failed! Details: {e}", file=sys.stderr)
    import traceback
    traceback.print_exc()
    sys.exit(1)
