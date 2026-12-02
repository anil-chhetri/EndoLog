package com.example.di

import com.example.notifications.AndroidReliefReminderScheduler
import com.example.notifications.AndroidTrackerReminderScheduler
import com.example.notifications.ReliefReminderScheduler
import com.example.notifications.TrackerReminderScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationModule {

  @Binds
  @Singleton
  abstract fun bindReliefReminderScheduler(
    impl: AndroidReliefReminderScheduler,
  ): ReliefReminderScheduler

  @Binds
  @Singleton
  abstract fun bindTrackerReminderScheduler(
    impl: AndroidTrackerReminderScheduler,
  ): TrackerReminderScheduler
}
