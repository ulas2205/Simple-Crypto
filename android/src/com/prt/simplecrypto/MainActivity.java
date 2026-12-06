package com.prt.simplecrypto;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends Activity {

    private TextView bilgiTv;
    private TextView parola1Etiket, parola2Etiket, klasorEtiketTv;
    private EditText parola1Et, parola2Et, klasorAdEt;
    private Button parolaButton, klasorOlusturButton, kilitleButton;
    private LinearLayout klasorlerLayout;
    private CheckBox ucYanlisCheck;
    private TextView ucYanlisUyari;
    private TextView durumTv;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 28, 28, 28);
        root.setBackgroundColor(Ui.zemin(this));

        TextView baslik = new TextView(this);
        baslik.setText("SimpleCrypto");
        baslik.setTextSize(22);
        baslik.setTextColor(Ui.metin(this));
        baslik.setTypeface(null, android.graphics.Typeface.BOLD);
        baslik.setLetterSpacing(0.02f);
        root.addView(baslik);

        bilgiTv = new TextView(this);
        bilgiTv.setTextSize(14);
        bilgiTv.setTextColor(Ui.ikincilMetin(this));
        root.addView(bilgiTv);

        parola1Et = parolaAlani(root, "Password");
        parola2Et = parolaAlani(root, "Password (again)");
        for (int i = 0; i < root.getChildCount(); i++) {
            View c = root.getChildAt(i);
            Object tag = c.getTag();
            if (tag != null && tag.equals("etiket:Password")) parola1Etiket = (TextView) c;
            else if (tag != null && tag.equals("etiket:Password (again)")) parola2Etiket = (TextView) c;
        }

        ucYanlisCheck = new CheckBox(this);
        ucYanlisCheck.setText("Permanently delete files after 3 wrong attempts");
        ucYanlisCheck.setTextColor(Ui.metin(this));
        root.addView(ucYanlisCheck);
        ucYanlisUyari = new TextView(this);
        ucYanlisUyari.setText("Warning: If this is on, all encrypted files are permanently deleted on the 3rd wrong attempt and cannot be recovered!");
        ucYanlisUyari.setTextSize(12);
        ucYanlisUyari.setTextColor(Ui.tehlike(this));
        root.addView(ucYanlisUyari);

        parolaButton = new Button(this);
        parolaButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                parolaIslemi();
            }
        });
        Ui.kucukDugmeStili(parolaButton, this, true);
        root.addView(parolaButton);

        klasorEtiketTv = new TextView(this);
        klasorEtiketTv.setText("New folder name");
        klasorEtiketTv.setTextColor(Ui.ikincilMetin(this));
        root.addView(klasorEtiketTv);

        klasorAdEt = new EditText(this);
        klasorAdEt.setSingleLine(true);
        Ui.alanStili(klasorAdEt, this);
        root.addView(klasorAdEt);

        klasorOlusturButton = dugme(root, "Create folder", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                klasorOlustur();
            }
        });

        kilitleButton = dugme(root, "Lock", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Crypto.kilitle();
                guncelle();
                log("Locked.");
            }
        });

        klasorlerLayout = new LinearLayout(this);
        klasorlerLayout.setOrientation(LinearLayout.VERTICAL);
        root.addView(klasorlerLayout);

        durumTv = new TextView(this);
        durumTv.setTextSize(13);
        durumTv.setTextColor(Ui.ikincilMetin(this));
        root.addView(durumTv);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.zemin(this));
        scroll.addView(root);
        TextView altBilgi = new TextView(this);
        altBilgi.setText("AES-256-GCM + PBKDF2-HMAC-SHA256 (600,000 iterations) • 256-bit key");
        altBilgi.setTextSize(10);
        altBilgi.setTextColor(Ui.ikincilMetin(this));
        altBilgi.setGravity(android.view.Gravity.CENTER);
        altBilgi.setPadding(8, 6, 8, 10);
        LinearLayout sayfa = new LinearLayout(this);
        sayfa.setOrientation(LinearLayout.VERTICAL);
        sayfa.setBackgroundColor(Ui.zemin(this));
        sayfa.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        sayfa.addView(altBilgi);
        setContentView(sayfa);
        Ui.pencereyiBoy(this);
    }

    private EditText parolaAlani(LinearLayout root, String etiket) {
        TextView t = new TextView(this);
        t.setText(etiket);
        t.setTextColor(Ui.ikincilMetin(this));
        t.setTag("etiket:" + etiket);
        root.addView(t);
        EditText e = new EditText(this);
        e.setSingleLine(true);
        Ui.alanStili(e, this);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        root.addView(e);
        return e;
    }

    private Button dugme(LinearLayout root, String yazi, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(yazi);
        Ui.kucukDugmeStili(b, this, true);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 4, 0, 4);
        root.addView(b, lp);
        return b;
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

    private String parolaHatasi(String p) {
        if (p.length() < 8) return "Password must be at least 8 characters";
        boolean buyuk = false;
        boolean kucuk = false;
        boolean rakam = false;
        boolean nokta = false;
        for (int i = 0; i < p.length(); i++) {
            char c = p.charAt(i);
            if (Character.isUpperCase(c)) buyuk = true;
            else if (Character.isLowerCase(c)) kucuk = true;
            else if (Character.isDigit(c)) rakam = true;
            else if (!Character.isWhitespace(c)) nokta = true;
        }
        StringBuilder eksik = new StringBuilder();
        if (!buyuk) eksik.append(", uppercase letter");
        if (!kucuk) eksik.append(", lowercase letter");
        if (!rakam) eksik.append(", digit");
        if (!nokta) eksik.append(", punctuation");
        if (eksik.length() > 0) return "Password is missing:" + eksik.toString();
        return null;
    }

    private void tumSifreliDosyalariSil() {
        try {
            File kok = Crypto.klasorlerDir(this);
            File[] kids = kok.listFiles();
            if (kids != null) {
                for (File f : kids) silYinelemeli(f);
            }
            getSharedPreferences("klasorler", MODE_PRIVATE).edit().clear().commit();
        } catch (Exception ignored) {
        }
    }

    private void silYinelemeli(File f) {
        if (f.isDirectory()) {
            File[] ks = f.listFiles();
            if (ks != null) {
                for (File k : ks) silYinelemeli(k);
            }
        }
        f.delete();
    }

    private void parolaIslemi() {
        String p1 = parola1Et.getText().toString();
        if (!Crypto.parolaVarMi(this)) {
            String p2 = parola2Et.getText().toString();
            String hata = parolaHatasi(p1);
            if (hata != null) {
                Toast.makeText(this, hata, Toast.LENGTH_LONG).show();
                return;
            }
            if (!p1.equals(p2)) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_LONG).show();
                return;
            }
            final boolean ucYanlis = ucYanlisCheck.isChecked();
            parolaButton.setEnabled(false);
            parolaButton.setText("Saving...");
            parola1Et.setEnabled(false);
            parola2Et.setEnabled(false);
            new Thread(new Runnable() {
                @Override
                public void run() {
                    final char[] arr = p1.toCharArray();
                    String hataMsg = null;
                    try {
                        Crypto.parolaBelirle(MainActivity.this, arr);
                        getSharedPreferences("guvenlik", MODE_PRIVATE).edit()
                                .putBoolean("ucYanlisdaSil", ucYanlis)
                                .putInt("yanlisSayac", 0)
                                .commit();
                    } catch (Exception e) {
                        hataMsg = e.getMessage();
                    } finally {
                        Arrays.fill(arr, '\0');
                    }
                    final String fhata = hataMsg;
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            parolaButton.setEnabled(true);
                            parola1Et.setEnabled(true);
                            parola2Et.setEnabled(true);
                            parola1Et.setText("");
                            parola2Et.setText("");
                            guncelle();
                            if (fhata == null) {
                                log("Password created. If you forget it, files cannot be opened.");
                            } else {
                                Toast.makeText(MainActivity.this, "Could not save password: " + fhata, Toast.LENGTH_LONG).show();
                            }
                        }
                    });
                }
            }).start();
        } else {
            parolaButton.setEnabled(false);
            parolaButton.setText("Checking...");
            parola1Et.setEnabled(false);
            new Thread(new Runnable() {
                @Override
                public void run() {
                    final char[] arr = p1.toCharArray();
                    boolean ok = Crypto.parolaDogrula(MainActivity.this, arr);
                    Arrays.fill(arr, '\0');
                    android.content.SharedPreferences guv = getSharedPreferences("guvenlik", MODE_PRIVATE);
                    int sayac = 0;
                    boolean silmeAcik = false;
                    boolean silindi = false;
                    if (ok) {
                        guv.edit().putInt("yanlisSayac", 0).commit();
                    } else {
                        sayac = guv.getInt("yanlisSayac", 0) + 1;
                        silmeAcik = guv.getBoolean("ucYanlisdaSil", false);
                        guv.edit().putInt("yanlisSayac", sayac).commit();
                        if (silmeAcik && sayac >= 3) {
                            tumSifreliDosyalariSil();
                            guv.edit().clear().commit();
                            Crypto.kilitle();
                            silindi = true;
                        }
                    }
                    final boolean fok = ok;
                    final int fsayac = sayac;
                    final boolean fsilme = silmeAcik;
                    final boolean fsilindi = silindi;
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            parolaButton.setEnabled(true);
                            parola1Et.setEnabled(true);
                            parola1Et.setText("");
                            if (fok) {
                                guncelle();
                                log("Unlocked.");
                            } else if (fsilindi) {
                                ucYanlisCheck.setChecked(false);
                                guncelle();
                                Toast.makeText(MainActivity.this, "3 wrong attempts: files permanently deleted", Toast.LENGTH_LONG).show();
                                log("3 wrong password attempts: all encrypted files permanently deleted.");
                            } else {
                                parolaButton.setText("Unlock");
                                Toast.makeText(MainActivity.this, "Wrong password" + (fsilme ? " (" + fsayac + "/3)" : ""), Toast.LENGTH_LONG).show();
                            }
                        }
                    });
                }
            }).start();
        }
    }

    private void klasorOlustur() {
        String ad = Crypto.guvenliAd(klasorAdEt.getText().toString());
        if (ad == null) {
            Toast.makeText(this, "Enter a valid folder name", Toast.LENGTH_LONG).show();
            return;
        }
        android.content.SharedPreferences p = getSharedPreferences("klasorler", MODE_PRIVATE);
        File kok = Crypto.klasorlerDir(this);
        File[] mevcut = kok.listFiles();
        if (mevcut != null) {
            for (File d : mevcut) {
                if (!d.isDirectory()) continue;
                String goster = p.getString("klasor_" + d.getName(), d.getName());
                if (goster.equalsIgnoreCase(ad)) {
                    Toast.makeText(this, "This folder already exists", Toast.LENGTH_LONG).show();
                    return;
                }
            }
        }
        String diskAd = java.util.UUID.randomUUID().toString();
        File dir = new File(kok, diskAd);
        if (dir.mkdirs()) {
            p.edit().putString("klasor_" + diskAd, ad).apply();
            log("Folder created: " + ad);
            klasorAdEt.setText("");
            klasorleriListele();
        } else {
            Toast.makeText(this, "Could not create folder", Toast.LENGTH_LONG).show();
        }
    }

    private void klasorleriListele() {
        klasorlerLayout.removeAllViews();
        File[] dirs = Crypto.klasorlerDir(this).listFiles();
        if (dirs == null || dirs.length == 0) {
            TextView t = new TextView(this);
            t.setText("No folders yet. Create one above.");
            t.setTextColor(Ui.ikincilMetin(this));
            klasorlerLayout.addView(t);
            return;
        }
        final android.content.SharedPreferences klasorPrefs = getSharedPreferences("klasorler", MODE_PRIVATE);
        Arrays.sort(dirs, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                String aa = klasorPrefs.getString("klasor_" + a.getName(), a.getName());
                String bb = klasorPrefs.getString("klasor_" + b.getName(), b.getName());
                return aa.compareToIgnoreCase(bb);
            }
        });
        for (final File d : dirs) {
            if (!d.isDirectory()) continue;
            final String gosterAd = klasorPrefs.getString("klasor_" + d.getName(), d.getName());
            Button b = new Button(this);
            b.setText(gosterAd);
            Ui.kucukDugmeStili(b, this, false);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent i = new Intent(MainActivity.this, FolderActivity.class);
                    i.putExtra("klasor", d.getName());
                    i.putExtra("klasorAd", gosterAd);
                    startActivity(i);
                }
            });
            klasorlerLayout.addView(b);
        }
    }

    private void guncelle() {
        boolean parolaVar = Crypto.parolaVarMi(this);
        boolean acik = !Crypto.kilitli();
        if (!parolaVar) {
            bilgiTv.setText("Set your first password: at least 8 characters; uppercase, lowercase, a digit and punctuation are required. If you forget it, encrypted files cannot be opened.");
        } else if (!acik) {
            bilgiTv.setText("App is locked. Enter your password to continue.");
        } else {
            bilgiTv.setText("Select a folder or create a new one. You can add files and folders into folders.");
        }
        parola1Etiket.setVisibility(acik ? View.GONE : View.VISIBLE);
        parola2Etiket.setVisibility(!parolaVar && !acik ? View.VISIBLE : View.GONE);
        parola1Et.setVisibility(acik ? View.GONE : View.VISIBLE);
        parola2Et.setVisibility(!parolaVar && !acik ? View.VISIBLE : View.GONE);
        boolean ilkKurulum = !parolaVar && !acik;
        ucYanlisCheck.setVisibility(ilkKurulum ? View.VISIBLE : View.GONE);
        ucYanlisUyari.setVisibility(ilkKurulum ? View.VISIBLE : View.GONE);
        parolaButton.setVisibility(acik ? View.GONE : View.VISIBLE);
        parolaButton.setText(parolaVar ? "Unlock" : "Create password");
        klasorEtiketTv.setVisibility(acik ? View.VISIBLE : View.GONE);
        klasorAdEt.setVisibility(acik ? View.VISIBLE : View.GONE);
        klasorOlusturButton.setVisibility(acik ? View.VISIBLE : View.GONE);
        kilitleButton.setVisibility(acik ? View.VISIBLE : View.GONE);
        klasorlerLayout.setVisibility(acik ? View.VISIBLE : View.GONE);
        if (acik) klasorleriListele();
    }

    @Override
    protected void onResume() {
        super.onResume();
        guncelle();
    }
}
