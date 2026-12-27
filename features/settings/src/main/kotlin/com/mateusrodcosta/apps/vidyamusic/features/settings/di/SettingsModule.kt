package com.mateusrodcosta.apps.vidyamusic.features.settings.di

import com.mateusrodcosta.apps.vidyamusic.domain.di.DomainModule
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module

@Module(includes = [DomainModule::class])
@ComponentScan("com.mateusrodcosta.apps.vidyamusic.features.settings")
@Configuration
class SettingsModule