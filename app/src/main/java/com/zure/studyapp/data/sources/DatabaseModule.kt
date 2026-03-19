package com.zure.studyapp.data.sources

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): StudyAppDatabase {
        return Room.databaseBuilder(
            context,
            StudyAppDatabase::class.java,
            "study_app_database"
        ).build()
    }

    @Provides
    @Singleton
    fun provideCategoryDao(database: StudyAppDatabase): CategoryDao {
        return database.categoryDao()
    }

    @Provides
    @Singleton
    fun provideQuestionDao(database: StudyAppDatabase): QuestionDao {
        return database.questionDao()
    }
}
