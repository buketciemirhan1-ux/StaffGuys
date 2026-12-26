package com.example.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.TreeSet;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;

public class StaffGuysClient implements ClientModInitializer {
    private final Path dosya = FabricLoader.getInstance().getConfigDir().resolve("staffguys.properties");
    private final Properties kisayollar = new Properties();
    private boolean arayuzAc = false;

    @Override
    public void onInitializeClient() {
        yukle();

        // Sohbet ekranı kapandıktan sonra arayüzü aç
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (arayuzAc && client.screen == null) {
                arayuzAc = false;
                client.setScreen(new StaffGuysScreen(kisayollar, this::kaydet));
            }
        });

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String[] parts = message.trim().split("\\s+");

            // Ayar komutları: .ks ekle / sil / liste
            if (parts[0].equals(".ks")) {
                if (parts.length == 1) {
                    arayuzAc = true;
                } else {
                    ayarla(message.trim());
                }
                return false;
            }

            // Kısayol kullanımı: "kod OyuncuAdi"
            if (parts.length != 2 || !kisayollar.containsKey(parts[0])
                    || !parts[1].matches("[A-Za-z0-9_]{3,16}")) {
                return true; // normal mesaj
            }

            Minecraft client = Minecraft.getInstance();
            ClientPacketListener connection = client.getConnection();
            if (connection == null) {
                return true;
            }

            String komut = kisayollar.getProperty(parts[0])
                    .replace("{isim}", parts[1])
                    .replace("{ben}", client.getUser().getName());
            connection.sendCommand(komut);
            return false;
        });
    }

    private void ayarla(String message) {
        // .ks ekle <kod> <komut...>
        String[] p = message.split("\\s+", 4);

        if (p.length == 4 && p[1].equals("ekle")) {
            String komut = p[3].startsWith("/") ? p[3].substring(1) : p[3];
            kisayollar.setProperty(p[2], komut);
            kaydet();
            yaz("Kaydedildi: " + p[2] + " -> /" + komut);
        } else if (p.length == 3 && p[1].equals("sil")) {
            boolean vardi = kisayollar.remove(p[2]) != null;
            kaydet();
            yaz(vardi ? "Silindi: " + p[2] : "Böyle bir kısayol yok: " + p[2]);
        } else if (p.length == 2 && p[1].equals("liste")) {
            for (String kod : new TreeSet<>(kisayollar.stringPropertyNames())) {
                yaz(kod + " -> /" + kisayollar.getProperty(kod));
            }
        } else {
            yaz(".ks ekle <kod> <komut>  |  .ks sil <kod>  |  .ks liste");
        }
    }

    // Sadece senin gördüğün bilgi mesajı
    private void yaz(String metin) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            client.player.displayClientMessage(Component.literal(metin), false);
        }
    }

    private void yukle() {
        if (Files.exists(dosya)) {
            try (Reader r = Files.newBufferedReader(dosya, StandardCharsets.UTF_8)) {
                kisayollar.load(r);
            } catch (IOException e) {
                e.printStackTrace();
            }
            return;
        }
        // İlk açılışta hazır kısayollar
        String[] varsayilan = {
                "3h küfür", "1h hakaret", "1h cinsellik", "1h ırkçılık",
                "15m chat kirletme", "15m helpop kirletme", "1d reklam", "3d reklam"
        };
        for (int i = 0; i < varsayilan.length; i++) {
            kisayollar.setProperty(String.valueOf(i + 1), "mute {isim} " + varsayilan[i] + " -{ben}");
        }
        kaydet();
    }

    private void kaydet() {
        try (Writer w = Files.newBufferedWriter(dosya, StandardCharsets.UTF_8)) {
            kisayollar.store(w, "StaffGuys kisayollari");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
