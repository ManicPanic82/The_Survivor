import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Gradle-free pack-signing utility for The Survivor (JDK 17+, no dependencies).
 *
 * <p>This is the reference implementation of the canonical manifest form
 * {@code survivor-pack-manifest/v1} used by the Android app
 * ({@code PackSigning.kt}). If the canonical form ever changes, update both and bump the header.
 *
 * <p>Usage:
 * <pre>
 *   java tools/pack-signing/PackSigning.java keygen [--out DIR] [--force]
 *   java tools/pack-signing/PackSigning.java digest --file PATH
 *   java tools/pack-signing/PackSigning.java canonical --id ID --version V --type KNOWLEDGE \
 *        --sha256 HEX [--region UK] --min-app-version 0.1.0 --size-bytes N
 *   java tools/pack-signing/PackSigning.java sign [...manifest args...] [--key FILE] [--canonical-out FILE]
 *   java tools/pack-signing/PackSigning.java verify [...manifest args...] --public-key KEY_OR_PEM_FILE \
 *        --signature BASE64 [--canonical-file FILE]
 * </pre>
 *
 * <p>The private key defaults to {@code ~/.survivor-pack-signing/pack-signing-private.pem},
 * outside the repository. Never commit it; back it up securely (see docs/PACK_SIGNING.md).
 */
public final class PackSigning {

    static final String HEADER = "survivor-pack-manifest/v1";
    static final String ALGORITHM = "SHA256withECDSA";
    static final String KEY_ALGORITHM = "EC";
    static final String DEFAULT_DIR = ".survivor-pack-signing";
    static final String PRIVATE_PEM = "pack-signing-private.pem";
    static final String PUBLIC_PEM = "pack-signing-public.pem";

    public static void main(String[] args) {
        try {
            if (args.length == 0) {
                usage();
                System.exit(2);
            }
            String command = args[0];
            Map<String, String> opts = parseOptions(args, 1);
            switch (command) {
                case "keygen" -> keygen(opts);
                case "digest" -> digest(opts);
                case "canonical" -> System.out.print(canonicalFrom(opts));
                case "sign" -> sign(opts);
                case "verify" -> verify(opts);
                case "help", "--help", "-h" -> usage();
                default -> {
                    System.err.println("Unknown command: " + command);
                    usage();
                    System.exit(2);
                }
            }
        } catch (Exception e) {
            System.err.println("error: " + e.getMessage());
            System.exit(1);
        }
    }

    static void usage() {
        System.out.println("""
            Pack signing utility (ECDSA P-256 / SHA256withECDSA)

            Commands:
              keygen    [--out DIR] [--force]        Generate a P-256 key pair (private key outside the repo)
              digest    --file PATH                  Print the lower-case SHA-256 of a file
              canonical <manifest args>              Print the canonical v1 manifest string
              sign      <manifest args> [--key F]    Sign the canonical manifest, print Base64 DER signature
                        [--canonical-out F]
              verify    <manifest args> --public-key KEY_OR_PEM --signature B64
                        [--canonical-file F]         Verify a signature

            Manifest args (fixed order in the canonical form):
              --id ID --version V --type KNOWLEDGE --sha256 HEX [--region UK]
              --min-app-version 0.1.0 --size-bytes N

            Omit --region for a region-less pack. Private key default:
              %s
            """.formatted(defaultPrivateKey()));
    }

    // ---------------------------------------------------------------- commands

    static void keygen(Map<String, String> opts) throws Exception {
        Path dir = opts.containsKey("out") ? Paths.get(opts.get("out")) : defaultDir();
        boolean force = opts.containsKey("force");
        Path privatePath = dir.resolve(PRIVATE_PEM);
        Path publicPath = dir.resolve(PUBLIC_PEM);
        if (Files.exists(privatePath) && !force) {
            throw new IOException("Refusing to overwrite existing private key " + privatePath.toAbsolutePath()
                + " (pass --force to replace, after backing up the old key)");
        }
        KeyPairGenerator generator = KeyPairGenerator.getInstance(KEY_ALGORITHM);
        generator.initialize(new ECGenParameterSpec("secp256r1"), new SecureRandom());
        KeyPair pair = generator.generateKeyPair();
        Files.createDirectories(dir);
        Files.writeString(privatePath, pem("PRIVATE KEY", pair.getPrivate().getEncoded()), StandardCharsets.US_ASCII);
        restrictPermissions(privatePath);
        Files.writeString(publicPath, pem("PUBLIC KEY", pair.getPublic().getEncoded()), StandardCharsets.US_ASCII);

        String publicBase64 = Base64.getEncoder().encodeToString(pair.getPublic().getEncoded());
        System.out.println("Generated ECDSA P-256 key pair.");
        System.out.println("Private key (NEVER commit; back it up): " + privatePath.toAbsolutePath());
        System.out.println("Public key PEM:                        " + publicPath.toAbsolutePath());
        System.out.println();
        System.out.println("Embed in TrustedPackKeys.PACK_SIGNING_PUBLIC_KEY_BASE64:");
        System.out.println(publicBase64);
    }

    static void digest(Map<String, String> opts) throws Exception {
        Path file = requirePath(opts, "file");
        MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        byte[] hash = sha256.digest(Files.readAllBytes(file));
        System.out.println(hex(hash));
    }

    static void sign(Map<String, String> opts) throws Exception {
        String canonical = canonicalFrom(opts);
        Path keyPath = opts.containsKey("key") ? Paths.get(opts.get("key")) : defaultPrivateKey();
        PrivateKey key = KeyFactory.getInstance(KEY_ALGORITHM)
            .generatePrivate(new PKCS8EncodedKeySpec(readPem(keyPath)));
        Signature signer = Signature.getInstance(ALGORITHM);
        signer.initSign(key);
        signer.update(canonical.getBytes(StandardCharsets.UTF_8));
        String signature = Base64.getEncoder().encodeToString(signer.sign());
        if (opts.containsKey("canonical-out")) {
            Files.writeString(Paths.get(opts.get("canonical-out")), canonical, StandardCharsets.UTF_8);
        }
        System.out.println(signature);
    }

    static void verify(Map<String, String> opts) throws Exception {
        String canonical = opts.containsKey("canonical-file")
            ? Files.readString(Paths.get(opts.get("canonical-file")), StandardCharsets.UTF_8)
            : canonicalFrom(opts);
        PublicKey key = loadPublicKey(require(opts, "public-key"));
        byte[] signature = Base64.getDecoder().decode(require(opts, "signature").trim());
        Signature verifier = Signature.getInstance(ALGORITHM);
        verifier.initVerify(key);
        verifier.update(canonical.getBytes(StandardCharsets.UTF_8));
        System.out.println(verifier.verify(signature) ? "VERIFIED" : "INVALID");
    }

    // ---------------------------------------------------------------- canonical form

    static String canonicalFrom(Map<String, String> opts) {
        String region = opts.containsKey("region") ? opts.get("region") : null;
        return canonical(
            require(opts, "id"),
            require(opts, "version"),
            require(opts, "type"),
            require(opts, "sha256"),
            region,
            require(opts, "min-app-version"),
            Long.parseLong(require(opts, "size-bytes")));
    }

    /** Must stay byte-identical to PackSigning.canonicalString in the Android app. */
    static String canonical(String id, String version, String type, String sha256,
                            String region, String minAppVersion, long sizeBytes) {
        StringBuilder sb = new StringBuilder();
        sb.append(HEADER).append('\n');
        field(sb, "id", id);
        field(sb, "version", version);
        field(sb, "type", type == null ? null : type.toUpperCase(Locale.ROOT));
        field(sb, "sha256", sha256 == null ? null : sha256.toLowerCase(Locale.ROOT));
        field(sb, "region", region);
        field(sb, "minAppVersion", minAppVersion);
        field(sb, "sizeBytes", Long.toString(sizeBytes));
        return sb.toString();
    }

    static void field(StringBuilder sb, String name, String value) {
        if (value == null) {
            sb.append(name).append(":-1:\n");
            return;
        }
        int byteLength = value.getBytes(StandardCharsets.UTF_8).length;
        sb.append(name).append(':').append(byteLength).append(':').append(value).append('\n');
    }

    // ---------------------------------------------------------------- helpers

    static Map<String, String> parseOptions(String[] args, int from) {
        Map<String, String> opts = new LinkedHashMap<>();
        for (int i = from; i < args.length; i++) {
            String arg = args[i];
            if (!arg.startsWith("--")) {
                throw new IllegalArgumentException("Expected --option, got: " + arg);
            }
            String name = arg.substring(2);
            if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                opts.put(name, args[++i]);
            } else {
                opts.put(name, ""); // flag
            }
        }
        return opts;
    }

    static String require(Map<String, String> opts, String name) {
        String value = opts.get(name);
        if (value == null || value.isEmpty()) {
            throw new IllegalArgumentException("Missing required option --" + name);
        }
        return value;
    }

    static Path requirePath(Map<String, String> opts, String name) {
        return Paths.get(require(opts, name));
    }

    static Path defaultDir() {
        return Paths.get(System.getProperty("user.home"), DEFAULT_DIR);
    }

    static Path defaultPrivateKey() {
        return defaultDir().resolve(PRIVATE_PEM);
    }

    static PublicKey loadPublicKey(String value) throws GeneralSecurityException {
        byte[] encoded;
        Path possibleFile = null;
        try {
            possibleFile = Paths.get(value);
        } catch (java.nio.file.InvalidPathException ignored) {
            // Not a path: treat as Base64 below.
        }
        if (possibleFile != null && Files.isRegularFile(possibleFile)) {
            try {
                encoded = readPem(possibleFile);
            } catch (IOException e) {
                throw new GeneralSecurityException("Cannot read public key file: " + e.getMessage());
            }
        } else {
            encoded = Base64.getDecoder().decode(value.trim());
        }
        return KeyFactory.getInstance(KEY_ALGORITHM).generatePublic(new X509EncodedKeySpec(encoded));
    }

    static byte[] readPem(Path path) throws IOException {
        String text = Files.readString(path, StandardCharsets.US_ASCII);
        String base64 = text
            .replaceAll("-----BEGIN [A-Z ]+-----", "")
            .replaceAll("-----END [A-Z ]+-----", "")
            .replaceAll("\\s", "");
        return Base64.getDecoder().decode(base64);
    }

    static String pem(String label, byte[] der) {
        String body = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(der);
        return "-----BEGIN " + label + "-----\n" + body + "\n-----END " + label + "-----\n";
    }

    static void restrictPermissions(Path path) {
        try {
            Files.setPosixFilePermissions(path,
                java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
        } catch (UnsupportedOperationException | IOException ignored) {
            // Windows: the file lives in the user profile; ACL inheritance applies.
        }
    }

    static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
