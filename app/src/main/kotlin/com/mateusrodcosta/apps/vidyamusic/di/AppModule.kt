package com.mateusrodcosta.apps.vidyamusic.di

import com.mateusrodcosta.apps.vidyamusic.data.di.DataModule
import com.mateusrodcosta.apps.vidyamusic.domain.di.DomainModule
import com.mateusrodcosta.apps.vidyamusic.features.playlist.di.PlaylistModule
import com.mateusrodcosta.apps.vidyamusic.features.settings.di.SettingsModule
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

@Module(includes = [DomainModule::class, DataModule::class, SettingsModule::class, PlaylistModule::class])
@ComponentScan("com.mateusrodcosta.apps.vidyamusic")
@Configuration
class AppModule
