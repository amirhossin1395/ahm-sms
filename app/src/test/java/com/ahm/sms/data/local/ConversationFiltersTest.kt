package com.ahm.sms.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class ConversationFiltersTest {
    private fun message(
        id: Long,
        thread: String,
        date: Long,
        type: Int = 1,
        read: Boolean = true,
        starred: Boolean = false
    ) = SmsMessageEntity(
        id = id,
        address = thread,
        threadAddress = thread,
        body = "message-$id",
        dateMillis = date,
        type = type,
        read = read,
        isStarred = starred
    )

    @Test
    fun allReturnsLatestMessagePerThreadInNewestFirstOrder() {
        val result = filterConversations(
            listOf(message(1, "A", 10), message(2, "A", 20), message(3, "B", 15)),
            InboxFilter.ALL
        )
        assertEquals(listOf(2L, 3L), result.map { it.id })
    }

    @Test
    fun unreadIncludesThreadWithAnyUnreadIncomingMessage() {
        val result = filterConversations(
            listOf(message(1, "A", 10, read = false), message(2, "A", 20, read = true)),
            InboxFilter.UNREAD
        )
        assertEquals(listOf(2L), result.map { it.id })
    }

    @Test
    fun unreadDoesNotTreatOutgoingMessagesAsUnread() {
        val result = filterConversations(
            listOf(message(1, "A", 10, type = 2, read = false)),
            InboxFilter.UNREAD
        )
        assertEquals(emptyList<Long>(), result.map { it.id })
    }

    @Test
    fun starredMatchesAnyStarredMessageInThread() {
        val result = filterConversations(
            listOf(message(1, "A", 10, starred = true), message(2, "A", 20)),
            InboxFilter.STARRED
        )
        assertEquals(listOf(2L), result.map { it.id })
    }

    @Test
    fun sentMatchesThreadsWhoseLatestMessageIsOutgoing() {
        val result = filterConversations(
            listOf(message(1, "A", 10, type = 2), message(2, "B", 20, type = 1)),
            InboxFilter.SENT
        )
        assertEquals(listOf(1L), result.map { it.id })
    }
}
