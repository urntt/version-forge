import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.net.URI
import java.security.MessageDigest
import java.util.zip.Inflater

// Writes assets/version/newer_assets/files.json: where the sounds, textures, and languages that features.json names can be read or
// downloaded from, and what their contents have to be. The mod never contains the files themselves.

val versionManifest = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
val objects = "https://resources.download.minecraft.net"

fun fetch(url: String): ByteArray = URI(url).toURL().openStream().use { it.readBytes() }

@Suppress("UNCHECKED_CAST")
fun json(bytes: ByteArray): Map<String, Any> = JsonSlurper().parse(bytes) as Map<String, Any>

@Suppress("UNCHECKED_CAST")
fun Map<String, Any>.obj(key: String): Map<String, Any> = getValue(key) as Map<String, Any>

fun sha1(bytes: ByteArray): String = MessageDigest.getInstance("SHA-1").digest(bytes).joinToString("") { "%02x".format(it) }

/** Where the compressed bytes of an entry are in a jar. */
class Entry(val offset: Int, val compressed: Int, val size: Int)

class Jar(private val bytes: ByteArray) {
    private fun u16(at: Int) = (bytes[at].toInt() and 0xFF) or ((bytes[at + 1].toInt() and 0xFF) shl 8)
    private fun i32(at: Int) = u16(at) or (u16(at + 2) shl 16)

    /** The deflated entries by name, from the jar's central directory. */
    val entries: Map<String, Entry> = buildMap {
        var end = bytes.size - 22
        while (i32(end) != 0x06054b50) end--
        var at = i32(end + 16)
        repeat(u16(end + 10)) {
            check(i32(at) == 0x02014b50) { "Not an entry of the central directory" }
            val nameLength = u16(at + 28)
            if (u16(at + 10) == 8) {
                val header = i32(at + 42)
                val data = header + 30 + u16(header + 26) + u16(header + 28)
                put(String(bytes, at + 46, nameLength), Entry(data, i32(at + 20), i32(at + 24)))
            }
            at += 46 + nameLength + u16(at + 30) + u16(at + 32)
        }
    }

    fun read(entry: Entry): ByteArray {
        val inflater = Inflater(true)
        inflater.setInput(bytes, entry.offset, entry.compressed)
        return ByteArray(entry.size).also { check(inflater.inflate(it) == it.size) { "Unexpected size of an entry" } }
    }
}

tasks.register("updateNewerAssets") {
    description = "Looks up the newer sounds and textures that the mod uses. Usage: -PnewerMinecraft=<version>."
    val folder = layout.projectDirectory.dir("src/main/resources/assets/version/newer_assets")
    val version = providers.gradleProperty("newerMinecraft")
    notCompatibleWithConfigurationCache("It downloads and writes files.")
    doLast {
        val release = version.get()
        @Suppress("UNCHECKED_CAST")
        val versions = json(fetch(versionManifest)).getValue("versions") as List<Map<String, Any>>
        val details = json(fetch(versions.single { it["id"] == release }.getValue("url") as String))
        val client = details.obj("downloads").obj("client")
        val index = json(fetch(details.obj("assetIndex").getValue("url") as String)).obj("objects")
        fun indexed(path: String): Map<String, Any> = index.obj("minecraft/$path")
        val soundsFile = indexed("sounds.json").getValue("hash") as String
        val allSounds = json(fetch("$objects/${soundsFile.take(2)}/$soundsFile"))
        val jar = Jar(fetch(client.getValue("url") as String))

        val events = sortedMapOf<String, Any>()
        val files = sortedMapOf<String, Any>()
        // What the mod gets only when it needs it: songs and languages.
        val songs = sortedMapOf<String, Any>()
        val later = sortedMapOf<String, Any>()
        fun entry(path: String): Map<String, Any> {
            val entry = jar.entries.getValue("assets/minecraft/$path")
            return linkedMapOf("sha1" to sha1(jar.read(entry)), "size" to entry.size, "offset" to entry.offset,
                "compressed" to entry.compressed)
        }
        /** Lists the files that a sound event chooses from. */
        fun addSounds(event: String, events: MutableMap<String, Any>, files: MutableMap<String, Any>) {
            val sounds = allSounds.obj(event).getValue("sounds") as List<Any>
            events[event] = sounds
            for (sound in sounds) {
                if (sound is Map<*, *> && sound["type"] == "event") {
                    check(sound["name"] in events) { "$event needs ${sound["name"]} listed before it" }
                    continue
                }
                val name = if (sound is Map<*, *>) sound["name"] as String else sound as String
                val file = indexed("sounds/$name.ogg")
                files["sounds/$name.ogg"] = linkedMapOf("sha1" to file["hash"], "size" to file["size"])
            }
        }
        @Suppress("UNCHECKED_CAST")
        for (needed in json(folder.file("features.json").asFile.readBytes()).values as Collection<Map<String, Any>>) {
            for (event in needed["sounds"] as List<String>? ?: emptyList()) {
                addSounds(event, events, files)
            }
            for (event in needed["music"] as List<String>? ?: emptyList()) {
                addSounds(event, songs, later)
            }
            for (language in needed["languages"] as List<String>? ?: emptyList()) {
                val path = "lang/$language.json"
                // The jar has American English, and the asset index the others.
                later[path] = if (language == "en_us") entry(path) else
                    indexed(path).let { linkedMapOf("sha1" to it["hash"], "size" to it["size"]) }
            }
            val replacements = needed["replaces"] as Map<String, String>? ?: emptyMap()
            for (texture in (needed["textures"] as List<String>? ?: emptyList()) + replacements.values) {
                files["textures/$texture.png"] = entry("textures/$texture.png")
            }
        }
        val result = linkedMapOf("minecraft" to release, "client" to client.getValue("url"), "objects" to objects,
            "sounds" to events, "files" to files,
            "songs" to songs, "later" to later)
        folder.file("files.json").asFile.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(result)).replace("    ", "\t") + "\n")
        for ((name, some) in mapOf("files" to files, "files that come later" to later)) {
            logger.lifecycle("{} {} of Minecraft {}, {} bytes", some.size, name, release, some.values.sumOf { (it as Map<*, *>)["size"] as Int })
        }
    }
}
