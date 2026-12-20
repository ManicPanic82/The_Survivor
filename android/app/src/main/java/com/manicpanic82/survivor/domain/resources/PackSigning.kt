package com.manicpanic82.survivor.domain.resources

import java.nio.charset.StandardCharsets

/**
 * Canonical byte string that a pack signature covers (format `survivor-pack-manifest/v1`).
 *
 * Only the fields that change what the user is served are bound: pack identity
 * ([PackManifest.id], [PackManifest.version], [PackManifest.type]), the content digest
 * ([PackManifest.sha256]), [PackManifest.region], [PackManifest.minAppVersion] and
 * [PackManifest.sizeBytes]. Descriptive metadata ([PackManifest.source],
 * [PackManifest.licence], [PackManifest.dependencies]) is deliberately excluded.
 *
 * Encoding (fixed order, LF separators, no CR):
 * ```
 * survivor-pack-manifest/v1\n
 * id:<utf8-byte-length>:<value>\n
 * version:<utf8-byte-length>:<value>\n
 * type:<utf8-byte-length>:<value>\n
 * sha256:<utf8-byte-length>:<value>\n
 * region:<utf8-byte-length>:<value>\n
 * minAppVersion:<utf8-byte-length>:<value>\n
 * sizeBytes:<utf8-byte-length>:<value>\n
 * ```
 *
 * Every value is length-prefixed with its UTF-8 byte count, so no value (even one containing
 * `:` or a newline) can shift a field boundary. A `null` region is encoded as the marker
 * `region:-1:` (an empty region is `region:0:`). `sha256` is lower-cased and `null` is `-1:`.
 *
 * The format is frozen at v1: any change to fields, order or encoding is a new header version
 * and requires re-signing every distributed pack. The Java signing tool
 * (`tools/pack-signing/PackSigning.java`) implements the same format; the bundled-sample
 * signature test is the cross-implementation check.
 */
object PackSigning {
    const val CANONICAL_HEADER = "survivor-pack-manifest/v1"

    fun canonicalString(manifest: PackManifest): String = buildString {
        append(CANONICAL_HEADER).append('\n')
        field("id", manifest.id)
        field("version", manifest.version)
        field("type", manifest.type.name)
        field("sha256", manifest.sha256?.lowercase())
        field("region", manifest.region)
        field("minAppVersion", manifest.minAppVersion)
        field("sizeBytes", manifest.sizeBytes.toString())
    }

    fun canonicalBytes(manifest: PackManifest): ByteArray =
        canonicalString(manifest).toByteArray(StandardCharsets.UTF_8)

    private fun StringBuilder.field(name: String, value: String?) {
        if (value == null) {
            append(name).append(":-1:\n")
            return
        }
        val byteLength = value.toByteArray(StandardCharsets.UTF_8).size
        append(name).append(':').append(byteLength).append(':').append(value).append('\n')
    }
}
