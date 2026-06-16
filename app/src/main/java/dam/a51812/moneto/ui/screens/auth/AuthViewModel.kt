package dam.a51812.moneto.ui.screens.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dam.a51812.moneto.R
import dam.a51812.moneto.data.SavingRepository
import dam.a51812.moneto.data.UserRepository
import dam.a51812.moneto.data.local.MonetoDatabase
import dam.a51812.moneto.model.Saving
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthState(
    val loading: Boolean = false,
    val error: String? = null
)

class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = UserRepository()
    private val savingRepo = SavingRepository(MonetoDatabase.get(app).savingDao())
    private val _state = MutableStateFlow(AuthState())
    val state = _state.asStateFlow()

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _state.value = AuthState(loading = true)
            try {
                repo.login(email, password)
                onSuccess()
            } catch (e: Exception) {
                _state.value = AuthState(error = e.message)
            }
        }
    }

    fun register(email: String, password: String, name: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _state.value = AuthState(loading = true)
            try {
                repo.register(email, password, name)
                // poupanca default para o user novo, nome no idioma atual (o que o user tinha ao criar conta)
                val nomeDefault = getApplication<Application>().getString(R.string.saving_default_name)
                savingRepo.saveSaving(Saving(userId = repo.currentUserId ?: "", name = nomeDefault, slider = 50))
                onSuccess()
            } catch (e: Exception) {
                _state.value = AuthState(error = e.message)
            }
        }
    }
}
