package com.yandex.practicum.middle_homework_5.gradle_plugins

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.tasks.TaskAction
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

abstract class FindUntranslatedStringsTask : DefaultTask() {

    @TaskAction
    fun findUntranslatedStrings() {
        val resDir = File(project.projectDir, "src/main/res")
        val strings = File(resDir, "values/strings.xml")
        if (!strings.exists()) return

        val stringsFromXml = DocumentBuilderFactory
            .newInstance()
            .newDocumentBuilder()
            .parse(strings)
            .getElementsByTagName("string")

        val defaultKeys = (0 until stringsFromXml.length).map { i ->
            val node = stringsFromXml.item(i)
            node.attributes?.getNamedItem("name")?.nodeValue ?: ""
        }

        val valuesDirs = resDir.listFiles()
            ?.filter { it.isDirectory && it.name.startsWith("values-") }
            ?: return

        val missingStrings = linkedMapOf<String, List<String>>()

        for (dir in valuesDirs) {
            val localeFile = File(dir, "strings.xml")
            if (!localeFile.exists()) {
                missingStrings[dir.name] = defaultKeys
                continue
            }

            val localeNodes = DocumentBuilderFactory
                .newInstance()
                .newDocumentBuilder()
                .parse(localeFile)
                .getElementsByTagName("string")

            val localeKeys = (0 until localeNodes.length).map { i ->
                val node = localeNodes.item(i)
                node.attributes?.getNamedItem("name")?.nodeValue ?: ""
            }

            val diff = defaultKeys.filterNot { it in localeKeys }
            if (diff.isNotEmpty()) {
                missingStrings[dir.name] = diff
            }
        }

        if (missingStrings.isNotEmpty()) {
            val stringBuilderErrorText = StringBuilder("Missing translations").append(System.lineSeparator())
            missingStrings.forEach { missing ->
                stringBuilderErrorText
                    .append("=== ${missing.key} ===")
                    .append(System.lineSeparator())
                    .append(missing.value.joinToString(separator = System.lineSeparator()))
                    .append(System.lineSeparator())
            }
            throw GradleException(stringBuilderErrorText.toString())
        }
    }
}