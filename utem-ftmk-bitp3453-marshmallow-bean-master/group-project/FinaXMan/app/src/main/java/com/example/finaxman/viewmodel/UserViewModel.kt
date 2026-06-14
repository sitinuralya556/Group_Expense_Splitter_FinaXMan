package com.example.finaxman.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.data.entity.User
import com.example.finaxman.data.remote.UserRemoteDataSource
import com.example.finaxman.data.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class UserViewModel : ViewModel() {

    private val repository = UserRepository(UserRemoteDataSource())

    private val _loginState = MutableStateFlow<SupabaseResult<User>?>(null)
    val loginState: StateFlow<SupabaseResult<User>?> = _loginState

    private val _registerState = MutableStateFlow<SupabaseResult<User>?>(null)
    val registerState: StateFlow<SupabaseResult<User>?> = _registerState

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _loginState.value = repository.login(email, password)
        }
    }

    fun register(email: String, password: String, name: String?, avatarUrl: String? = null) {
        viewModelScope.launch {
            _registerState.value = repository.register(email, password, name, avatarUrl)
        }
    }

    fun clearRegistrationState() {
        _registerState.value = null
    }
}
