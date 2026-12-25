package com.sabbirtop111.sabbircloud.data.local.database

import androidx.room.RoomDatabaseConstructor

@Suppress("KotlinNoActualForExpect")
expect object SabbirCloudDatabaseConstructor : RoomDatabaseConstructor<SabbirCloudDatabase> {
    override fun initialize(): SabbirCloudDatabase
}
