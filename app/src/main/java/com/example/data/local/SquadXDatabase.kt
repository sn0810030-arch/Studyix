package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BlockedUser
import com.example.data.model.ChallengeEntity
import com.example.data.model.ChatThreadEntity
import com.example.data.model.CommentEntity
import com.example.data.model.FollowRelation
import com.example.data.model.MessageEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.PollEntity
import com.example.data.model.PollVoteEntity
import com.example.data.model.PostEntity
import com.example.data.model.SquadEntity
import com.example.data.model.SquadMemberEntity
import com.example.data.model.StoryEntity
import com.example.data.model.UserAccount
import com.example.data.model.UserReport

@Database(
    entities = [
        UserAccount::class,
        FollowRelation::class,
        BlockedUser::class,
        UserReport::class,
        SquadEntity::class,
        SquadMemberEntity::class,
        ChatThreadEntity::class,
        MessageEntity::class,
        StoryEntity::class,
        PostEntity::class,
        CommentEntity::class,
        PollEntity::class,
        PollVoteEntity::class,
        ChallengeEntity::class,
        NotificationEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class SquadXDatabase : RoomDatabase() {
    abstract fun dao(): SquadXDao

    companion object {
        @Volatile
        private var INSTANCE: SquadXDatabase? = null

        fun getInstance(context: Context): SquadXDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SquadXDatabase::class.java,
                    "squadx_local.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
