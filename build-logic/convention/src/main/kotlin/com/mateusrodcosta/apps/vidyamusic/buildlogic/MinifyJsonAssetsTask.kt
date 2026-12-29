package com.mateusrodcosta.apps.vidyamusic.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File

@CacheableTask
abstract class MinifyJsonAssetsTask : DefaultTask() {

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val inputDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun minify() {
        val inRoot = inputDir.get().asFile
        val outRoot = outputDir.get().asFile

        if (outRoot.exists()) {
            outRoot.deleteRecursively()
        }
        outRoot.mkdirs()

        if (!inRoot.exists()) return

        inRoot.walkTopDown()
            .filter(File::isFile)
            .forEach { source ->
                val relativePath = source.relativeTo(inRoot).path
                val target = outRoot.resolve(relativePath)
                target.parentFile?.mkdirs()

                if (source.extension.equals("json", ignoreCase = true)) {
                    target.writeText(minifyJson(source.readText(Charsets.UTF_8)), Charsets.UTF_8)
                } else {
                    source.copyTo(target, overwrite = true)
                }
            }
    }

    private fun minifyJson(input: String): String {
        val out = StringBuilder(input.length)
        var inString = false
        var escaped = false

        for (ch in input) {
            if (inString) {
                out.append(ch)
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when {
                    ch == '"' -> {
                        inString = true
                        out.append(ch)
                    }
                    !ch.isWhitespace() -> out.append(ch)
                }
            }
        }
        return out.toString()
    }
}
