package cn.ppps.forwarder.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao {
    @Query("SELECT * FROM channel ORDER BY id DESC")
    fun flowAll(): Flow<List<Channel>>

    @Query("SELECT * FROM channel ORDER BY id DESC")
    suspend fun all(): List<Channel>

    @Query("SELECT * FROM channel WHERE id = :id")
    suspend fun get(id: Long): Channel?

    @Insert
    suspend fun insert(channel: Channel): Long

    @Update
    suspend fun update(channel: Channel)

    @Query("DELETE FROM channel WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface RuleDao {
    @Query("SELECT * FROM rule ORDER BY id DESC")
    fun flowAll(): Flow<List<Rule>>

    @Query("SELECT * FROM rule ORDER BY id ASC")
    suspend fun all(): List<Rule>

    @Query("SELECT * FROM rule WHERE enabled = 1 ORDER BY id ASC")
    suspend fun enabledRules(): List<Rule>

    @Query("SELECT * FROM rule WHERE id = :id")
    suspend fun get(id: Long): Rule?

    @Insert
    suspend fun insert(rule: Rule): Long

    @Update
    suspend fun update(rule: Rule)

    @Query("DELETE FROM rule WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface LogDao {
    @Query("SELECT * FROM forward_log ORDER BY id DESC LIMIT 500")
    fun flowRecent(): Flow<List<ForwardLog>>

    @Query("SELECT * FROM forward_log WHERE id = :id")
    suspend fun get(id: Long): ForwardLog?

    @Insert
    suspend fun insert(log: ForwardLog): Long

    @Update
    suspend fun update(log: ForwardLog)

    @Query("DELETE FROM forward_log")
    suspend fun clear()
}