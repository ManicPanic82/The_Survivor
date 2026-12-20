package com.manicpanic82.survivor.domain.resources

/**
 * The bundled SAMPLE knowledge pack: the asset shipped in the APK plus its signed manifest.
 *
 * The manifest is the authoritative description of the asset. [PackManifest.sha256] and
 * [PackManifest.sizeBytes] are checked against the asset before installation, and
 * [PackManifest.signature] is verified against [TrustedPackKeys] by the installer, so the
 * bundled pack installs as [SignatureStatus.VERIFIED] while remaining SAMPLE (unreviewed)
 * content. If the asset changes, re-sign with `tools/pack-signing/PackSigning.java` and
 * update this manifest (`BundledPackTest` fails on drift).
 */
object BundledPack {
    const val SAMPLE_PACK_ID = "sample-knowledge"
    const val SAMPLE_PACK_VERSION = "0.1.0-sample"
    const val SAMPLE_PACK_ASSET = "sample-knowledge.txt"
    const val SAMPLE_PACK_SHA256 = "b2fff229ef56e12139b9e5bb53dde02822d4674bca99ca6ac9bd345bfdecc85c"
    const val SAMPLE_PACK_SIZE_BYTES = 1322L
    const val SAMPLE_PACK_SIGNATURE =
        "MEUCID/NxBz6R4DKZLM3ItjFnyM+HF+PnHcint6P+FJxdJITAiEAhSKKVDQHpmEoa4mFzZa0zd0govvxk9Wak8tQB/bX6pc="

    val SAMPLE_PACK_MANIFEST = PackManifest(
        id = SAMPLE_PACK_ID,
        version = SAMPLE_PACK_VERSION,
        type = PackType.KNOWLEDGE,
        region = "UK",
        minAppVersion = "0.1.0",
        sizeBytes = SAMPLE_PACK_SIZE_BYTES,
        source = "bundled-asset:$SAMPLE_PACK_ASSET",
        licence = "SAMPLE — unreviewed, project-authored placeholder",
        sha256 = SAMPLE_PACK_SHA256,
        requiredStorageBytes = SAMPLE_PACK_SIZE_BYTES,
        signature = SAMPLE_PACK_SIGNATURE,
    )
}
