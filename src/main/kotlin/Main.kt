package gay.tinya

import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.util.Properties
import kotlin.io.path.Path
import kotlin.io.path.copyTo
import kotlin.io.path.createParentDirectories
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.nameWithoutExtension
import kotlin.io.path.readText
import kotlin.io.readText

var templates: Map<String, String> = mapOf()
var subpages: List<Path> = listOf()

fun main() {
    val templateFiles = Paths.get("wwroot/templates").listDirectoryEntries()
    subpages = Paths.get("wwroot/subpages").listDirectoryEntries()
    subpages = subpages.reversed()
    templates = templateFiles.associate {
        val key = it.nameWithoutExtension
        val value = it.readText()
        key to value
    }
    for(page in subpages){
        val pageBody = parseSubpge(page.toAbsolutePath().toString())
        val pageFile = File("output/${page.nameWithoutExtension}.html")
        pageFile.writeText(pageBody)
    }
    copyDirectory(Paths.get("wwroot/copy"), Paths.get("output"))
}

fun parseSubpge(path: String): String{
    val file = File(path)

    val body = file.readText()
    val split: List<String> = Regex("(?m)^\\$").split(body).drop(1)
    val propertyText = split.map{
        it.removePrefix(" ").trim()
    }
    val properties: Map<String, String> = propertyText.associate {
        var (key, value) = it.split(":", limit = 2)
        key = key.trim()
        value = value.trim()
        key to value
    }
    if(properties.containsKey("folder")){
        println(properties["folder"])
        val folder = Paths.get("wwroot/${properties["folder"]}").listDirectoryEntries()
        return applyTemplateWithFolder(properties, folder)
    }
    return applyTemplate(properties)
}

fun applyTemplate(properties: Map<String, String>): String{
    var template = templates[properties["template"]]
    //println("${properties["template"]}: $template")
    for(property in properties){
        template = template?.replace("{${property.key}}", property.value)
    }
    var subpageBody = ""
    for(subpage in subpages){
        subpageBody += "<a href=\"/${subpage.nameWithoutExtension}.html\">${getProperty(
            subpage.toFile(), "name")}</a>"
    }
    template = template?.replace("{subpages}", subpageBody)
    return template ?: ""
}

fun applyTemplateWithFolder(properties: Map<String, String>, folder: List<Path>): String{
    var template = applyTemplate(properties)

    val regex = "\\{file\\.(.+?)\\}".toRegex()
    val matches = regex.findAll(properties["folderTemplate"] ?: "")
    var fileProperties = mutableListOf<String>()
    for(match in matches){
        val propertyName = match.groupValues[1]
        fileProperties += propertyName
    }
    var folderContent = ""

    for(file in folder){
        val fileName = file.nameWithoutExtension
        val content = parseSubpge(file.toAbsolutePath().toString())
        val newFile = File("output/${properties["folder"]}/$fileName.html")
        newFile.parentFile.mkdirs()
        newFile.writeText(content)
        var result = properties["folderTemplate"]?.replace("{file}", fileName)
        for(property in fileProperties){
            result = result?.replace("{file.$property}", getProperty(file.toFile(), property))
        }
        folderContent += result
    }

    template = template.replace("{folderContent}", folderContent)

    return template ?: ""
}

fun copyDirectory(sourceDir: Path, targetDir: Path) {
    Files.walk(sourceDir).forEach { sourcePath ->
        val targetPath = targetDir.resolve(sourceDir.relativize(sourcePath))
        if (Files.isDirectory(sourcePath)) {
            if (!Files.exists(targetPath)) {
                Files.createDirectories(targetPath)
            }
        } else {
            Files.copy(
                sourcePath,
                targetPath,
                StandardCopyOption.REPLACE_EXISTING
            )
        }
    }
}

fun getProperty(file: File, property: String): String{
    val body = file.readText()
    val split: List<String> = Regex("(?m)^\\$").split(body).drop(1)
    val propertyText = split.map{
        it.removePrefix(" ").trim()
    }
    val properties: Map<String, String> = propertyText.associate {
        var (key, value) = it.split(":", limit = 2)
        key = key.trim()
        value = value.trim()
        key to value
    }
    return properties[property] ?: ""
}