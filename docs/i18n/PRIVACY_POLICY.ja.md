# PlumbArc — プライバシーポリシー

**最終更新日:** 2026-12-03 · **パッケージ ID:** `io.appfactory.plumbarc`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. オフライン優先の計測器
すべての加速度センサー読み取り、2点校正、相対ゼロ（風袋）オフセット、留め切り・階段・ADA スロープ計算、および記録帳データは **100% お使いの端末内でローカル処理** されます。

## 2. 広告ゼロ・トラッカーゼロ
PlumbArc には **広告 SDK**、**行動分析**、**サードパーティ製トラッキングライブラリ** は一切含まれていません。

## 3. オープンソース・オフラインモード（`foss` 版）
F-Droid、IzzyOnDroid、GitHub Releases で配布されるオープンソースの `foss` ビルドは **`INTERNET` 権限を一切宣言しません**。保存された角度ログ、校正値、JSON バックアップは端末のローカルストレージのみに保持されます。

## 4. 任意のクラウド同期と AI（`play` 版）
アカウントへのログインは完全に任意です。Google Play 版で Google またはメールアドレスでログインした場合、角度記録帳と校正オフセットのみが隔離された PlumbArc クラウド領域（`plumb-arc` Firestore データベース）に同期されます。**設定** からいつでも1タップでログアウト、またはクラウドアカウントと同期データを完全削除できます。Play 版の任意機能である Gemini AI トラブルシューターは、明示的に実行したときのみ計算パラメータを送信します。

## 5. ローカル保存の制御とデータ可搬性
お客様は常に自身のデータを完全に管理できます：
- ローカル JSON バックアップや印刷可能な PDF / PNG 仕様書をアプリから直接出力できます。
- **設定** から1タップで一時エクスポートキャッシュを削除できます。
- アプリ内から直接クラウドアカウントを完全削除できます。

## 6. 作業および建築基準に関する免責事項
PlumbArc は工房および現場レイアウト用の参考ツールです。構造材の切断や本施工の前には、必ず物理的な基準水準器でセンサー校正を確認し、地域の建築基準（IRC / ADA 等）をご確認のうえ作業してください。
