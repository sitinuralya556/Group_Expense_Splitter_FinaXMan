package com.example.finaxman.utils

import com.example.finaxman.data.entity.Notification
import com.example.finaxman.data.repository.NotificationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.finaxman.data.remote.NotificationRemoteDataSource

object NotificationHelper {

    fun triggerNotification(
        userId: Int,
        groupId: Int,
        message: String
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            val repository = NotificationRepository(
                NotificationRemoteDataSource()
            )

            repository.insertNotification(
                Notification(
                    user_id = userId,
                    group_id = groupId,
                    message = message
                )
            )
        }
    }
}
