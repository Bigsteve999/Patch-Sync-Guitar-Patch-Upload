import com.android.apksig.*; import java.io.*; import java.security.*; import java.security.cert.X509Certificate; import java.util.*;
public class Sign { public static void main(String[] a) throws Exception {
  KeyStore k = KeyStore.getInstance("PKCS12"); char[] pw = a[3].toCharArray(); try (InputStream i = new FileInputStream(a[2])) { k.load(i, pw); }
  ApkSigner.SignerConfig c = new ApkSigner.SignerConfig.Builder("beambank", (PrivateKey) k.getKey("beambank", pw), List.of((X509Certificate) k.getCertificate("beambank"))).build();
  new ApkSigner.Builder(List.of(c)).setInputApk(new File(a[0])).setOutputApk(new File(a[1])).setMinSdkVersion(31).build().sign();
  ApkVerifier.Result r = new ApkVerifier.Builder(new File(a[1])).build().verify(); System.out.println("signature ok: " + r.isVerified() + " " + r.getErrors()); } }
