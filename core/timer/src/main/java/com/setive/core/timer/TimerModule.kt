package com.setive.core.timer

import com.setive.core.domain.timer.TimerController
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface TimerModule {
    @Binds
    fun controller(engine: TimerEngine): TimerController
}
