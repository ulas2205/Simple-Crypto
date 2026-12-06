package com.prt.simplecrypto;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.EOFException;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.CipherInputStream;
import javax.crypto.CipherOutputStream;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * AES-256-GCM dosya şifreleme + PBKDF2-HMAC-SHA256 anahtar türetme.
 * Her dosyada rastgele 12 baytlık nonce kullanılır; GCM etiketi
 * şifreli verinin sonuna eklenir (bütünlük denetimi).
 */
public class Crypto {

    private static final int TUR = 600000;
    private static final int IV_BOYUT = 12;
    private static final byte[] BASLIK = new byte[]{'S', 'C', 'R', 'P', '2'};
    private static volatile SecretKey anahtar;

    private Crypto() {
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences("guvenlik", Context.MODE_PRIVATE);
    }

    public static boolean parolaVarMi(Context ctx) {
        return prefs(ctx).contains("salt") && prefs(ctx).contains("verifier");
    }

    public static SecretKey anahtarTuret(char[] parola, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(parola, salt, TUR, 256);
        SecretKeyFactory f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        byte[] enc = f.generateSecret(spec).getEncoded();
        spec.clearPassword();
        return new SecretKeySpec(enc, "AES");
    }

    public static void parolaBelirle(Context ctx, char[] parola) throws Exception {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        SecretKey k = anahtarTuret(parola, salt);
        anahtar = k;
        byte[] verifier = MessageDigest.getInstance("SHA-256").digest(k.getEncoded());
        prefs(ctx).edit()
                .putString("salt", Base64.getEncoder().encodeToString(salt))
                .putString("verifier", Base64.getEncoder().encodeToString(verifier))
                .apply();
    }

    public static boolean parolaDogrula(Context ctx, char[] parola) {
        try {
            String saltB64 = prefs(ctx).getString("salt", null);
            String verifierB64 = prefs(ctx).getString("verifier", null);
            if (saltB64 == null || verifierB64 == null) return false;
            byte[] salt = Base64.getDecoder().decode(saltB64);
            SecretKey k = anahtarTuret(parola, salt);
            byte[] v = MessageDigest.getInstance("SHA-256").digest(k.getEncoded());
            byte[] kayit = Base64.getDecoder().decode(verifierB64);
            boolean ok = MessageDigest.isEqual(v, kayit);
            if (ok) anahtar = k;
            else Arrays.fill(k.getEncoded(), (byte) 0);
            return ok;
        } catch (Exception e) {
            return false;
        }
    }

    public static void kilitle() {
        anahtar = null;
    }

    public static boolean kilitli() {
        return anahtar == null;
    }

    public static SecretKey anahtar() {
        return anahtar;
    }

    private static void tamOku(InputStream in, byte[] b) throws IOException {
        int off = 0;
        while (off < b.length) {
            int n = in.read(b, off, b.length - off);
            if (n < 0) throw new EOFException("file truncated");
            off += n;
        }
    }

    public static void sifrele(InputStream in, OutputStream out, SecretKey key) throws Exception {
        sifrele(in, out, key, null);
    }

    public static void sifrele(InputStream in, OutputStream out, SecretKey key, String orijinalAd) throws Exception {
        byte[] iv = new byte[IV_BOYUT];
        new SecureRandom().nextBytes(iv);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
        out.write(BASLIK);
        out.write(iv.length);
        out.write(iv);
        CipherOutputStream cos = new CipherOutputStream(out, cipher);
        byte[] adBayt = orijinalAd == null ? new byte[0] : orijinalAd.getBytes("UTF-8");
        cos.write((adBayt.length >>> 24) & 0xFF);
        cos.write((adBayt.length >>> 16) & 0xFF);
        cos.write((adBayt.length >>> 8) & 0xFF);
        cos.write(adBayt.length & 0xFF);
        cos.write(adBayt);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) cos.write(buf, 0, n);
        cos.close();
    }

    public static void sifreleDosya(InputStream in, File hedef, SecretKey key) throws Exception {
        sifreleDosya(in, hedef, key, null);
    }

    public static void sifreleDosya(InputStream in, File hedef, SecretKey key, String orijinalAd) throws Exception {
        File ust = hedef.getParentFile();
        if (ust != null && !ust.exists()) ust.mkdirs();
        File tmp = new File(ust, hedef.getName() + ".tmp");
        FileOutputStream fos = new FileOutputStream(tmp);
        try {
            sifrele(in, fos, key, orijinalAd);
        } finally {
            try {
                fos.close();
            } catch (Exception ignored) {
            }
        }
        if (hedef.exists()) hedef.delete();
        if (!tmp.renameTo(hedef)) {
            tmp.delete();
            throw new IOException("could not write destination file");
        }
    }

    private static CipherInputStream cozAc(InputStream in, SecretKey key) throws Exception {
        byte[] baslik = new byte[BASLIK.length];
        tamOku(in, baslik);
        if (!Arrays.equals(baslik, BASLIK)) throw new IOException("Unrecognized format");
        int ivLen = in.read();
        if (ivLen != IV_BOYUT) throw new IOException("Corrupt file header");
        byte[] iv = new byte[ivLen];
        tamOku(in, iv);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));
        return new CipherInputStream(in, cipher);
    }

    private static String adKaydiOku(InputStream cis) throws IOException {
        byte[] lenBayt = new byte[4];
        tamOku(cis, lenBayt);
        int len = ((lenBayt[0] & 0xFF) << 24) | ((lenBayt[1] & 0xFF) << 16)
                | ((lenBayt[2] & 0xFF) << 8) | (lenBayt[3] & 0xFF);
        if (len < 0 || len > 8192) throw new IOException("Corrupt name record");
        byte[] adBayt = new byte[len];
        tamOku(cis, adBayt);
        return new String(adBayt, "UTF-8");
    }

    public static String okuAd(InputStream in, SecretKey key) throws Exception {
        CipherInputStream cis = cozAc(in, key);
        return adKaydiOku(cis);
    }

    public static void coz(InputStream in, OutputStream out, SecretKey key) throws Exception {
        CipherInputStream cis = cozAc(in, key);
        adKaydiOku(cis);
        byte[] buf = new byte[8192];
        int n;
        while ((n = cis.read(buf)) != -1) out.write(buf, 0, n);
        out.flush();
    }

    public static String guvenliAd(String ad) {
        if (ad == null) return null;
        String s = ad.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
        while (s.startsWith(".")) s = s.substring(1);
        s = s.trim();
        if (s.length() == 0 || s.equals("..")) return null;
        return s;
    }

    public static File klasorlerDir(Context ctx) {
        File d = new File(ctx.getFilesDir(), "klasorler");
        if (!d.exists()) d.mkdirs();
        return d;
    }
}
