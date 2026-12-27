package com.mateusrodcosta.apps.vidyamusic.data.source

internal interface AssetFileReader {
    fun readJsonFile(fileName: String): String
}