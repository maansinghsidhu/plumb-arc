# PlumbArc — Informativa sulla privacy

**Ultimo aggiornamento:** 2026-12-03 · **ID pacchetto:** `io.appfactory.plumbarc`

> **Lingue:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | **Italiano** | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Strumento offline prima di tutto
Tutte le letture dell'accelerometro, calibrazioni a 2 punti, tare relative, calcoli di taglio/scale/rampe ADA e voci del registro operano **al 100% localmente sul tuo dispositivo**.

## 2. Zero pubblicità e zero tracciamento
PlumbArc non include **SDK pubblicitari**, **analisi comportamentali** né **librerie di tracciamento di terze parti**.

## 3. Modalità Open Source offline (variante `foss`)
La build open source `foss` (distribuita su F-Droid, IzzyOnDroid e GitHub Releases) dichiara **zero permessi `INTERNET`**. I registri salvati, le calibrazioni e i backup JSON restano esclusivamente nella memoria locale del dispositivo.

## 4. Sincronizzazione cloud e IA opzionali (variante `play`)
L'accesso è strettamente facoltativo. Se scegli di accedere con Google o email nella versione Google Play, solo il registro superfici e gli offset di calibrazione vengono sincronizzati nel tuo spazio cloud isolato PlumbArc (database Firestore `plumb-arc`). Puoi uscire con un tocco o eliminare definitivamente account e dati cloud in qualsiasi momento dalle **Impostazioni**. L'assistenza Gemini AI opzionale invia i parametri solo quando viene avviata esplicitamente.

## 5. Controllo locale e portabilità dei dati
Hai il pieno controllo dei tuoi dati in ogni momento:
- Esporta un backup JSON locale o schede tecniche PDF/PNG stampabili direttamente dall'app.
- Svuota i file temporanei nella cache con un tocco dalle **Impostazioni**.
- Elimina definitivamente il tuo account cloud direttamente dall'app.

## 6. Avviso tecnico per cantiere
PlumbArc è uno strumento di riferimento per laboratorio e cantiere. Verifica sempre la calibrazione con una livella fisica e controlla le normative locali IRC/ADA prima di effettuare tagli strutturali.
