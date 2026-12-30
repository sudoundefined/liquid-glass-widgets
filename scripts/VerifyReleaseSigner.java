import java.io.InputStream;
import java.io.OutputStream;
import java.io.File;
import java.nio.file.Path;
import java.security.CodeSigner;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.cert.X509Certificate;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.jar.JarFile;
import javax.naming.ldap.LdapName;

/** Fail-closed production signer checks. Run with JDK 17+ source-file launcher.
 * No passwords are passed as command-line arguments or logged. */
class VerifyReleaseSigner {
    private static final String HISTORICAL_QA =
        "589a65cbed4d114b5405959e67568dace73630b6054b3d5ce5f9a8ab02e5a7dc";
    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing " + name);
        return value;
    }
    private static String fingerprint(String name) {
        String value = required(name).trim().replace(":", "").toLowerCase(Locale.ROOT);
        if (!value.matches("[0-9a-f]{64}")) throw new IllegalArgumentException("Invalid " + name);
        return value;
    }
    private static void checkCertificate(X509Certificate cert) throws Exception {
        String release = fingerprint("RELEASE_CERT_SHA256");
        String qa = fingerprint("QA_CERT_SHA256");
        String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(cert.getEncoded()));
        if (release.equals(qa) || release.equals(HISTORICAL_QA) ||
            actual.equals(qa) || actual.equals(HISTORICAL_QA))
            throw new SecurityException("QA certificate cannot sign production artifacts");
        if (!actual.equals(release)) throw new SecurityException("Production upload certificate pin mismatch");
        for (var rdn : new LdapName(cert.getSubjectX500Principal().getName()).getRdns()) {
            if (rdn.getType().equalsIgnoreCase("CN") &&
                rdn.getValue().toString().equalsIgnoreCase("Android Debug"))
                throw new SecurityException("Debug certificate cannot sign production artifacts");
        }
        cert.checkValidity();
    }
    private static void checkKeystore() throws Exception {
        var store = KeyStore.getInstance(new File(required("RELEASE_STORE_FILE")),
            required("RELEASE_STORE_PASSWORD").toCharArray());
        String alias = required("RELEASE_KEY_ALIAS");
        if (!store.isKeyEntry(alias)) throw new SecurityException("Release alias is not a key entry");
        // Validate the actual private key password as well, without exporting the key.
        if (!(store.getKey(alias, required("RELEASE_KEY_PASSWORD").toCharArray()) instanceof java.security.PrivateKey))
            throw new SecurityException("Release alias is not a private key");
        checkCertificate((X509Certificate)store.getCertificate(alias));
    }
    private static boolean signatureMetadata(String name) {
        String upper = name.toUpperCase(Locale.ROOT);
        return upper.equals("META-INF/MANIFEST.MF") ||
            upper.matches("META-INF/[^/]+\\.(SF|RSA|DSA|EC)") ||
            upper.matches("META-INF/SIG-[^/]+");
    }
    private static void checkBundle(Path path) throws Exception {
        Set<String> names = new HashSet<>();
        int signed = 0;
        try (var jar = new JarFile(path.toFile(), true)) {
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                String name = entry.getName();
                if (!names.add(name)) throw new SecurityException("Duplicate archive entry");
                if (entry.isDirectory() || signatureMetadata(name)) continue;
                // JarFile authenticates each entry only after the whole stream is read.
                try (InputStream in = jar.getInputStream(entry)) { in.transferTo(OutputStream.nullOutputStream()); }
                CodeSigner[] signers = entry.getCodeSigners();
                if (signers == null || signers.length != 1)
                    throw new SecurityException("Unsigned or multiply signed bundle payload entry");
                var certs = signers[0].getSignerCertPath().getCertificates();
                if (certs.isEmpty() || !(certs.get(0) instanceof X509Certificate))
                    throw new SecurityException("Missing bundle signer certificate");
                checkCertificate((X509Certificate)certs.get(0));
                signed++;
            }
        }
        if (signed == 0 || !names.contains("base/manifest/AndroidManifest.xml") ||
            !names.contains("base/dex/classes.dex") || !names.contains("BundleConfig.pb"))
            throw new SecurityException("Incomplete app bundle payload");
        System.out.println("PRODUCTION_BUNDLE_SIGNER=PASS (" + signed + " signed payload entries)");
    }
    public static void main(String[] args) {
        try {
            if (args.length == 1 && args[0].equals("keystore")) {
                checkKeystore();
                System.out.println("PRODUCTION_KEYSTORE=PASS (independently pinned, not QA/debug)");
            } else if (args.length == 2 && args[0].equals("bundle")) {
                checkBundle(Path.of(args[1]));
            } else throw new IllegalArgumentException("Usage: keystore | bundle <aab>");
        } catch (Exception e) {
            // Some provider exceptions may include filesystem paths. Do not echo them.
            if (e instanceof IllegalArgumentException || e instanceof SecurityException)
                System.err.println("Production verification failed: " + e.getMessage());
            else System.err.println("Production verification failed: " + e.getClass().getSimpleName());
            System.exit(1);
        }
    }
}
