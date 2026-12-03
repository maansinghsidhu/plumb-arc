# PlumbArc — Política de Privacidade

**Última atualização:** 2026-12-03 · **ID do pacote:** `io.appfactory.plumbarc`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | **Português (Brasil)** | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Instrumento offline em primeiro lugar
Todas as leituras do acelerômetro, calibrações de 2 pontos, deslocamentos de tara relativa, cálculos de meia-esquadria/escadas/rampas ADA e registros do diário são processados **100% localmente no seu dispositivo**.

## 2. Zero anúncios e zero rastreadores
O PlumbArc não contém **SDKs de publicidade**, **análises comportamentais** nem **bibliotecas de rastreamento de terceiros**.

## 3. Modo open source offline (variante `foss`)
A compilação aberta `foss` (distribuída no F-Droid, IzzyOnDroid e GitHub Releases) declara **zero permissão `INTERNET`**. Registros salvos, calibrações e backups JSON permanecem exclusivamente no armazenamento local do aparelho.

## 4. Sincronização na nuvem e IA opcionais (variante `play`)
O login é estritamente opcional. Se você optar por entrar com Google ou e-mail e senha na versão Google Play, apenas seu diário de superfícies e calibração são sincronizados no espaço isolado do PlumbArc (banco Firestore `plumb-arc`). Você pode sair com um toque ou excluir permanentemente sua conta e dados da nuvem a qualquer momento em **Ajustes**. A solução de problemas opcional com Gemini AI só envia os parâmetros da consulta quando acionada explicitamente.

## 5. Controle local e portabilidade de dados
Você tem controle total sobre seus dados o tempo todo:
- Exporte um backup JSON local ou fichas técnicas imprimíveis em PDF/PNG diretamente pelo app.
- Limpe arquivos temporários do cache de exportação com um toque em **Ajustes**.
- Exclua permanentemente sua conta na nuvem diretamente no aplicativo.

## 6. Aviso de oficina e normas
O PlumbArc é uma ferramenta de referência para oficina e obra. Sempre confirme a calibração com um nível físico e verifique as normas locais IRC/ADA antes de cortes estruturais.
