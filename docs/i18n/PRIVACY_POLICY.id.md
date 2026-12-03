# PlumbArc — Kebijakan Privasi

**Terakhir Diperbarui:** 2026-12-03 · **ID Paket:** `io.appfactory.plumbarc`

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Instrumen Offline Pertama
Seluruh pembacaan kemiringan akselerometer, kalibrasi 2-titik, offset tare relatif, perhitungan miter/tangga/rampa ADA, serta catatan buku permukaan berjalan **100% secara lokal di perangkat Anda**.

## 2. Tanpa Iklan & Tanpa Pelacak
PlumbArc tidak mengandung **SDK periklanan**, **analitik perilaku**, maupun **pustaka pelacakan pihak ketiga**.

## 3. Mode Offline Open Source (Varian `foss`)
Build open source `foss` (didistribusikan di F-Droid, IzzyOnDroid, dan GitHub Releases) menyatakan **nol izin `INTERNET`**. Catatan permukaan tersimpan, offset kalibrasi, dan cadangan JSON tetap berada secara eksklusif di penyimpanan lokal perangkat.

## 4. Sinkronisasi Cloud & AI Opsional (Varian `play`)
Masuk ke akun sepenuhnya opsional. Jika Anda memilih masuk dengan Google atau Email & Kata Sandi di build Google Play, hanya buku catatan permukaan dan offset kalibrasi Anda yang disinkronkan ke ruang kerja cloud PlumbArc yang terisolasi (database Firestore `plumb-arc`). Anda dapat keluar dengan satu ketukan atau menghapus permanen akun cloud beserta data tersinkronisasi kapan saja dari **Pengaturan**. Pemecah masalah Gemini AI opsional hanya mengirim parameter kueri saat Anda menjalankannya secara eksplisit.

## 5. Kontrol Penyimpanan Lokal & Portabilitas Data
Anda memiliki kendali penuh atas data Anda setiap saat:
- Ekspor catatan permukaan dan kalibrasi sebagai cadangan JSON lokal atau lembar spesifikasi PDF/PNG siap cetak langsung dari aplikasi.
- Hapus file cache ekspor sementara dengan satu ketukan di **Pengaturan**.
- Hapus permanen akun cloud Anda langsung dari dalam aplikasi.

## 6. Penafian Bengkel & Kode Bangunan
PlumbArc adalah alat referensi tata letak bengkel dan lapangan. Selalu verifikasi kalibrasi sensor terhadap waterpas fisik acuan dan pastikan kode bangunan IRC/ADA setempat sebelum memotong struktur atau pemasangan permanen.
