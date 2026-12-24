import com.android.apksig.*;
import java.io.*; import java.nio.file.*; import java.security.*; import java.security.cert.X509Certificate; import java.util.*;
/** Signs and aligns the APK, then verifies the result. */
public class Sign {
    public static void main(String[] a) throws Exception {
        char[] pw = Files.readString(Path.of(a[3])).trim().toCharArray(); KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream in = new FileInputStream(a[2])) { ks.load(in, pw); }
        ApkSigner.SignerConfig c = new ApkSigner.SignerConfig.Builder("cat", (PrivateKey) ks.getKey("cat", pw), List.of((X509Certificate) ks.getCertificate("cat"))).build();
        new ApkSigner.Builder(List.of(c)).setInputApk(new File(a[0])).setOutputApk(new File(a[1])).setMinSdkVersion(26).setV1SigningEnabled(false).setV2SigningEnabled(true).setV3SigningEnabled(true).setAlignFileSize(true).build().sign();
        ApkVerifier.Result r = new ApkVerifier.Builder(new File(a[1])).setMinCheckedPlatformVersion(26).build().verify();
        System.out.println("signature valid: " + r.isVerified() + "  v2=" + r.isVerifiedUsingV2Scheme() + " v3=" + r.isVerifiedUsingV3Scheme());
        if (!r.isVerified()) System.exit(1);
    }
}
