package com.finsage.app.data.repository

import android.content.Context
import com.finsage.app.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.tasks.await

class AuthRepository(private val context: Context) {
    private var auth: FirebaseAuth? = null
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser

    private val sharedPrefs = context.getSharedPreferences("finsage_auth_prefs", Context.MODE_PRIVATE)
    private var isMockMode = false

    init {
        try {
            auth = FirebaseAuth.getInstance()
            val firebaseUser = auth?.currentUser
            if (firebaseUser != null) {
                _currentUser.value = User(
                    uid = firebaseUser.uid,
                    name = firebaseUser.displayName ?: "FinSage User",
                    email = firebaseUser.email ?: ""
                )
            } else {
                checkLocalMockUser()
            }
        } catch (e: Exception) {
            isMockMode = true
            checkLocalMockUser()
        }
    }

    private fun checkLocalMockUser() {
        val uid = sharedPrefs.getString("mock_uid", null)
        if (uid != null) {
            val name = sharedPrefs.getString("mock_name", "Mock User") ?: "Mock User"
            val email = sharedPrefs.getString("mock_email", "") ?: ""
            _currentUser.value = User(uid = uid, name = name, email = email)
        } else {
            _currentUser.value = null
        }
    }

    suspend fun login(email: String, password: String): User {
        if (isMockMode || auth == null) {
            return loginMock(email, password)
        }
        return try {
            val result = auth!!.signInWithEmailAndPassword(email, password).await()
            val firebaseUser = result.user ?: throw Exception("User was null after sign in")
            val user = User(
                uid = firebaseUser.uid,
                name = firebaseUser.displayName ?: "FinSage User",
                email = firebaseUser.email ?: ""
            )
            _currentUser.value = user
            user
        } catch (e: Exception) {
            if (e.message?.contains("FirebaseApp") == true || e.message?.contains("init") == true || e.message?.contains("credentials") == true) {
                isMockMode = true
                loginMock(email, password)
            } else {
                throw e
            }
        }
    }

    private fun loginMock(email: String, password: String): User {
        if (email.isBlank() || password.length < 6) {
            throw Exception("Invalid email or password (minimum 6 characters)")
        }
        val name = email.substringBefore("@").replaceFirstChar { it.uppercase() }
        val uid = "mock_uid_${email.hashCode()}"
        val user = User(uid = uid, name = name, email = email)
        
        sharedPrefs.edit()
            .putString("mock_uid", uid)
            .putString("mock_name", name)
            .putString("mock_email", email)
            .apply()
            
        _currentUser.value = user
        return user
    }

    suspend fun signUp(name: String, email: String, password: String): User {
        if (isMockMode || auth == null) {
            return signUpMock(name, email, password)
        }
        return try {
            val result = auth!!.createUserWithEmailAndPassword(email, password).await()
            val firebaseUser = result.user ?: throw Exception("User registration failed")
            
            try {
                val profileUpdates = userProfileChangeRequest {
                    displayName = name
                }
                firebaseUser.updateProfile(profileUpdates).await()
            } catch (e: Exception) {}

            val user = User(
                uid = firebaseUser.uid,
                name = name,
                email = email
            )
            _currentUser.value = user
            user
        } catch (e: Exception) {
            if (e.message?.contains("FirebaseApp") == true || e.message?.contains("init") == true) {
                isMockMode = true
                signUpMock(name, email, password)
            } else {
                throw e
            }
        }
    }

    private fun signUpMock(name: String, email: String, password: String): User {
        if (name.isBlank() || email.isBlank() || password.length < 6) {
            throw Exception("Invalid registration details")
        }
        val uid = "mock_uid_${email.hashCode()}"
        val user = User(uid = uid, name = name, email = email)
        
        sharedPrefs.edit()
            .putString("mock_uid", uid)
            .putString("mock_name", name)
            .putString("mock_email", email)
            .apply()
            
        _currentUser.value = user
        return user
    }

    suspend fun resetPassword(email: String) {
        if (isMockMode || auth == null) {
            if (email.isBlank()) throw Exception("Email cannot be empty")
            return
        }
        try {
            auth!!.sendPasswordResetEmail(email).await()
        } catch (e: Exception) {
            if (e.message?.contains("FirebaseApp") == true || e.message?.contains("init") == true) {
                isMockMode = true
                return
            } else {
                throw e
            }
        }
    }

    fun logout() {
        try {
            auth?.signOut()
        } catch (e: Exception) {}
        
        sharedPrefs.edit().clear().apply()
        _currentUser.value = null
    }

    fun updateProfile(name: String): User {
        val current = _currentUser.value ?: throw Exception("No user is logged in")
        val updated = current.copy(name = name)
        
        if (isMockMode || auth == null) {
            sharedPrefs.edit().putString("mock_name", name).apply()
            _currentUser.value = updated
            return updated
        }

        try {
            val firebaseUser = auth?.currentUser
            if (firebaseUser != null) {
                val profileUpdates = userProfileChangeRequest {
                    displayName = name
                }
                firebaseUser.updateProfile(profileUpdates)
            }
        } catch (e: Exception) {}

        _currentUser.value = updated
        return updated
    }
}
