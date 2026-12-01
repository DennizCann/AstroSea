# Kullanım ölçümleri

Mevcut Firebase Analytics SDK'sı kullanılır; yeni Firestore yazımı, Cloud Function veya BigQuery bağlantısı eklenmez. Bu olaylar yeni Android sürümü kurulduktan sonra oluşur; geçmiş kullanımlar geriye dönük doldurulmaz.

| Olay | Anlamı | Parametre |
| --- | --- | --- |
| `feature_opened` | Ana ekran, profil, burç, doğum haritası, motivasyon, kart anlamı, bildirim ve açılım kategorilerine giriş | `feature_name` |
| `spread_opened` | Bir açılım ekranına giriş | `spread_id` |
| `reading_requested` | Yeni yorum için sunucu isteği gönderilmesi | `spread_id` |
| `reading_succeeded` | Sunucudan boş olmayan yorum yanıtı alınması | `spread_id` |
| `reading_failed` | Sunucu isteğinin hata vermesi veya boş yanıt dönmesi | `spread_id` |
| `reading_cancelled` | Uygulamadaki bekleyen isteğin iptal edilmesi; sunucunun işlemediğini kanıtlamaz | `spread_id` |
| `reading_viewed` | Hazır yorumun ekranda gösterilmesi; kayıtlı yorumların tekrar açılışı da dahildir | `spread_id` |
| `reading_details_opened` | Devamını oku ile detayların açılması | `spread_id` |
| `reward_ad_shown` | Ödüllü reklam gerçekten ekrana geldi | — |
| `reward_ad_result` | Reklam tamamlandı (`completed`), ödülsüz kapatıldı (`dismissed`) veya gösterilemedi (`show_failed`) | `result` |
| `premium_opened` | Premium ekranına giriş | `entry_source` |
| `premium_checkout_started` | Adapty satın alma akışı başlatıldı; satın alma niyeti | `entry_source`, `plan` |
| `premium_checkout_result` | Satın alma SDK sonucu: `success`, `cancelled`, `pending`, `failed` | `entry_source`, `plan`, `result` |

Her olayda `app_build_type` (`debug` / `release`) bulunur. Gerçek kullanıcı raporlarında `release` filtresi kullanın. SDK sonucu, muhasebeleşmiş gelir veya sunucuda doğrulanmış üyelik anlamına gelmez; gelir raporlarında Play/Adapty esas alınır. Geri yüklenen üyelik satın alma olayı sayılmaz. `reading_viewed` okunma süresini veya metnin gerçekten okunduğunu kanıtlamaz.

Ekran olayları yeniden çizimlerde sayılmaz; açılım/yorum/Premium görüntülemeleri ekran döndürmede tekrar sayılmaz. Detayları tekrar açmak ayrı bir etkileşimdir. Yeni yorum sayısı için `reading_succeeded`, yeniden görüntülemeler için `reading_viewed` kullanılır.

## Panelde bir kez yapılacak ayar

Firebase projesinin bağlı olduğu Google Analytics mülkünde **Yönetici → Veri görüntüleme → Özel tanımlar → Özel boyut oluştur** bölümünden aşağıdaki olay kapsamlı boyutları tanımlayın. Olay parametresi alanına değerleri aynen yazın:

- Açılım: `spread_id`
- Özellik: `feature_name`
- Premium giriş kaynağı: `entry_source`
- Plan: `plan`
- Sonuç: `result`
- Uygulama derlemesi: `app_build_type`

Bu panel ayarı kodla yapılmadı. Olay toplamları özel tanımlardan bağımsız toplanır; parametreye göre standart rapor/keşif kırılımı için tanımlar gerekir. `entry_source`: `home`, `profile`, `more`, `reading`, `introduction`, `automatic_home`, `other`. `plan`: `weekly`, `monthly`, `yearly`, `other`. Açılım kimlikleri sunucudaki 13 katalog kimliğiyle aynıdır.

Firebase Analytics DebugView ile geliştirme cihazındaki olaylar kontrol edilebilir. Ardından Keşifler'de olay adı, açılım/özellik ve olay sayısı / toplam kullanıcı sayısıyla rapor oluşturulabilir. Raporların işlenmesi anlık olmayabilir.

Eklediğimiz özel parametrelerde ad, e-posta, hesap kimliği, doğum bilgisi, kart/yorum metni, ham hata mesajı, alışveriş makbuzu veya navigasyon argümanı gönderilmez. Yeni sürümde Analytics otomatik olayları ve bu özel olaylar başlangıçta kapalıdır. Kullanıcı Profil > Gizlilik tercihleri > Kullanım analizi seçeneğini açarsa ölçüm başlar; kapattığında yeni ölçüm durur ve cihazdaki Analytics verisi sıfırlanır. Bu sıfırlama sunucudaki geçmiş verileri silmez. Reklam amaçlı Analytics depolama ve kişiselleştirme izinleri verilmez. UMP reklam tercihleri ayrıdır. Bu nedenle raporlar yalnızca izin veren kurulumları temsil eder. Yayın öncesi mevcut gizlilik beyanının uygulama etkileşimi/analiz kullanımını kapsadığı doğrulanmalıdır.
