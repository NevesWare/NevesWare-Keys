import com.android.apksig.ApkSigner;
import java.io.File;
import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.Collections;

public class Sign {
    public static void main(String[] a) throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        char[] pw = a[2].toCharArray();
        ks.load(new FileInputStream(a[3]), pw);
        PrivateKey k = (PrivateKey) ks.getKey("bilhao", pw);
        X509Certificate c = (X509Certificate) ks.getCertificate("bilhao");
        ApkSigner.SignerConfig sc = new ApkSigner.SignerConfig.Builder("BILHAO", k, Collections.singletonList(c)).build();
        new ApkSigner.Builder(Collections.singletonList(sc))
            .setInputApk(new File(a[0])).setOutputApk(new File(a[1]))
            .setMinSdkVersion(24).setV1SigningEnabled(false).setV2SigningEnabled(true)
            .build().sign();
        System.out.println("assinado");
    }
}
