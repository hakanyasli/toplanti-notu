package com.hakan.toplantinotu

/** Sihirbazın adımları. "bar", site açıkken ekranın altında görünen kısa yazıdır. */
enum class Adim(val baslik: String, val yazi: String, val bar: String = "") {
    HOSGELDIN(
        "Merhaba! 👋",
        "Bu uygulama toplantını dinler.\nKonuşmaları yazıya çevirir.\nSonra sana toplantı notu hazırlatır.\n\nÖnce bir kerelik kurulum yapacağız.\nYaklaşık 5 dakika sürer.\n\n💰 Para istemez.\n💳 Kart istemez."
    ),
    AI_SEC(
        "Notunu kim yazsın?",
        "Birini seç. Üçünün de ücretsiz hesabı var.\nTelefonunda hangisi varsa ona bas.\nBilmiyorsan ChatGPT'ye bas."
    ),
    AI_KUR("", ""),
    DG_HESAP(
        "Ücretsiz hesap aç",
        "Konuşmanı yazıya çeviren sitenin adı Deepgram.\n\n1. Aşağıdaki SİTEYİ AÇ düğmesine bas.\n2. Sitede Google yazan kutuya bas.\n3. Gmail adresini seç.\n\nSitenin en altında ne yapacağın yazar. Yaptıkça YAPTIM'a bas.",
        "Google yazan kutuya bas. Sonra Gmail adresini seç."
    ),
    DG_SORU(
        "Soru sorarsa geç",
        "Site sana İngilizce sorular sorabilir.\n\nNe seçtiğin önemli değil. Herhangi birine bas ve devam et.\n\nSoru sormazsa YAPTIM'a bas.\n\n🚫 Kart bilgisi isterse GİRME.",
        "Soru sorarsa rastgele birini seç, geç. Kart bilgisi GİRME. Soru yoksa YAPTIM'a bas."
    ),
    DG_MENU(
        "API Keys yazısını bul",
        "Sitenin menüsünde API Keys yazısını bul ve bas.\nOkunuşu: ey-pi-ay kiiz. Anlamı: anahtarlar.\n\nMenüyü göremiyorsan köşedeki üç çizgiye ( ☰ ) bas.",
        "Menüde API Keys yazısına bas. Menü yoksa köşedeki ☰ işaretine bas."
    ),
    DG_YENI(
        "Yeni anahtar düğmesine bas",
        "Create a New API Key yazan düğmeye bas.\nAnlamı: yeni anahtar oluştur.",
        "Create a New API Key düğmesine bas."
    ),
    DG_ISIM(
        "İsim yaz, oluştur",
        "1. Boş kutuya şunu yaz: toplanti\n2. Başka hiçbir şeye dokunma.\n3. Create Key düğmesine bas.",
        "Boş kutuya toplanti yaz. Sonra Create Key düğmesine bas."
    ),
    DG_KOPYALA(
        "Uzun kodu kopyala",
        "Ekranda uzun bir kod çıkar.\nBu senin anahtarın.\n\nYanındaki iki üst üste kare işaretine bas. Kod kopyalanır.\n\n⚠️ Pencereyi kapatmadan önce kopyala. Bu kod bir daha gösterilmez.",
        "Uzun kodun yanındaki kopyala işaretine bas. Pencereyi kopyalamadan KAPATMA."
    ),
    YAPISTIR(
        "Şimdi yapıştır",
        "Aşağıdaki büyük YAPIŞTIR düğmesine bas.\nGerisini ben yaparım."
    ),
    MIKROFON(
        "Mikrofona izin ver",
        "Seni duyabilmem için izin gerekiyor.\n\nİZİN VER düğmesine bas.\nTelefon sorunca \"Uygulamayı kullanırken\" yazısına bas.\nBildirim sorarsa \"İzin ver\"e bas."
    ),
    HAZIR("Bitti! 🎉", "");

    val sitede get() = bar.isNotEmpty()
    companion object {
        fun of(i: Int) = values()[i.coerceIn(0, values().size - 1)]
    }
}
