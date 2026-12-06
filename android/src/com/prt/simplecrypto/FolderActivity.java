package com.prt.simplecrypto;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.view.View;
import android.webkit.MimeTypeMap;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class FolderActivity extends Activity {

    private static final int REQ_FILE = 1001;
    private static final int REQ_TREE = 1002;
    private static final int REQ_EXPORT = 1003;
    private static final int REQ_EXPORT_TREE = 1004;

    private String klasorAdi;
    private File klasorDir;
    private LinearLayout listeLayout;
    private TextView durumTv;
    private Button gorButton, cozButton, silButton;
    private File seciliDosya;
    private LinearLayout onayBar;
    private TextView onayTv;
    private Button onaySilButton, onayVazgecButton;
    private List<File> silinecekler;
    private File onizlemeDosyasi;
    private final Map<File, String> adHaritasi = new HashMap<File, String>();
    private final Set<String> isaretliYollar = new HashSet<String>();
    private List<File> disariListe;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Crypto.kilitli()) {
            Toast.makeText(this, "Enter your password first", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        klasorAdi = getIntent() != null ? getIntent().getStringExtra("klasor") : null;
        if (klasorAdi == null) {
            finish();
            return;
        }
        String klasorBaslik = getIntent().getStringExtra("klasorAd");
        if (klasorBaslik == null) klasorBaslik = klasorAdi;
        klasorDir = new File(Crypto.klasorlerDir(this), klasorAdi);
        if (!klasorDir.exists()) klasorDir.mkdirs();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 28, 28, 28);
        root.setBackgroundColor(Ui.zemin(this));

        TextView baslik = new TextView(this);
        baslik.setText(klasorBaslik);
        baslik.setTextSize(20);
        baslik.setTextColor(Ui.metin(this));
        baslik.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(baslik);

        LinearLayout satir1 = satir(root);
        kucukDugme(satir1, "Add file", 1f, false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ekleDosya();
            }
        });
        kucukDugme(satir1, "Add folder", 1f, false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ekleKlasor();
            }
        });

        LinearLayout satir2 = satir(root);
        kucukDugme(satir2, "Export all", 1f, false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                disariBaslat(true);
            }
        });
        kucukDugme(satir2, "Back", 1f, false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        TextView islemEtiket = new TextView(this);
        islemEtiket.setText("Select files below for actions:");
        islemEtiket.setTextSize(12);
        islemEtiket.setTextColor(Ui.ikincilMetin(this));
        islemEtiket.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 2));
        root.addView(islemEtiket);

        LinearLayout aksiyon = satir(root);
        gorButton = kucukDugme(aksiyon, "View", 1f, false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                gorIslemi();
            }
        });
        cozButton = kucukDugme(aksiyon, "Decrypt", 1f, true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cozIslemi();
            }
        });
        silButton = kucukDugme(aksiyon, "Delete", 1f, false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                silIslemi();
            }
        });
        silButton.setTextColor(Ui.tehlike(this));

        onayBar = new LinearLayout(this);
        onayBar.setOrientation(LinearLayout.HORIZONTAL);
        onayBar.setGravity(android.view.Gravity.CENTER_VERTICAL);
        onayBar.setBackgroundColor(Ui.yuzey(this));
        onayBar.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
        onayBar.setVisibility(View.GONE);
        onayTv = new TextView(this);
        onayTv.setTextColor(Ui.metin(this));
        onayTv.setTextSize(14);
        onayBar.addView(onayTv, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        onaySilButton = new Button(this);
        onaySilButton.setText("Delete");
        Ui.kucukDugmeStili(onaySilButton, this, false);
        onaySilButton.setTextColor(Ui.tehlike(this));
        onaySilButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onayliSil();
            }
        });
        onayBar.addView(onaySilButton);
        onayVazgecButton = new Button(this);
        onayVazgecButton.setText("Cancel");
        Ui.kucukDugmeStili(onayVazgecButton, this, false);
        onayVazgecButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                silinecekler = null;
                onayBar.setVisibility(View.GONE);
                log("Delete cancelled.");
            }
        });
        onayBar.addView(onayVazgecButton);
        root.addView(onayBar);

        listeLayout = new LinearLayout(this);
        listeLayout.setOrientation(LinearLayout.VERTICAL);
        root.addView(listeLayout);

        durumTv = new TextView(this);
        durumTv.setTextSize(13);
        durumTv.setTextColor(Ui.ikincilMetin(this));
        root.addView(durumTv);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.zemin(this));
        scroll.addView(root);
        setContentView(scroll);
        Ui.pencereyiBoy(this);

        yenile();
    }

    private LinearLayout satir(LinearLayout ust) {
        LinearLayout s = new LinearLayout(this);
        s.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));
        ust.addView(s, lp);
        return s;
    }

    private Button kucukDugme(LinearLayout ust, String yazi, float agirlik, boolean birincil, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(yazi);
        Ui.kucukDugmeStili(b, this, birincil);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, agirlik);
        int m = Ui.dp(this, 3);
        lp.setMargins(m, m, m, m);
        ust.addView(b, lp);
        return b;
    }

    private void butonlariGuncelle() {
        if (gorButton == null) return;
        int n = isaretliYollar.size();
        gorButton.setEnabled(n == 1);
        gorButton.setAlpha(n == 1 ? 1f : 0.45f);
        cozButton.setEnabled(n >= 1);
        cozButton.setAlpha(n >= 1 ? 1f : 0.45f);
        silButton.setEnabled(n >= 1);
        silButton.setAlpha(n >= 1 ? 1f : 0.45f);
    }

    private List<File> seciliDosyalar() {
        List<File> liste = new ArrayList<File>();
        for (String yol : isaretliYollar) {
            File f = new File(yol);
            if (f.exists()) liste.add(f);
        }
        Collections.sort(liste, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                String aa = adHaritasi.get(a);
                if (aa == null) aa = a.getName();
                String bb = adHaritasi.get(b);
                if (bb == null) bb = b.getName();
                return aa.compareToIgnoreCase(bb);
            }
        });
        return liste;
    }

    private void gorIslemi() {
        List<File> liste = seciliDosyalar();
        if (liste.size() != 1) return;
        File f = liste.get(0);
        String ad = adHaritasi.get(f);
        if (ad == null) ad = gorunenAd(f);
        onizle(f, ad);
    }

    private void cozIslemi() {
        List<File> liste = seciliDosyalar();
        if (liste.isEmpty()) return;
        if (liste.size() == 1) {
            seciliDosya = liste.get(0);
            String ad = adHaritasi.get(seciliDosya);
            if (ad == null) ad = gorunenAd(seciliDosya);
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            i.putExtra(Intent.EXTRA_TITLE, ad.replace('/', '_'));
            startActivityForResult(Intent.createChooser(i, "Save"), REQ_EXPORT);
        } else {
            disariBaslat(false);
        }
    }

    private void silIslemi() {
        List<File> liste = seciliDosyalar();
        if (liste.isEmpty()) return;
        silinecekler = liste;
        onayTv.setText(liste.size() + " file(s) will be permanently deleted. Are you sure?");
        onayBar.setVisibility(View.VISIBLE);
    }

    private void onayliSil() {
        final List<File> liste = silinecekler;
        if (liste == null || liste.isEmpty()) {
            onayBar.setVisibility(View.GONE);
            return;
        }
        arkaPlanda(new Runnable() {
            @Override
            public void run() {
                for (File f : liste) {
                    if (f.delete()) {
                        isaretliYollar.remove(f.getAbsolutePath());
                        log("Deleted: " + adHaritasi.get(f));
                    } else {
                        log("Could not delete: " + adHaritasi.get(f));
                    }
                }
                silinecekler = null;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        onayBar.setVisibility(View.GONE);
                        yenile();
                    }
                });
            }
        });
    }

    private void log(final String msg) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (durumTv.getText().length() > 0) durumTv.append("\n");
                durumTv.append(msg);
            }
        });
    }

    private void arkaPlanda(Runnable r) {
        new Thread(r).start();
    }

    private void topla(File dir, List<File> out) {
        File[] kids = dir.listFiles();
        if (kids == null) return;
        for (File f : kids) {
            if (f.isDirectory()) topla(f, out);
            else if (f.getName().endsWith(".enc")) out.add(f);
        }
    }

    private String gorunenAd(File f) {
        String haritada = adHaritasi.get(f);
        if (haritada != null) return haritada;
        try {
            InputStream in = new FileInputStream(f);
            try {
                String ad = Crypto.okuAd(in, Crypto.anahtar());
                if (ad != null && ad.length() > 0) return ad;
            } finally {
                in.close();
            }
        } catch (Exception ignored) {
        }
        String yol = f.getAbsolutePath();
        String kok = klasorDir.getAbsolutePath();
        String rel = yol.startsWith(kok) ? yol.substring(kok.length() + 1) : f.getName();
        if (rel.endsWith(".enc")) rel = rel.substring(0, rel.length() - 4);
        return rel;
    }

    private void yenile() {
        listeLayout.removeAllViews();
        final List<File> dosyalar = new ArrayList<File>();
        topla(klasorDir, dosyalar);
        adHaritasi.clear();
        for (File f : dosyalar) adHaritasi.put(f, gorunenAd(f));
        Collections.sort(dosyalar, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return adHaritasi.get(a).compareToIgnoreCase(adHaritasi.get(b));
            }
        });
        if (dosyalar.isEmpty()) {
            TextView t = new TextView(this);
            t.setText("This folder is empty. Add a file or folder.");
            t.setTextColor(Ui.ikincilMetin(this));
            listeLayout.addView(t);
            butonlariGuncelle();
            return;
        }
        for (final File f : dosyalar) {
            final String gosterAd = adHaritasi.get(f);
            LinearLayout satir = new LinearLayout(this);
            satir.setOrientation(LinearLayout.HORIZONTAL);
            satir.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));

            final CheckBox isaret = new CheckBox(this);
            isaret.setChecked(isaretliYollar.contains(f.getAbsolutePath()));
            isaret.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean checked) {
                    if (checked) isaretliYollar.add(f.getAbsolutePath());
                    else isaretliYollar.remove(f.getAbsolutePath());
                    butonlariGuncelle();
                }
            });
            satir.addView(isaret);

            TextView ad = new TextView(this);
            ad.setText(gosterAd);
            ad.setTextColor(Ui.metin(this));
            ad.setTextSize(15);
            ad.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    isaret.setChecked(!isaret.isChecked());
                }
            });
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            satir.addView(ad, alp);
            listeLayout.addView(satir);
        }
        butonlariGuncelle();
    }

    private void onizle(final File f, final String ad) {
        arkaPlanda(new Runnable() {
            @Override
            public void run() {
                File tmp = null;
                try {
                    tmp = new File(getCacheDir(), "onizleme.tmp");
                    onizlemeDosyasi = tmp;
                    InputStream in = new FileInputStream(f);
                    OutputStream out = new FileOutputStream(tmp);
                    try {
                        Crypto.coz(in, out, Crypto.anahtar());
                    } finally {
                        try { in.close(); } catch (Exception ignored) {}
                        try { out.close(); } catch (Exception ignored) {}
                    }
                    Bitmap bmp = null;
                    BitmapFactory.Options bounds = new BitmapFactory.Options();
                    bounds.inJustDecodeBounds = true;
                    BitmapFactory.decodeFile(tmp.getAbsolutePath(), bounds);
                    if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                        BitmapFactory.Options opts = new BitmapFactory.Options();
                        int ornek = 1;
                        int enBuyuk = Math.max(bounds.outWidth, bounds.outHeight);
                        while (enBuyuk / (ornek * 2) >= 1024) ornek *= 2;
                        opts.inSampleSize = ornek;
                        bmp = BitmapFactory.decodeFile(tmp.getAbsolutePath(), opts);
                    }
                    String metin = null;
                    if (bmp == null) {
                        ByteArrayOutputStream ilk = new ByteArrayOutputStream();
                        InputStream tin = new FileInputStream(tmp);
                        byte[] buf = new byte[8192];
                        int n;
                        boolean binary = false;
                        while ((n = tin.read(buf)) != -1 && ilk.size() < 524288) {
                            for (int i = 0; i < n; i++) if (buf[i] == 0) binary = true;
                            int yaz = Math.min(n, 524288 - ilk.size());
                            if (yaz > 0) ilk.write(buf, 0, yaz);
                        }
                        tin.close();
                        if (!binary) metin = new String(ilk.toByteArray(), "UTF-8");
                    }
                    tmp.delete();
                    onizlemeDosyasi = null;
                    final Bitmap sonBmp = bmp;
                    final String sonMetin = metin;
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            View v;
                            if (sonBmp != null) {
                                ImageView iv = new ImageView(FolderActivity.this);
                                iv.setImageBitmap(sonBmp);
                                iv.setAdjustViewBounds(true);
                                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                                iv.setLayoutParams(new LinearLayout.LayoutParams(
                                        Ui.dp(FolderActivity.this, 320), Ui.dp(FolderActivity.this, 320)));
                                v = iv;
                            } else if (sonMetin != null) {
                                TextView tv = new TextView(FolderActivity.this);
                                tv.setText(sonMetin);
                                tv.setTextColor(0xFFECEFF1);
                                tv.setPadding(24, 24, 24, 24);
                                ScrollView sv = new ScrollView(FolderActivity.this);
                                sv.addView(tv);
                                v = sv;
                            } else {
                                TextView tv = new TextView(FolderActivity.this);
                                tv.setText("No preview available for this file.\nUse Decrypt to export and open it.");
                                tv.setTextColor(0xFFECEFF1);
                                tv.setPadding(24, 24, 24, 24);
                                v = tv;
                            }
                            android.app.AlertDialog d = new AlertDialog.Builder(FolderActivity.this)
                                    .setTitle(ad)
                                    .setView(v)
                                    .setPositiveButton("Close", null)
                                    .show();
                        }
                    });
                } catch (Exception e) {
                    log("Could not open preview: " + e.getMessage());
                    if (tmp != null) tmp.delete();
                }
            }
        });
    }

    private void disariBaslat(boolean tumu) {
        List<File> liste = new ArrayList<File>();
        if (tumu) {
            topla(klasorDir, liste);
        } else {
            liste = seciliDosyalar();
        }
        if (liste.isEmpty()) {
            Toast.makeText(this, tumu ? "No files to export" : "Select files first", Toast.LENGTH_LONG).show();
            return;
        }
        disariListe = liste;
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(Intent.createChooser(i, "Select destination folder"), REQ_EXPORT_TREE);
    }

    private Uri altKlasorBulVeyaOlustur(Uri agacUri, Uri ustUri, String ad) throws Exception {
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(agacUri,
                DocumentsContract.getDocumentId(ustUri));
        Cursor cur = null;
        try {
            cur = getContentResolver().query(children, new String[]{
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE}, null, null, null);
            if (cur != null) {
                while (cur.moveToNext()) {
                    if (DocumentsContract.Document.MIME_TYPE_DIR.equals(cur.getString(2))
                            && ad.equals(cur.getString(1))) {
                        return DocumentsContract.buildDocumentUriUsingTree(agacUri, cur.getString(0));
                    }
                }
            }
        } finally {
            if (cur != null) cur.close();
        }
        return DocumentsContract.createDocument(getContentResolver(), ustUri,
                DocumentsContract.Document.MIME_TYPE_DIR, ad);
    }

    private String mimeTahmin(String ad) {
        int nokta = ad.lastIndexOf('.');
        if (nokta >= 0) {
            String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ad.substring(nokta + 1).toLowerCase());
            if (mime != null) return mime;
        }
        return "application/octet-stream";
    }

    private void disariAktar(final Uri agacUri, final List<File> liste) {
        int ok = 0;
        int fail = 0;
        for (File f : liste) {
            String rel = adHaritasi.get(f);
            if (rel == null) rel = gorunenAd(f);
            InputStream in = null;
            OutputStream out = null;
            try {
                String[] parcalar = rel.split("/");
                String dosyaAdi = parcalar[parcalar.length - 1];
                Uri ust = agacUri;
                for (int i = 0; i < parcalar.length - 1; i++) {
                    ust = altKlasorBulVeyaOlustur(agacUri, ust, parcalar[i]);
                }
                Uri doc = DocumentsContract.createDocument(getContentResolver(), ust, mimeTahmin(dosyaAdi), dosyaAdi);
                if (doc == null) throw new Exception("could not create destination file");
                in = new FileInputStream(f);
                out = getContentResolver().openOutputStream(doc, "wt");
                if (out == null) throw new Exception("could not open destination");
                Crypto.coz(in, out, Crypto.anahtar());
                ok++;
                log("Exported: " + rel);
            } catch (Exception e) {
                fail++;
                String goster = adHaritasi.get(f) != null ? adHaritasi.get(f) : f.getName();
                log("Could not export (" + goster + "): " + e.getMessage());
            } finally {
                try { if (in != null) in.close(); } catch (Exception ignored) {}
                try { if (out != null) out.close(); } catch (Exception ignored) {}
            }
        }
        log("Export finished: " + ok + " file(s)" + (fail > 0 ? ", " + fail + " error(s)" : ""));
    }

    private void ekleDosya() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(Intent.createChooser(i, "Select file"), REQ_FILE);
    }

    private void ekleKlasor() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(Intent.createChooser(i, "Select folder"), REQ_TREE);
    }

    private void kaliciIzin(Uri uri) {
        try {
            getContentResolver().takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (Exception ignored) {
        }
    }

    private String gorunenAd(Uri uri) {
        String ad = null;
        Cursor c = null;
        try {
            c = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) ad = c.getString(0);
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        if (ad == null || ad.length() == 0) {
            String path = uri.getLastPathSegment();
            ad = path != null ? path : "file";
        }
        return ad;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        if (requestCode == REQ_FILE) {
            final List<Uri> uris = new ArrayList<Uri>();
            if (data.getClipData() != null) {
                int n = data.getClipData().getItemCount();
                for (int i = 0; i < n; i++) uris.add(data.getClipData().getItemAt(i).getUri());
            } else if (data.getData() != null) {
                uris.add(data.getData());
            }
            if (uris.isEmpty()) return;
            arkaPlanda(new Runnable() {
                @Override
                public void run() {
                    isleSecimler(uris);
                }
            });
        } else if (requestCode == REQ_TREE) {
            final Uri treeUri = data.getData();
            if (treeUri == null) return;
            kaliciIzin(treeUri);
            arkaPlanda(new Runnable() {
                @Override
                public void run() {
                    isleAgac(treeUri);
                }
            });
        } else if (requestCode == REQ_EXPORT_TREE) {
            final Uri treeUri = data.getData();
            if (treeUri == null) return;
            kaliciIzin(treeUri);
            final List<File> liste = disariListe;
            if (liste == null || liste.isEmpty()) return;
            arkaPlanda(new Runnable() {
                @Override
                public void run() {
                    disariAktar(treeUri, liste);
                }
            });
        } else if (requestCode == REQ_EXPORT) {
            final Uri hedef = data.getData();
            if (hedef == null || seciliDosya == null) return;
            arkaPlanda(new Runnable() {
                @Override
                public void run() {
                    FileInputStream in = null;
                    OutputStream out = null;
                    try {
                        in = new FileInputStream(seciliDosya);
                        out = getContentResolver().openOutputStream(hedef, "wt");
                        if (out == null) throw new Exception("could not open destination");
                        Crypto.coz(in, out, Crypto.anahtar());
                        log("Decrypted: " + gorunenAd(seciliDosya));
                    } catch (Exception e) {
                        log("Could not decrypt: " + e.getMessage());
                    } finally {
                        try {
                            if (in != null) in.close();
                        } catch (Exception ignored) {
                        }
                        try {
                            if (out != null) out.close();
                        } catch (Exception ignored) {
                        }
                    }
                }
            });
        }
    }

    private void isleSecimler(List<Uri> uris) {
        List<Uri> kaynaklar = new ArrayList<Uri>();
        List<String> etiketler = new ArrayList<String>();
        int ok = 0;
        for (Uri uri : uris) {
            kaliciIzin(uri);
            String ad = gorunenAd(uri);
            InputStream in = null;
            try {
                in = getContentResolver().openInputStream(uri);
                if (in == null) throw new Exception("could not read file");
                File dest = new File(klasorDir, UUID.randomUUID().toString() + ".enc");
                Crypto.sifreleDosya(in, dest, Crypto.anahtar(), ad.replace('\\', '/'));
                kaynaklar.add(uri);
                etiketler.add(ad);
                ok++;
                log("Added: " + ad);
            } catch (Exception e) {
                log("Could not add (" + ad + "): " + e.getMessage());
            } finally {
                try {
                    if (in != null) in.close();
                } catch (Exception ignored) {
                }
            }
        }
        final List<Uri> k = kaynaklar;
        final List<String> e = etiketler;
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                yenile();
                if (!k.isEmpty()) sorAsilSilinsinMi(k, e);
            }
        });
    }

    private int ekleAgac(Uri treeUri, File destRoot) throws Exception {
        int sayi = 0;
        ArrayList<String> idYigin = new ArrayList<String>();
        ArrayList<String> relYigin = new ArrayList<String>();
        idYigin.add(DocumentsContract.getTreeDocumentId(treeUri));
        relYigin.add("");
        while (!idYigin.isEmpty()) {
            int son = idYigin.size() - 1;
            String docId = idYigin.remove(son);
            String rel = relYigin.remove(son);
            Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId);
            Cursor cur = null;
            try {
                cur = getContentResolver().query(children, new String[]{
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE}, null, null, null);
                if (cur == null) continue;
                while (cur.moveToNext()) {
                    String cid = cur.getString(0);
                    String ad = cur.getString(1);
                    String mime = cur.getString(2);
                    String safe = Crypto.guvenliAd(ad);
                    if (safe == null) safe = "unnamed";
                    String yeniRel = rel.isEmpty() ? safe : rel + "/" + safe;
                    if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                        idYigin.add(cid);
                        relYigin.add(yeniRel);
                    } else {
                        Uri child = DocumentsContract.buildDocumentUriUsingTree(treeUri, cid);
                        InputStream in = null;
                        try {
                            in = getContentResolver().openInputStream(child);
                            if (in != null) {
                                File dest = new File(destRoot, UUID.randomUUID().toString() + ".enc");
                                Crypto.sifreleDosya(in, dest, Crypto.anahtar(), yeniRel);
                                sayi++;
                                log("Added: " + yeniRel);
                            }
                        } finally {
                            try {
                                if (in != null) in.close();
                            } catch (Exception ignored) {
                            }
                        }
                    }
                }
            } finally {
                if (cur != null) cur.close();
            }
        }
        return sayi;
    }

    private void isleAgac(final Uri treeUri) {
        try {
            int sayi = ekleAgac(treeUri, klasorDir);
            final String kokAd = gorunenAd(treeUri);
            final int sayiSon = sayi;
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    yenile();
                    if (sayiSon > 0) {
                        List<Uri> k = new ArrayList<Uri>();
                        k.add(treeUri);
                        List<String> e = new ArrayList<String>();
                        e.add(kokAd);
                        sorAsilSilinsinMi(k, e);
                    }
                }
            });
        } catch (Exception e) {
            log("Could not add folder: " + e.getMessage());
        }
    }

    private void sorAsilSilinsinMi(final List<Uri> kaynaklar, final List<String> etiketler) {
        String mesaj = kaynaklar.size() + " item(s) encrypted. Permanently delete the originals?";
        android.app.AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("Delete the originals?")
                .setMessage(mesaj)
                .setPositiveButton("Delete permanently", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        arkaPlanda(new Runnable() {
                            @Override
                            public void run() {
                                for (int i = 0; i < kaynaklar.size(); i++) {
                                    asilSil(kaynaklar.get(i), etiketler.get(i));
                                }
                            }
                        });
                    }
                })
                .setNegativeButton("Keep", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        log("Originals kept.");
                    }
                })
                .setCancelable(false)
                .show();
    }

    private void asilSil(Uri uri, String etiket) {
        boolean ok = false;
        try {
            ok = DocumentsContract.deleteDocument(getContentResolver(), uri);
        } catch (Exception e) {
            log("Could not delete (" + etiket + "): " + e.getMessage());
            return;
        }
        if (!ok && "file".equals(uri.getScheme())) {
            try {
                ok = new File(uri.getPath()).delete();
            } catch (Exception ignored) {
            }
        }
        log(ok ? ("Original deleted: " + etiket) : ("Could not delete original (no permission): " + etiket));
    }

    @Override
    protected void onDestroy() {
        if (onizlemeDosyasi != null) onizlemeDosyasi.delete();
        super.onDestroy();
    }
}
