# PlumbArc — 개인정보 처리방침

**최종 업데이트:** 2026-12-03 · **패키지 ID:** `io.appfactory.plumbarc`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 오프라인 우선 계측기
모든 가속도계 기울기 측정값, 2점 보정, 상대 영점(Tare) 오프셋, 마이터·계단·ADA 경사로 계산 및 표면 기록장 항목은 **100% 기기 내에서 로컬로 처리**됩니다.

## 2. 광고 및 추적기 제로
PlumbArc에는 **광고 SDK**, **행동 분석**, **타사 추적 라이브러리**가 전혀 포함되어 있지 않습니다.

## 3. 오픈소스 오프라인 모드 (`foss` 버전)
F-Droid, IzzyOnDroid, GitHub Releases를 통해 배포되는 오픈소스 `foss` 빌드는 **`INTERNET` 권한을 전혀 선언하지 않습니다**. 저장된 표면 기록, 보정 오프셋 및 JSON 백업은 기기의 로컬 저장소에만 보관됩니다.

## 4. 선택적 클라우드 동기화 및 AI (`play` 버전)
계정 로그인은 완전히 선택 사항입니다. Google Play 빌드에서 Google 또는 이메일/비밀번호로 로그인할 경우, 표면 기록장과 보정 오프셋만 격리된 PlumbArc 클라우드 작업 공간(`plumb-arc` Firestore 데이터베이스)에 동기화됩니다. **설정**에서 언제든지 원탭으로 로그아웃하거나 클라우드 계정 및 동기화된 데이터를 영구 삭제할 수 있습니다. Play 빌드의 선택적 Gemini AI 문제 해결 기능은 사용자가 명시적으로 실행할 때만 목공 질의 매개변수를 전송합니다.

## 5. 로컬 저장소 제어 및 데이터 이동성
언제든지 데이터를 완벽하게 제어할 수 있습니다:
- 앱에서 직접 로컬 JSON 백업 또는 인쇄 가능한 PDF/PNG 사양서를 내보낼 수 있습니다.
- **설정**에서 한 번의 탭으로 임시 내보내기 캐시 파일을 지울 수 있습니다.
- 앱 내부에서 직접 클라우드 계정을 영구 삭제할 수 있습니다.

## 6. 작업장 및 건축 규정 면책 고지
PlumbArc는 작업장 및 현장 레이아웃 참고용 도구입니다. 구조재를 절단하거나 영구 시공하기 전에 항상 물리적 기준 수평계로 센서 보정을 확인하고 현지 IRC/ADA 건축 규정을 준수하세요.
