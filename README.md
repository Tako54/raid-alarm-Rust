# Rust+ Raid Alarm

Rust+ bildirimi gelince telefonun **alarm ses seviyesinde** siren çalan küçük Android uygulaması.
Ses, sen durdurana kadar (en fazla 10 dk) döngüde çalar; kilit ekranında büyük kırmızı **DURDUR** ekranı açılır.

## APK'yi almak

Bu repo GitHub'a gönderildiğinde GitHub Actions APK'yi kendisi derler:

- **Releases → latest → RaidAlarm.apk** (telefondan en kolayı)
- ya da **Actions → son çalışma → Artifacts → RaidAlarm-apk**

## Kurulum (telefonda)

1. APK'yi kur ("bilinmeyen kaynaklara izin ver" isteyebilir).
2. Uygulamayı aç, butonlara sırayla bas:
   1. Bildirim erişimi ver → Raid Alarm'ı aç
   2. Pil kısıtlamasını kaldır
   3. Uygulama ayarları → Xiaomi'de **Otomatik başlatma** aç, **Kilit ekranında göster** ve **Arka planda açılır pencere** izinlerini ver
   4. (Android 14+) Tam ekran alarm izni
3. **Alarmı test et** ile sesi dene.
4. Oyunda sensörü tetikle. "Son görülen Rust+ bildirimi" satırında bildirim görünmeli.

## Ayarlar

- **Anahtar kelime**: Boşsa Rust+'tan gelen her bildirimde çalar. Sadece raid için çalsın istiyorsan Smart Alarm'a yazdığın kelimeyi gir (ör. `RAID`).
- **Siren sesi**: Kapalıysa telefonun varsayılan alarm sesi çalar. İkisi de alarm ses akışını kullanır.

## Durdurma

Bildirimdeki **DURDUR**, açılan kırmızı ekrandaki buton ya da ses tuşları.
