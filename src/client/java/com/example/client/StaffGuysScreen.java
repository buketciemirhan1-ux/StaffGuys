package com.example.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.TreeSet;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class StaffGuysScreen extends Screen {
    private final Properties kisayollar;
    private final Runnable kaydet;

    // Ekran yeniden çizilince kaybolmasın diye değerler burada tutulur
    private String kod = "";
    private String komut = "mute";
    private String ceza = "";
    private boolean imza = true;
    private String durum = "";
    private int sayfa = 0;

    public StaffGuysScreen(Properties kisayollar, Runnable kaydet) {
        super(Component.literal("StaffGuys"));
        this.kisayollar = kisayollar;
        this.kaydet = kaydet;
    }

    @Override
    protected void init() {
        int w = Math.min(360, width - 20);
        int x = (width - w) / 2;

        yazi(x, 6, w, "StaffGuys Ayarları");

        yazi(x, 20, 60, "Kısayol");
        yazi(x + 64, 20, 70, "Komut");
        yazi(x + 138, 20, w - 138, "Süre ve sebep");

        kutu(x, 32, 60, kod, v -> kod = v);
        kutu(x + 64, 32, 70, komut, v -> komut = v);
        kutu(x + 138, 32, w - 138, ceza, v -> ceza = v);

        int b = (w - 8) / 3;
        dugme(x, 56, b, "İmza: " + (imza ? "Açık" : "Kapalı"), () -> {
            imza = !imza;
            rebuildWidgets();
        });
        dugme(x + b + 4, 56, b, "Kaydet", this::kaydetTiklandi);
        dugme(x + 2 * (b + 4), 56, b, "Temizle", () -> {
            kod = "";
            komut = "mute";
            ceza = "";
            imza = true;
            durum = "";
            rebuildWidgets();
        });

        yazi(x, 80, w, durum);

        // Kayıtlı kısayollar listesi
        List<String> kodlar = new ArrayList<>(new TreeSet<>(kisayollar.stringPropertyNames()));
        int sayfaBoyu = Math.max(1, (height - 124) / 22);
        int sonSayfa = Math.max(0, (kodlar.size() - 1) / sayfaBoyu);
        sayfa = Math.max(0, Math.min(sayfa, sonSayfa));

        int y = 94;
        int bitis = Math.min(kodlar.size(), (sayfa + 1) * sayfaBoyu);
        for (int i = sayfa * sayfaBoyu; i < bitis; i++) {
            String k = kodlar.get(i);
            dugme(x, y, w - 44, k + "  →  /" + kisayollar.getProperty(k), () -> duzenle(k));
            dugme(x + w - 40, y, 40, "Sil", () -> {
                kisayollar.remove(k);
                kaydet.run();
                durum = "Silindi: " + k;
                rebuildWidgets();
            });
            y += 22;
        }

        dugme(x, height - 24, 40, "<", () -> {
            sayfa--;
            rebuildWidgets();
        });
        dugme(x + w / 2 - 50, height - 24, 100, "Kapat", this::onClose);
        dugme(x + w - 40, height - 24, 40, ">", () -> {
            sayfa++;
            rebuildWidgets();
        });
    }

    private void kaydetTiklandi() {
        String k = kod.trim();
        String c = komut.trim();
        if (c.startsWith("/")) {
            c = c.substring(1);
        }

        if (k.isEmpty() || k.contains(" ") || c.isEmpty()) {
            durum = "Kısayol (boşluksuz) ve komut yazmalısın.";
        } else {
            String sablon = c + " {isim}";
            if (!ceza.trim().isEmpty()) {
                sablon += " " + ceza.trim();
            }
            if (imza) {
                sablon += " -{ben}";
            }
            kisayollar.setProperty(k, sablon);
            kaydet.run();
            durum = "Kaydedildi: " + k;
        }
        rebuildWidgets();
    }

    // Listeden seçilen kısayolu kutulara doldurur
    private void duzenle(String k) {
        String s = kisayollar.getProperty(k);
        kod = k;
        imza = s.endsWith(" -{ben}");
        if (imza) {
            s = s.substring(0, s.length() - " -{ben}".length());
        }
        int i = s.indexOf(" {isim}");
        komut = i < 0 ? s : s.substring(0, i);
        ceza = i < 0 ? "" : s.substring(i + " {isim}".length()).trim();
        durum = "Düzenleniyor: " + k;
        rebuildWidgets();
    }

    private void yazi(int x, int y, int w, String metin) {
        addRenderableWidget(new StringWidget(x, y, w, 10, Component.literal(metin), font));
    }

    private void kutu(int x, int y, int w, String deger, java.util.function.Consumer<String> degisti) {
        EditBox kutu = new EditBox(font, x, y, w, 20, Component.empty());
        kutu.setMaxLength(100);
        kutu.setValue(deger);
        kutu.setResponder(degisti);
        addRenderableWidget(kutu);
    }

    private void dugme(int x, int y, int w, String metin, Runnable tiklaninca) {
        addRenderableWidget(Button.builder(Component.literal(metin), btn -> tiklaninca.run())
                .bounds(x, y, w, 20)
                .build());
    }
}
