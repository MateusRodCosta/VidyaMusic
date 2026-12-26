package com.mateusrodcosta.apps.vidyamusic.data.exception

class OmniFetchException(
    val componentName: String,
    override val cause: Throwable?
) : Exception("Failed to fetch component roster '$componentName': ${cause?.message}", cause)
