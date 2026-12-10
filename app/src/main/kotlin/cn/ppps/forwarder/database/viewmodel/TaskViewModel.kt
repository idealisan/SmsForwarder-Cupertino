package cn.ppps.forwarder.database.viewmodel

import androidx.lifecycle.ViewModel
import cn.ppps.forwarder.database.dao.TaskDao
import cn.ppps.forwarder.database.entity.Task
import cn.ppps.forwarder.database.ext.ioThread
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest

class TaskViewModel(private val dao: TaskDao) : ViewModel() {
    private val _type = MutableStateFlow("mine")
    val type: String get() = _type.value

    fun setType(type: String): TaskViewModel {
        _type.value = type
        return this
    }

    val tasks: Flow<List<Task>> = _type.flatMapLatest { t ->
        if (t == "mine") dao.flowMine() else dao.flowFixed()
    }

    fun insertOrUpdate(task: Task) = ioThread {
        if (task.id > 0) dao.update(task) else dao.insert(task)
    }

    fun delete(id: Long) = ioThread {
        dao.delete(id)
    }

    fun updateStatus(id: Long, status: Int) = ioThread {
        dao.updateStatus(id, status)
    }
}
