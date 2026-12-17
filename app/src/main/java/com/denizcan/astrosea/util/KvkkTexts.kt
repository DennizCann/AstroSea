package com.denizcan.astrosea.util

import androidx.compose.runtime.Composable

/**
 * KVKK (Kişisel Verilerin Korunması Kanunu) metinleri
 * Uygulama diline göre Türkçe veya İngilizce metin döndürür
 */
object KvkkTexts {
    
    @Composable
    fun getTitle(): String {
        return if (isAppTurkish()) {
            "ASTROSEA KİŞİSEL VERİLERİN KORUNMASI VE İŞLENMESİ AYDINLATMA METNİ"
        } else {
            "ASTROSEA PRIVACY POLICY AND CLARIFICATION TEXT"
        }
    }
    
    @Composable
    fun getShortTitle(): String {
        return if (isAppTurkish()) {
            "KVKK Aydınlatma Metni"
        } else {
            "Privacy Policy"
        }
    }
    
    @Composable
    fun getConsentText(): String {
        return if (isAppTurkish()) {
            "KVKK Aydınlatma Metni'ni okudum"
        } else {
            "I have read the Privacy Notice"
        }
    }
    
    @Composable
    fun getFullText(): String {
        return if (isAppTurkish()) TURKISH_TEXT else ENGLISH_TEXT
    }
    
    @Composable
    private fun isAppTurkish(): Boolean = LanguageManager.isAppTurkish()
    
    fun isDeviceTurkishLocale(): Boolean = LanguageManager.isAppTurkish()
    
    fun getFullTextNonComposable(): String {
        return if (isDeviceTurkishLocale()) TURKISH_TEXT else ENGLISH_TEXT
    }
    
    fun getTitleNonComposable(): String {
        return if (isDeviceTurkishLocale()) {
            "ASTROSEA KİŞİSEL VERİLERİN KORUNMASI VE İŞLENMESİ AYDINLATMA METNİ"
        } else {
            "ASTROSEA PRIVACY POLICY AND CLARIFICATION TEXT"
        }
    }
    
    private const val TURKISH_TEXT = """
ASTROSEA KİŞİSEL VERİLERİN İŞLENMESİ AYDINLATMA METNİ

Son güncelleme: 15.12.2026

1. Veri sorumlusu ve iletişim
AstroSea uygulamasının veri sorumlusu bireysel geliştirici Deniz Can Demir’dir. Kişisel veri talepleri ve sorularınız için: astrosea777@gmail.com.

2. İşlenen veriler ve amaçları
• Hesap: E-posta, Firebase kullanıcı kimliği ve giriş yöntemi; Google ile girişte ayrıca Google’ın sağladığı ad ve profil fotoğrafı bağlantısı. Amaç hesabınızı oluşturmak, giriş ve hesap güvenliğini sağlamaktır. E-posta/parola girişinde parola Firebase Authentication tarafından işlenir; uygulama parolanızı profil veritabanına veya cihaz tercihlerine kaydetmez. “E-postamı hatırla” yalnızca e-postayı hatırlar.
• Profil: Girdiğiniz ad/soyad, doğum tarihi, doğum saati ve doğum yeri (şehir/ülke). Doğum bilgileri burç ve doğum haritası özelliklerinde kullanılır; tarot yorumu üretmek için OpenAI’ye gönderilmez. Burç hesabı için OpenAI’ye yalnızca doğrulanmış şehir ve ülke adı gönderilir. İsteğe ad, hesap kimliği, doğum tarihi veya saati eklenmez. Burçlar cihazda hesaplanır. Güneş, yükselen ve Ay burçları, diğer cihazlarınızda da gösterilebilmesi için profilinizde saklanır. Doğum yeri, GPS ile alınan güncel konum değildir.
• Yorumlar: Açılım türü, seçilen kartlar/konumları ve dil; yorum oluşturmak ve yeniden görüntülemek için kullanılır. Sunucu hesap kimliğini günlük kullanım sınırını denetlemek için işler. OpenAI’ye iletilen güncel yorum isteğine ad, e-posta veya doğum bilgileri eklenmez. Bir yorumu bildirirseniz yorum metni, seçtiğiniz neden, varsa yazdığınız açıklama ve bildirim zamanı inceleme için hesabınıza bağlı özel bir kayıtta saklanır.
• Üyelik: Ürün, satın alma ve abonelik durumu ile hesap kimliği; Google Play ve Adapty üzerinden Premium erişimi doğrulamak, satın alma ve geri yüklemeyi yönetmek için işlenir. Kredi kartı bilgilerini uygulama toplamaz.
• Teknik veriler: Ağ bağlantısı ve güvenlik kayıtları; Firebase ve reklam sağlayıcıları IP adresi ve cihaz bilgilerini hizmet güvenliği ve kötüye kullanımı önlemek için işleyebilir.
• İsteğe bağlı kullanım analizi: Profilde ayrıca açarsanız Google Analytics for Firebase; ekran/açılım kullanımı, yorum ve satın alma akışı olayları, cihaz bilgileri ve uygulama örneği kimliğini işler. Bu özel olaylara ad, e-posta, hesap kimliği, doğum bilgisi veya yorum metni eklenmez. Analytics IP adreslerini kaydetmez veya saklamaz; bunun diğer sağlayıcıların IP işlemediği anlamına gelmediğine dikkat edin.
• Bildirimler: Günlük hatırlatma tercihleriniz ve uygulama içi bildirimler. Premium tanıtım bildirimleri, Profilde bu hesap ve cihaz için ayrıca açmanız halinde gönderilir; Android bildirim izni de gereklidir.

3. Yöntem ve hukuki sebepler
Veriler uygulamadaki formlar, giriş/satın alma işlemleri ve ilgili hizmetlerin yazılım bileşenleri üzerinden elektronik olarak toplanır. Talep ettiğiniz hesap, yorum ve abonelik işlemleri sözleşmenin kurulması/ifası; gerekli güvenlik işlemleri temel haklarınıza zarar vermeyen meşru menfaat; uygulanabilir yasal kayıt ve resmi talepler hukuki yükümlülük sebepleriyle işlenir. İsteğe bağlı kullanım analizi ve Premium tanıtım bildirimleri ayrı açık rıza tercihlerine bağlıdır. Reddetmek uygulamanın kullanımını engellemez. Aydınlatma metnini okumak bu tercihlere veya reklam kişiselleştirmesine izin vermek değildir.

4. Alıcılar ve yurt dışı işleme
Firebase Authentication/Firestore/Cloud Functions hesap, profil ve güvenli sunucu işlemlerini; Google Play ile Adapty satın alma/üyelik işlemlerini; OpenAI yorum üretimini ve şehir koordinatları için konum sorgusunu; Google Analytics for Firebase izin verdiğiniz analizleri; Google AdMob ve UMP ödüllü reklamları ve reklam gizlilik tercihlerini sağlar. Veriler ilgili amaçla bu sağlayıcılara iletilebilir ve Türkiye dışındaki altyapılarda işlenebilir. Kanunen yetkili kurumlarla yalnızca hukuki şartlar çerçevesinde paylaşılabilir. Yurt dışı aktarımlar KVKK madde 9’daki aktarım koşullarına tabidir; bu metnin okunması aktarım güvencelerinin yerine geçmez.

5. Reklamlar ve tercihleri değiştirme
Ödüllü reklamlar isteğe bağlıdır. AdMob; IP’den yaklaşık konum, cihaz/reklam kimlikleri, reklam etkileşimi ve tanılama verilerini işleyebilir. AstroSea profilinizi veya yorum metninizi reklam isteğine eklemez. Gerekli bölgelerde Google UMP formu sunulur; gerektiğinde Profilde “Reklam gizlilik tercihleri” bağlantısı görünür. Kullanım analizi ve Premium tanıtım tercihleriniz Profilde başlangıçta kapalıdır, ayrı ayrı ve anında değiştirilebilir. Analiz tercihi bu kuruluma, tanıtım tercihi bu hesap ve cihaza aittir. Analizi kapatmak yeni ölçümü durdurur; önceki sunucu kayıtlarının silinmesi için ayrıca talepte bulunabilirsiniz.

6. Saklama ve silme
Profil ve hesaba bağlı Firestore kayıtları hesabınız kullanıldığı sürece tutulur; Profil > Hesabı Sil veya https://astrosea-3de22.web.app/account-deletion.html üzerinden silinebilir. Bu işlem Firebase hesabını ve o hesaba bağlı Firestore verilerini siler. Sağlayıcıların ayrı güvenlik, analiz ve ödeme kayıtları aynı işlemle otomatik silinmez; bunlara ilişkin silme talepleri için bizimle iletişime geçebilirsiniz. Hukuken tutulması gereken ödeme/güvenlik kayıtları ilgili zorunluluk süresince saklanabilir. Hesap silme Google Play aboneliğinizi iptal etmez; aboneliği Google Play’den ayrıca iptal etmelisiniz.

7. Haklarınız ve başvuru
KVKK madde 11 kapsamında verilerinizin işlenip işlenmediğini öğrenme, bilgi isteme, amacını ve amaca uygun kullanımını öğrenme, yurt içi/dışı alıcıları öğrenme, yanlış/eksik verileri düzelttirme, şartları varsa silme/yok etme, bu işlemlerin alıcılara bildirilmesini isteme, yalnızca otomatik analiz sonucunda aleyhinize doğan sonuca itiraz ve kanuna aykırı işleme nedeniyle zararın giderilmesini isteme haklarınız vardır. Taleplerinizi astrosea777@gmail.com adresine iletebilirsiniz. Kimlik doğrulama için yalnızca gerekli bilgiler istenir; başvurular en geç 30 gün içinde yanıtlanır.
"""

    private const val ENGLISH_TEXT = """
ASTROSEA PRIVACY NOTICE

Last updated: December 15, 2026

1. Controller and contact
The controller of personal data for AstroSea is individual developer Deniz Can Demir. Contact for privacy requests and questions: astrosea777@gmail.com.

2. Data and purposes
• Account: Email, Firebase user ID and sign-in method; Google sign-in also provides a name and profile photo URL. These support account creation, sign-in and account security. Email/password authentication is handled by Firebase Authentication; the app does not save passwords in its profile database or device preferences. “Remember my email” remembers only the email.
• Profile: Name/surname, birth date, birth time and birthplace (city/country) entered by you. Birth details support horoscope and birth-chart features and are not sent to OpenAI for tarot interpretation. To look up a location for zodiac calculations, OpenAI receives only the verified city and country names. The request contains no name, account identifier, birth date or birth time. Zodiac calculations run on your device. Your Sun, Rising and Moon signs are saved in your profile so you can see them on your other devices. Birthplace is not your current GPS location.
• Readings: Spread type, selected cards/positions and language support interpretation and viewing saved readings. The server uses the account ID to enforce daily limits. The current OpenAI reading request does not include your name, email or birth details. If you report a reading, its text, your selected reason, any explanation you provide, and the report time are stored in a private record linked to your account for review.
• Membership: Product, purchase/subscription status and account ID support Premium verification, purchases and restores through Google Play and Adapty. The app does not collect payment card details.
• Technical data: Network and security records; Firebase and advertising providers may process IP addresses and device information to secure services and prevent abuse.
• Optional usage analytics: If separately enabled in Profile, Google Analytics for Firebase processes screen/spread usage, reading and purchase-flow events, device information and an app instance identifier. Our custom events do not include names, emails, account IDs, birth details or reading text. Analytics does not log or store IP addresses; other providers may still process IP addresses.
• Notifications: Daily reminder preferences and in-app notification history. Premium promotion notifications require a separate choice for this account on this device and Android notification permission.

3. Collection and legal grounds
Data is collected electronically through app forms, sign-in/purchase operations and service software components. Requested account, reading and subscription operations rely on establishing/performing the service contract; necessary security processing relies on legitimate interests that do not override your rights; applicable legal records and official requests rely on legal obligations. Optional usage analytics and Premium promotion notifications require separate consent choices. Declining does not prevent app use. Reading this notice does not grant these permissions or consent to personalised ads.

4. Recipients and processing abroad
Firebase Authentication/Firestore/Cloud Functions provide account, profile and secure server services; Google Play and Adapty provide purchase/membership services; OpenAI generates readings and supplies city coordinates; Google Analytics for Firebase handles permitted analytics; Google AdMob and UMP provide rewarded ads and ad privacy choices. Data may be transmitted to these providers for the corresponding purpose and processed outside Türkiye. Legally authorised authorities may receive data where legal conditions apply. International transfers are subject to Article 9 of the Turkish Personal Data Protection Law; reading this notice does not replace the required transfer safeguards.

5. Ads and changing choices
Rewarded ads are optional. AdMob may process approximate location derived from IP, device/advertising identifiers, ad interactions and diagnostics. AstroSea does not add your profile or reading text to ad requests. Google UMP forms appear where required; the Profile page provides “Ad privacy choices” when applicable. Usage analytics and Premium promotions are off by default and can be changed independently and immediately in Profile. Analytics choice applies to this installation; promotion choice applies to this account on this device. Disabling analytics stops new measurement; contact us separately to request erasure of previous server records.

6. Retention and deletion
Profile and account-linked Firestore records are kept while your account is in use. Delete your account via Profile > Delete Account or https://astrosea-3de22.web.app/account-deletion.html. This deletes the Firebase account and associated Firestore data. Separate provider security, analytics and payment records are not automatically erased by the same operation; contact us for related erasure requests. Legally required payment/security records may be retained for the relevant mandatory period. Account deletion does not cancel a Google Play subscription; cancel it separately in Google Play.

7. Rights and requests
Under Article 11 of Turkish Law No. 6698 you may learn whether data is processed, request information, learn processing purposes and appropriate use, learn domestic/international recipients, request correction, erasure/destruction where conditions apply and notification of those actions to recipients, object to an adverse result based exclusively on automated analysis, and seek compensation for unlawful processing. Send requests to astrosea777@gmail.com. Only information necessary to verify identity is requested; requests are answered within 30 days. Other rights available under applicable local law are unaffected.
"""
}
