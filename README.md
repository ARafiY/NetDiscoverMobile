# NetDiscover Mobile

Kali Linux'taki `netdiscover` aracından esinlenilerek **Kotlin + Jetpack Compose** ile geliştirilmiş, **root gerektirmeyen** Android yerel ağ (LAN) keşif ve port tarama uygulaması.

## Özellikler

- **Otomatik Alt Ağ & Ağ Geçidi Tespiti**: Bağlı olunan Wi-Fi/Ethernet ağının IPv4 adresi, CIDR aralığı ve router (gateway) bilgisini otomatik algılar; özel CIDR aralığı girilebilir.
- **Paralel Aktif Ağ Taraması**: 48 eşzamanlı coroutine ile ICMP ping + güvenlik duvarı arkasındaki cihazlar için hızlı TCP port yoklama (`80, 443, 22, 445, 135, 8080, 62078`), gecikme (`ms`) ölçümü ve reverse DNS hostname çözümlemesi.
- **mDNS (Bonjour) & UPnP/SSDP Keşfi**: Android `NsdManager` ve `239.255.255.250:1900` multicast `M-SEARCH` paketleriyle yerel ağ servislerini tespit eder.
- **MAC / OUI Üretici Eşleştirme**: Android 9 ve altında `/proc/net/arp` ve `ip neigh` üzerinden MAC adreslerini okuyup yerleşik OUI veritabanıyla üretici bilgisini gösterir; ayrıca manuel OUI/MAC sorgulama aracı içerir.
- **Cihaz Bazlı TCP Port Tarayıcı**: Seçilen cihazda yaygın 27 TCP portunu (SSH, HTTP/HTTPS, SMB, RDP, MySQL, PostgreSQL, VNC, Redis, MQTT vb.) tarar ve desteklenen servislerde banner bilgisi çeker.

> **Android 10+ Notu**: Android 10 ve sonrasında SELinux kısıtlamaları nedeniyle root olmayan uygulamaların `/proc/net/arp` tablosunu okumasına sistem izin vermez. Bu cihazlarda keşif işlemi ICMP, TCP, mDNS ve UPnP/SSDP üzerinden çalışır.

## Gereksinimler

- Android Studio Ladybug+ veya JDK 17+ / Gradle 8.8
- Android SDK 35 (`minSdk 24`, `targetSdk 35`)

## Derleme ve Test

```bash
./gradlew testDebugUnitTest assembleDebug
# veya sistemde kurulu Gradle ile:
gradle testDebugUnitTest assembleDebug
```
