package com.ahm.sms.data.local

/**
 * Inbox views are derived from the messages in each thread.
 * Keeping this transformation pure makes filtering predictable and testable.
 */
enum class InboxFilter {
    ALL,
    UNREAD,
    STARRED,
    SENT
}

/**
 * Returns one latest-message preview per conversation, applying the selected view.
 *
 * A conversation is unread when at least one incoming message has not been read.
 * A conversation is starred when any message in its history is starred.
 * Sent view is based on the latest message in the thread.
 */
fun filterConversations(
    messages: List<SmsMessageEntity>,
    filter: InboxFilter,
    sentMessageType: Int = 2
): List<SmsMessageEntity> {
    return messages
        .groupBy(SmsMessageEntity::threadAddress)
        .mapNotNull { (_, thread) ->
            val latest = thread.maxByOrNull(SmsMessageEntity::dateMillis) ?: return@mapNotNull null
            val matches = when (filter) {
                InboxFilter.ALL -> true
                InboxFilter.UNREAD -> thread.any { !it.read && it.type != sentMessageType }
                InboxFilter.STARRED -> thread.any(SmsMessageEntity::isStarred)
                InboxFilter.SENT -> latest.type == sentMessageType
            }
            latest.takeIf { matches }
        }
        .sortedByDescending(SmsMessageEntity::dateMillis)
}
