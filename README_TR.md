# mont01 - Android başlangıç projesi

Bu, Arduino Uno R3 + HC-05 için ilk prototip kaynak kodudur.

## İlk sürümde olanlar
- Eşleştirilmiş HC-05 modülüne Bluetooth Classic SPP bağlantısı
- Türkçe konuşma tanıma (Android'in konuşma tanıma hizmeti)
- Android TTS ile Türkçe sesli cevap (kurulu ses motorunun sunduğu sese bağlı)
- "13. pini yak/aç" ve "13. pini kapat/söndür" komutları
- PIN13_ON / PIN13_OFF satırlarını HC-05 üzerinden gönderme

## Önemli: Arduino koduyla protokol eşleşmesi
Telefon `PIN13_ON` ve `PIN13_OFF` gönderir. Arduino örneği:

```cpp
#include <SoftwareSerial.h>
SoftwareSerial BT(10, 11); // Arduino RX, TX

void setup() {
  pinMode(13, OUTPUT);
  BT.begin(9600);
}
void loop() {
  if (BT.available()) {
    String cmd = BT.readStringUntil('\n');
    cmd.trim();
    if (cmd == "PIN13_ON") digitalWrite(13, HIGH);
    if (cmd == "PIN13_OFF") digitalWrite(13, LOW);
  }
}
```

HC-05 bağlantısı: VCC (regülatörlü breakout kartıysa 5V), GND, TXD -> D10,
D11 -> direnç bölücü -> RXD. HC-05 RXD girişine Arduino'nun 5V TX sinyalini
doğrudan bağlamayın. Modül kartınızın gerilim gereksinimini satıcı/veri sayfasından doğrulayın.

## Derleme
Android Studio'da bu klasörü açıp Gradle senkronizasyonu yapın. Android SDK 35 ve
JDK 17 gerekir. Sonra Build > Build APK(s).

## Henüz olmayanlar
Bu prototip ChatGPT'ye bağlı değildir. Gerçek ChatGPT konuşması için ayrı bir
güvenli backend gerekir. OpenAI API anahtarını APK içine koymayın. Backend
kurulmadan "ChatGPT" özelliği çalışmaz. Uygulama şu anda telefonun konuşma tanıma
ve metin-okuma özelliklerini kullanır. Sürekli arka plan dinleme de bu sürümde yoktur.

## Güvenlik
İlk testte yalnızca LED gibi düşük riskli bir yük kullanın. Motor, ısıtıcı veya
yüksek akımlı devreleri doğrudan Arduino pininden sürmeyin. Mont içinde kullanmadan
önce tüm devreyi masa üzerinde test edin; batarya ve kabloları yalıtın ve çıkarılabilir
bir muhafaza kullanın.
