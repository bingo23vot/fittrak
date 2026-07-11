package com.healthcon.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Reserved for future app-wide bindings. SeedLoader is constructor-injected and does not need a
 * @Provides entry.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule
