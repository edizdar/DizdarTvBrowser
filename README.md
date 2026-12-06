<p align="center">
  <img src="docs/logo.svg" alt="Dizdar TV Browser Logo" width="112" height="112" />
</p>

<h1 align="center">Dizdar TV Browser</h1>

<p align="center">
  <strong>v1.0.0</strong> • Android TV / Google TV / Android Box & Tablet Web Browser<br/>
  <em>TR / EN Bilingual • Built-in Private DNS (DoT) • M3U8/MP4/IPTV Stream Sniffer • Media3 ExoPlayer</em>
</p>

<p align="center">
  <a href="#türkçe">Türkçe</a> •
  <a href="#english">English</a> •
  <a href="https://github.com/edizdar/DizdarTvBrowser/releases/latest">Releases</a> •
  <a href="LICENSE">MIT License</a>
</p>

---

## Ekran Görüntüleri / Screenshots

| Ana Ekran / Start Screen | Özel DNS Paneli / Private DNS Panel |
| :---: | :---: |
| ![Start Screen](docs/screenshots/start-screen.jpg) | ![Private DNS](docs/screenshots/private-dns.jpg) |

---

<a name="türkçe"></a>
## Türkçe

**Dizdar TV Browser**, Android TV, Google TV, Android Box, tablet ve telefon cihazlar için kumanda (D-pad) odaklı geliştirilmiş; **dahili Özel DNS (DNS-over-TLS)** yöneticisi, **M3U8 / MP4 / IPTV akış yakalayıcısı**, **Media3 ExoPlayer** tam ekran video oynatıcısı ve **GitHub üzerinden tek tıkla güncelleme** desteğine sahip ultra hafif bir web tarayıcısıdır.

### Öne Çıkan Özellikler
- **Kumanda (D-Pad) Sanal Fare İmleci:** TV kumandasının yön tuşlarıyla sayfa içinde akıcı gezinme, kenarlardan otomatik kaydırma ve `OK` ile tıklama.
- **Responsive Arayüz & Çift Dil (TR / EN):** TV, tablet ve mobil ekran boyutlarına otomatik uyum sağlayan arayüz ve tek tıkla `TR` / `EN` dil değiştirici.
- **Dahili Özel DNS (`🛡 DNS` — DNS-over-TLS):** Tarayıcıdan çıkmadan tek tıkla **Cloudflare (`one.one.one.one`)**, **AdGuard DNS**, **Google Public DNS**, **Quad9**, **Cloudflare Security**, **Mullvad AdBlock DNS**, özel DoT sunucusu, Otomatik veya Kapalı moduna geçiş + TCP 853 gecikme (hız) testi.
- **Otomatik Video Akış Yakalama & Media3 ExoPlayer:** Web sayfalarındaki `M3U8 (HLS)`, `MP4`, `DASH`, `IPTV (M3U)` akışlarını otomatik algılar; reklamsız tam ekran oynatma, çözünürlük seçimi (`Otomatik / 1080p / 720p...`), hız kontrolü (`0.5x – 2.0x`), `-10s / +10s` sarma ve arka plan WebView durdurma sunar.
- **IPTV / M3U Oynatıcı:** Kendi `.m3u` / `.m3u8` listelerinizi kaydedin, kanalları gruplarına göre listeleyin ve doğrudan ExoPlayer ile izleyin.
- **Reklam Engelleyici & Gizlilik:** Bilinen reklam ve pop-up alan adlarını engeller; tek tıkla **`🧹`** geçmiş, çerez ve önbellek temizliği ile oturum bazlı **SSL Sertifika Uyarısı** sağlar.
- **Doğrudan APK İndirme & Kurulum:** Sistem geneli `http`/`https` (`ACTION_VIEW`) linklerini açar, `.apk` dosyalarını indirip doğrudan kurulum ekranını başlatır.
- **Otomatik Güncelleme Bildirimi & Tek Tıkla Güncelleme:** Açılışta (arka planda, engellemeden) ve **Hakkında (`ⓘ`) → Güncellemeleri Kontrol Et** bölümünden yeni GitHub sürümlerini denetler; yeni sürüm varsa APK'yı indirip tek tıkla günceller.

### Adım Adım Kullanım Kılavuzu
1. **Kurulum:** [Releases](https://github.com/edizdar/DizdarTvBrowser/releases/latest) sayfasından `DizdarTvBrowser-v1.0.0.apk` dosyasını indirip Android TV / cihazınıza kurun.
2. **Arama ve Gezinme:** Üst adres çubuğunda `OK` tuşuna basıp bir site adresi (`youtube.com`) veya Google arama kelimesi yazın ve **Ara / Git** ile açın.
3. **Sanal Fare İmleci:** Sayfa açıldığında yön tuşlarıyla sanal imleci hareket ettirin, `OK` ile tıklayın. Üst çubuğa dönmek için kumandadaki **`MENU`** tuşuna basın veya imleci en üste taşıyın.
4. **Yer İmleri:** Bulunduğunuz siteyi **`☆ / ★`** ile kaydedin; **`Yer İmleri`** butonundan hızlıca açın.
5. **Video Akışı Yakalama:** Bir sayfada video başlattığınızda sağ tarafta akış bildirimi belirir. **Sadece Videoyu Oynat** ile reklamsız Media3 ExoPlayer'a geçebilir veya üst çubuktaki **`▶ (n)`** butonundan tüm yakalanan yayınlara ulaşabilirsiniz.
6. **Özel DNS (Android 9+ — Root Gerekmez):** İlk kurulumda tek seferlik aşağıdaki ADB komutunu verin, ardından tarayıcı içindeki **`🛡 DNS`** panelinden tek tıkla DNS değiştirin:
   ```bash
   adb shell pm grant com.eroldizdar.dizdartvbrowser android.permission.WRITE_SECURE_SETTINGS
   ```
7. **Dil ve Güncelleme:** Üst çubuktan **`TR` / `EN`** geçişi yapabilir, **`ⓘ`** panelinden sürüm bilgisini görüntüleyip güncellemeleri kontrol edebilirsiniz.

### Kaynak Koddan Derleme
```bash
./gradlew assembleDebug
```
Oluşturulan APK yolu: `app/build/outputs/apk/debug/DizdarTvBrowser-v1.0.0.apk`

---

<a name="english"></a>
## English

**Dizdar TV Browser** is an ultra-lightweight, D-pad-first web browser built for Android TV, Google TV, Android Box, tablets, and phones—featuring a **built-in Private DNS (DNS-over-TLS)** manager, **M3U8 / MP4 / IPTV stream sniffer**, **Media3 ExoPlayer** fullscreen video player, and **one-click self-update** via GitHub Releases.

### Key Features
- **D-Pad Virtual Mouse Cursor:** Smooth remote-control pointer navigation, edge auto-scrolling, and `OK` clicking on any webpage.
- **Responsive UI & Bilingual Support (TR / EN):** Adaptive layout for TVs, tablets, and mobile screens with an instant `TR` / `EN` language switcher.
- **Built-in Private DNS (`🛡 DNS` — DNS-over-TLS):** One-click switching between **Cloudflare (`one.one.one.one`)**, **AdGuard DNS**, **Google Public DNS**, **Quad9**, **Cloudflare Security**, **Mullvad AdBlock DNS**, custom DoT hostnames, Automatic, or Off—plus live TCP port 853 latency testing.
- **Automatic Video Stream Sniffer & Media3 ExoPlayer:** Detects `M3U8 (HLS)`, `MP4`, `DASH`, and `IPTV (M3U)` streams automatically; provides ad-free fullscreen playback, video quality selector (`Auto / 1080p / 720p...`), playback speed (`0.5x – 2.0x`), `-10s / +10s` seek, and automatic background WebView pausing.
- **IPTV / M3U Player:** Save and manage `.m3u` / `.m3u8` playlists, browse channels by group, and play directly in ExoPlayer.
- **Ad Blocking & Privacy:** Blocks known ad/pop-up domains, includes one-click **`🧹`** history/cookies/cache cleanup, and session-scoped **SSL Certificate Warning** prompts.
- **Direct APK Download & Install:** Handles system-wide `http`/`https` (`ACTION_VIEW`) intents and downloads/installs `.apk` files directly.
- **Update Notification & Self-Update:** Checks GitHub Releases non-blockingly on startup and manually via **About (`ⓘ`) → Check for Updates**, with direct 1-click APK download and installation.

### Step-by-Step Usage Guide
1. **Install:** Download `DizdarTvBrowser-v1.0.0.apk` from the [Releases](https://github.com/edizdar/DizdarTvBrowser/releases/latest) page and install it on your Android TV or Android device.
2. **Search & Browse:** Press `OK` on the top address bar, enter a URL (`youtube.com`) or search query, and click **Search / Go**.
3. **Virtual Cursor:** Use your D-pad arrow keys to move the cursor and `OK` to click. Press **`MENU`** (or move cursor to the top edge) to return to the toolbar.
4. **Bookmarks:** Press **`☆ / ★`** to bookmark the current site and manage saved sites from **Bookmarks**.
5. **Stream Sniffing:** When a video starts on a webpage, a side prompt appears to open it ad-free in Media3 ExoPlayer. You can also reopen all detected streams from the **`▶ (n)`** toolbar button.
6. **Private DNS (Android 9+ — No Root Required):** Run this one-time ADB command, then switch DNS providers directly inside the **`🛡 DNS`** panel:
   ```bash
   adb shell pm grant com.eroldizdar.dizdartvbrowser android.permission.WRITE_SECURE_SETTINGS
   ```
7. **Language & Updates:** Switch between **`TR`** and **`EN`** anytime from the toolbar or start screen, and open **`ⓘ`** to view version info and check for updates.

### Build from Source
```bash
./gradlew assembleDebug
```
Generated APK: `app/build/outputs/apk/debug/DizdarTvBrowser-v1.0.0.apk`

---

## Geliştirici & Lisans / Developer & License

- **Geliştirici / Developer:** **Erol Dizdar**
- **Web Sitesi / Website:** [https://www.eroldizdar.tr](https://www.eroldizdar.tr)
- **Sürüm / Version:** `v1.0.0`
- **Lisans / License:** [MIT License](LICENSE)
