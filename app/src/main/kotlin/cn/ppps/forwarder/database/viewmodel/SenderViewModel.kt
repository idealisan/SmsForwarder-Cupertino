package cn.ppps.forwarder.database.viewmodel

import androidx.lifecycle.ViewModel
import cn.ppps.forwarder.database.dao.SenderDao
import cn.ppps.forwarder.database.entity.Sender
import cn.ppps.forwarder.database.ext.ioThread
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest

class SenderViewModel(private val dao: SenderDao) : ViewModel() {
    private val _status = MutableStateFlow(1)
    val status: Int get() = _status.value

    fun setStatus(status: Int): SenderViewModel {
        _status.value = status
        return this
    }

    val senders: Flow<List<Sender>> = _status.flatMapLatest { s -> dao.flowByStatus(s) }

    fun insertOrUpdate(sender: Sender) = ioThread {
        if (sender.id > 0) dao.update(sender) else dao.insert(sender)
    }

    fun delete(id: Long) = ioThread {
        dao.delete(id)
    }
}
