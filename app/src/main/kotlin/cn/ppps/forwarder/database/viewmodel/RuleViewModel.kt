package cn.ppps.forwarder.database.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import cn.ppps.forwarder.database.dao.RuleDao
import cn.ppps.forwarder.database.entity.Rule
import cn.ppps.forwarder.database.ext.ioThread
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest

class RuleViewModel(private val dao: RuleDao) : ViewModel() {
    private val _type = MutableStateFlow("sms")
    val type: String get() = _type.value

    fun setType(type: String): RuleViewModel {
        _type.value = type
        return this
    }

    fun refresh() {}

    val allRules: Flow<PagingData<Rule>> = Pager(
        config = PagingConfig(
            pageSize = 10,
            enablePlaceholders = false,
            initialLoadSize = 10
        )
    ) { dao.pagingSource(_type.value) }.flow.cachedIn(viewModelScope)

    val rules: Flow<List<Rule>> = _type
        .flatMapLatest { t -> dao.flowByType(t) }

    fun insertOrUpdate(rule: Rule) = ioThread {
        if (rule.id > 0) dao.update(rule) else dao.insert(rule)
    }

    fun delete(id: Long) = ioThread {
        dao.delete(id)
    }
}
