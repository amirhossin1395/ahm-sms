package com.ahm.sms.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SmsMessageDao {
    @Query("SELECT * FROM sms_messages WHERE isArchived = 0 AND isSpam = 0 ORDER BY dateMillis DESC")
    fun observeInbox(): Flow<List<SmsMessageEntity>>

    @Query("SELECT * FROM sms_messages WHERE threadAddress = :address ORDER BY dateMillis ASC")
    fun observeThread(address: String): Flow<List<SmsMessageEntity>>

    @Query("SELECT * FROM sms_messages WHERE isArchived = 0 AND isSpam = 0 AND (body LIKE '%' || :query || '%' OR address LIKE '%' || :query || '%') ORDER BY dateMillis DESC")
    fun search(query: String): Flow<List<SmsMessageEntity>>

    @Query("SELECT * FROM sms_messages WHERE isArchived = 1 ORDER BY dateMillis DESC")
    fun observeArchived(): Flow<List<SmsMessageEntity>>

    @Query("SELECT * FROM sms_messages WHERE isStarred = 1 AND isArchived = 0 AND isSpam = 0 ORDER BY dateMillis DESC")
    fun observeStarred(): Flow<List<SmsMessageEntity>>

    @Query("SELECT * FROM sms_messages WHERE isSpam = 1 ORDER BY dateMillis DESC")
    fun observeSpam(): Flow<List<SmsMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(message: SmsMessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(messages: List<SmsMessageEntity>): List<Long>

    @Update
    suspend fun update(message: SmsMessageEntity)

    @Query("UPDATE sms_messages SET isArchived = :archived WHERE threadAddress = :address")
    suspend fun setArchived(address: String, archived: Boolean)

    @Query("UPDATE sms_messages SET isStarred = :starred WHERE id = :messageId")
    suspend fun setStarred(messageId: Long, starred: Boolean)

    @Query("UPDATE sms_messages SET isSpam = :spam WHERE threadAddress = :address")
    suspend fun setSpam(address: String, spam: Boolean)

    @Query("DELETE FROM sms_messages WHERE id = :messageId")
    suspend fun delete(messageId: Long)

    @Query("SELECT COUNT(*) FROM sms_messages")
    fun observeCount(): Flow<Int>
}
