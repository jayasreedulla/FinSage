# FinSage Personal Finance Management Backend

Welcome to the production-ready FastAPI backend for **FinSage**, your Personal Finance Management Android application. This backend leverages MongoDB for persistent document storage, provides secure JWT Authentication, aggregates financial analytics, and integrates Google Gemini/OpenAI for smart financial advice.

---

## Technical Stack
- **FastAPI**: Modern, fast (high-performance) web framework for building APIs.
- **MongoDB & Motor**: Asynchronous MongoDB database driver.
- **JWT & Pydantic V2**: Robust security token handling and schema validation.
- **Passlib & Cryptography**: Secure bcrypt hashing for passwords.
- **Google Gemini & OpenAI SDKs**: Intelligent Financial Advisor integrations.

---

## 1. Installation & Local Setup

### Prerequisites
- **Python 3.12+** installed on your system.
- **MongoDB** installed and running (locally or on Atlas).

### Setup Steps
1. Navigate to the backend directory:
   ```bash
   cd backend
   ```

2. Create a virtual environment:
   ```bash
   python -m venv venv
   ```

3. Activate the virtual environment:
   - **Windows (PowerShell)**:
     ```powershell
     .\venv\Scripts\Activate.ps1
     ```
   - **macOS/Linux**:
     ```bash
     source venv/bin/activate
     ```

4. Install the required dependencies:
   ```bash
   pip install -r requirements.txt
   ```

---

## 2. MongoDB Setup
The backend connects to MongoDB using the URI specified in the configuration. 

### Running MongoDB Locally
- **Windows**: If MongoDB is installed as a service, it should be running automatically. If not, start it using:
  ```cmd
  mongod --dbpath "C:\data\db"
  ```
- **Docker**: You can spin up MongoDB instantly using Docker:
  ```bash
  docker run -d --name finsage-mongo -p 27017:27017 mongo:latest
  ```

### Verification
Once the FastAPI app starts, it will automatically connect to MongoDB and create the necessary collection indexes for optimal performance:
- Unique index on `users.email`
- Compound index on `expenses.user_id` + `expenses.expense_date`
- Compound index on `income.user_id` + `income.date`
- Unique index on `budgets.user_id` + `budgets.category` to prevent duplicate budget rules per user.

---

## 3. Environment Variables (`.env`)

Create a `.env` file in the root of the `backend/` folder (or modify the pre-created `.env` file):

```ini
# Server Settings
PORT=8000
HOST=0.0.0.0
ENVIRONMENT=development

# MongoDB Settings
MONGODB_URL=mongodb://localhost:27017
DATABASE_NAME=finsage_db

# Security Settings
# Generate secure keys using: openssl rand -hex 32
JWT_SECRET_KEY=9a7c36a445dbe19e0789ad4db23db8d5300062a4f6cf7d8fe9e8e25d2ea99a0f
JWT_REFRESH_SECRET_KEY=df39f379685a420b991b15c7ee0dfcbb3f5e04278453b3b2be0e87d00f86cb32
ACCESS_TOKEN_EXPIRE_MINUTES=1440
REFRESH_TOKEN_EXPIRE_DAYS=30

# AI Advisor Configuration (Set at least one)
GEMINI_API_KEY=your_gemini_api_key_here
OPENAI_API_KEY=
AI_PROVIDER=gemini
```

---

## 4. Running the Backend

Start the development server using Uvicorn:
```bash
uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
```

- **Swagger Documentation**: Open [http://localhost:8000/docs](http://localhost:8000/docs) in your browser to inspect and interact with the endpoints.
- **Redoc Documentation**: Alternative API overview available at [http://localhost:8000/redoc](http://localhost:8000/redoc).

---

## 5. Android Retrofit Integration Examples

Since the current Android codebase is built using Firebase and in-memory mock datasets, here is a complete blueprint on how to swap them with API calls to this new FastAPI backend.

### Step 5.1: Define API Response Envelope
Since the backend returns values wrapped in a standard JSON response (`{ success: Boolean, message: String, data: T }`), declare a generic response envelope in Kotlin:

```kotlin
package com.finsage.app.data.api

import com.google.gson.annotations.SerializedName

data class ApiResponse<T>(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: T?
)
```

### Step 5.2: Declare Request and Response Models
Aligning with standard Kotlin model files:

```kotlin
package com.finsage.app.data.api.model

import com.google.gson.annotations.SerializedName

// Authentication
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class TokenResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String,
    @SerializedName("token_type") val tokenType: String
)

data class TokenRefreshRequest(
    @SerializedName("refresh_token") val refreshToken: String
)

data class UserResponse(
    val id: String,
    val name: String,
    val email: String,
    @SerializedName("created_at") val createdAt: Long
)

// Expenses
data class ExpenseCreateRequest(
    val id: String?, // Client UUID
    val title: String,
    val category: String,
    val amount: Double,
    val description: String,
    @SerializedName("payment_method") val paymentMethod: String,
    @SerializedName("expense_date") val expenseDate: Long
)

data class ExpenseResponse(
    val id: String,
    @SerializedName("user_id") val userId: String,
    val title: String,
    val category: String,
    val amount: Double,
    val description: String,
    @SerializedName("payment_method") val paymentMethod: String,
    @SerializedName("expense_date") val expenseDate: Long,
    @SerializedName("created_at") val createdAt: Long
)

// Budgets
data class BudgetCreateRequest(
    val id: String?,
    val category: String,
    @SerializedName("monthly_limit") val monthlyLimit: Double
)

data class BudgetResponse(
    val id: String,
    @SerializedName("user_id") val userId: String,
    val category: String,
    @SerializedName("monthly_limit") val monthlyLimit: Double,
    @SerializedName("spent_amount") val spentAmount: Double,
    @SerializedName("remaining_amount") val remainingAmount: Double
)

// AI Financial Advisor
data class AdvisorRequest(
    @SerializedName("income_data") val incomeData: List<Any>? = null,
    @SerializedName("expense_data") val expenseData: List<ExpenseResponse>? = null,
    @SerializedName("budget_data") val budgetData: List<BudgetResponse>? = null
)

data class AdvisorResponse(
    @SerializedName("savings_recommendations") val savingsRecommendations: List<String>,
    @SerializedName("overspending_warnings") val overspendingWarnings: List<String>,
    @SerializedName("investment_suggestions") val investmentSuggestions: List<String>,
    @SerializedName("budgeting_advice") val budgetingAdvice: List<String>,
    @SerializedName("financial_health_score") val financialHealthScore: Int
)
```

### Step 5.3: Define Retrofit Service Interface
```kotlin
package com.finsage.app.data.api

import com.finsage.app.data.api.model.*
import retrofit2.http.*

interface FinSageApiService {
    
    // Auth Routes
    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): ApiResponse<UserResponse>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<TokenResponse>

    @POST("api/auth/refresh")
    suspend fun refreshToken(@Body request: TokenRefreshRequest): ApiResponse<TokenResponse>

    @GET("api/auth/me")
    suspend fun getMe(): ApiResponse<UserResponse>

    // Expense Routes
    @POST("api/expenses")
    suspend fun createExpense(@Body request: ExpenseCreateRequest): ApiResponse<ExpenseResponse>

    @GET("api/expenses")
    suspend fun getExpenses(
        @Query("category") category: String? = null,
        @Query("start_date") startDate: Long? = null,
        @Query("end_date") endDate: Long? = null
    ): ApiResponse<List<ExpenseResponse>>

    @GET("api/expenses/{id}")
    suspend fun getExpenseById(@Path("id") id: String): ApiResponse<ExpenseResponse>

    @PUT("api/expenses/{id}")
    suspend fun updateExpense(@Path("id") id: String, @Body request: ExpenseCreateRequest): ApiResponse<ExpenseResponse>

    @DELETE("api/expenses/{id}")
    suspend fun deleteExpense(@Path("id") id: String): ApiResponse<Void>

    // Budget Routes
    @POST("api/budget")
    suspend fun setBudget(@Body request: BudgetCreateRequest): ApiResponse<BudgetResponse>

    @GET("api/budget")
    suspend fun getBudgets(): ApiResponse<List<BudgetResponse>>

    @PUT("api/budget/{id}")
    suspend fun updateBudget(@Path("id") id: String, @Body request: BudgetCreateRequest): ApiResponse<BudgetResponse>

    @DELETE("api/budget/{id}")
    suspend fun deleteBudget(@Path("id") id: String): ApiResponse<Void>

    // AI Advisor Routes
    @POST("api/advisor/analyze")
    suspend fun analyzeFinances(@Body request: AdvisorRequest): ApiResponse<AdvisorResponse>
}
```

### Step 5.4: Setup Retrofit Client with JWT Header Injection
To make requests to protected routes, Retrofit must automatically attach the current JWT access token. Use an OkHttpClient Interceptor:

```kotlin
package com.finsage.app.data.api

import android.content.Context
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class RetrofitClient(private val context: Context) {
    private val sharedPrefs = context.getSharedPreferences("finsage_auth_prefs", Context.MODE_PRIVATE)

    private val authInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        val token = sharedPrefs.getString("access_token", null)

        val newRequest = if (token != null) {
            originalRequest.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            originalRequest
        }
        chain.proceed(newRequest)
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .build()

    val apiService: FinSageApiService by lazy {
        Retrofit.Builder()
            // When running on standard Android Emulator, "10.0.2.2" maps back to developer's localhost
            .baseUrl("http://10.0.2.2:8000/") 
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FinSageApiService::class.java)
    }
}
```

### Step 5.5: Replace existing repositories
You can create an `ApiAuthRepository` that replaces the Firebase code:

```kotlin
package com.finsage.app.data.repository

import android.content.Context
import com.finsage.app.data.api.RetrofitClient
import com.finsage.app.data.api.model.LoginRequest
import com.finsage.app.data.api.model.RegisterRequest
import com.finsage.app.data.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class ApiAuthRepository(private val context: Context) {
    private val apiService = RetrofitClient(context).apiService
    private val sharedPrefs = context.getSharedPreferences("finsage_auth_prefs", Context.MODE_PRIVATE)
    
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser

    suspend fun login(email: String, password: String): User {
        val response = apiService.login(LoginRequest(email, password))
        if (response.success && response.data != null) {
            sharedPrefs.edit()
                .putString("access_token", response.data.accessToken)
                .putString("refresh_token", response.data.refreshToken)
                .apply()
            
            // Get user details
            val meResponse = apiService.getMe()
            if (meResponse.success && meResponse.data != null) {
                val u = User(
                    uid = meResponse.data.id,
                    name = meResponse.data.name,
                    email = meResponse.data.email,
                    createdAt = meResponse.data.createdAt
                )
                _currentUser.value = u
                return u
            }
        }
        throw Exception(response.message ?: "Authentication failed")
    }

    suspend fun signUp(name: String, email: String, password: String): User {
        val response = apiService.register(RegisterRequest(name, email, password))
        if (response.success && response.data != null) {
            // Automatically log in or notify UI
            return login(email, password)
        }
        throw Exception(response.message ?: "Registration failed")
    }

    fun logout() {
        sharedPrefs.edit().clear().apply()
        _currentUser.value = null
    }
}
```
