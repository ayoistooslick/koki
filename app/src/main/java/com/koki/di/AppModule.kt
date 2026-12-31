package com.koki.di

import com.koki.character.KokiStateController
import com.koki.service.NotificationHelper
import com.koki.service.ReminderNotifier
import com.koki.widget.KokiWidgetUpdater
import com.koki.widget.WidgetUpdater
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {
    @Binds
    @Singleton
    abstract fun bindReminderNotifier(impl: NotificationHelper): ReminderNotifier

    @Binds
    @Singleton
    abstract fun bindWidgetUpdater(impl: KokiWidgetUpdater): WidgetUpdater

    companion object {
        @Provides
        @Singleton
        @JvmStatic
        fun provideKokiStateController(): KokiStateController = KokiStateController()
    }
}
