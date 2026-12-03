# PlumbArc — Política de Privacidad

**Última actualización:** 2026-12-03 · **ID de paquete:** `io.appfactory.plumbarc`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | **Español** | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Instrumento local sin conexión
Todas las lecturas del acelerómetro, calibraciones de 2 puntos, desfases de tara relativa, cálculos de ingletes/escaleras/rampas ADA y registros de superficie se procesan **100% localmente en tu dispositivo**.

## 2. Cero anuncios y cero rastreadores
PlumbArc no contiene **SDKs publicitarios**, **analíticas de comportamiento** ni **bibliotecas de seguimiento de terceros**.

## 3. Modo de código abierto sin conexión (variante `foss`)
La compilación abierta `foss` (distribuida en F-Droid, IzzyOnDroid y GitHub Releases) declara **cero permisos `INTERNET`**. Tus registros, calibraciones y copias JSON permanecen exclusivamente en el almacenamiento local del dispositivo.

## 4. Sincronización en la nube e IA opcionales (variante `play`)
El inicio de sesión es estrictamente opcional. Si eliges iniciar sesión con Google o correo y contraseña en la versión de Google Play, solo tu registro de superficies y calibración se sincronizan en tu espacio aislado de PlumbArc (base Firestore `plumb-arc`). Puedes cerrar sesión o eliminar permanentemente tu cuenta y copias en la nube en cualquier momento desde **Ajustes**. El asistente Gemini AI opcional solo envía los parámetros de consulta cuando lo ejecutas explícitamente.

## 5. Control local y portabilidad de datos
Tienes control total sobre tus datos en todo momento:
- Exporta un respaldo JSON local o fichas técnicas imprimibles en PDF/PNG directamente desde la app.
- Limpia la caché temporal de exportación con un toque en **Ajustes**.
- Elimina permanentemente tu cuenta en la nube desde la propia aplicación.

## 6. Aviso técnico y de normativa
PlumbArc es una herramienta de referencia para taller y obra. Verifica siempre la calibración con un nivel físico y confirma los códigos locales IRC/ADA antes de realizar cortes estructurales.
