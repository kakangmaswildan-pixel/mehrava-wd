package com.mumtaziawildan.mehrava.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mumtaziawildan.mehrava.data.model.BudgetItem
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.repository.BudgetRepository
import kotlinx.coroutines.launch

class BudgetViewModel(private val repository: BudgetRepository = BudgetRepository()) : ViewModel() {

    private val _budgetItems = MutableLiveData<Resource<List<BudgetItem>>>()
    val budgetItems: LiveData<Resource<List<BudgetItem>>> = _budgetItems

    private val _saveStatus = MutableLiveData<Resource<Boolean>>()
    val saveStatus: LiveData<Resource<Boolean>> = _saveStatus

    private val _deleteStatus = MutableLiveData<Resource<Boolean>>()
    val deleteStatus: LiveData<Resource<Boolean>> = _deleteStatus

    fun loadBudgetItems(userId: String) {
        viewModelScope.launch {
            repository.getBudgetItems(userId).collect {
                _budgetItems.value = it
            }
        }
    }

    fun saveBudgetItem(userId: String, item: BudgetItem) {
        viewModelScope.launch {
            repository.saveBudgetItem(userId, item).collect {
                _saveStatus.value = it
            }
        }
    }

    fun deleteBudgetItem(userId: String, itemId: String) {
        viewModelScope.launch {
            repository.deleteBudgetItem(userId, itemId).collect {
                _deleteStatus.value = it
            }
        }
    }
}
