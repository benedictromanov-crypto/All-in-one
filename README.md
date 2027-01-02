# All-in-One (Android)

Kotlin + Jetpack Compose utility toolkit scaffolded for the imported repository `benedictromanov-crypto/All-in-one`.

> **Import Note:** The original repository only contained a placeholder `README.md` (`# All-in-one`) with no source code, schemas, or APIs to migrate. This project provides a complete, working Android starter app ready to use or extend with your source code and specifications.

## Ferramentas
Catálogo com busca e categorias: calculadora e 18 calculadoras específicas, conversor, cronômetro, relógio mundial, lanterna, nível, contador, sorteios, QR Code, texto, cores, bases numéricas, romanos, hash, cofre, PDF e IA.

## Configuração do Firebase
Sem `google_app_id`, `google_api_key`, `project_id` e `default_web_client_id` em `app/src/main/res/values/`, o app abre no modo local (só ferramentas). Esses valores ficam no console do Firebase, em Configurações do projeto.

## Design & Motion Craft
Translated into native Jetpack Compose from the requested references:
- **taste-skill**: Restrained Obsidian/Alabaster studio palette, hairline glass edge refraction, asymmetric Bento hierarchy, `Space Grotesk` + `Plus Jakarta Sans` + `JetBrains Mono` typography.
- **transitions.dev**: Centralized `MotionTokens` (calibrated easing curves & springs), numeric rolling swaps, card resize springs, error shake, and system reduced-motion guard.
- **react-bits**: Native Compose `SpotlightBentoCard`, `ShinyText`, animated `BorderBeam`, `StaggeredEntrance`, and architectural `StudioDotBackground`.

## Tech Stack
- Kotlin, Jetpack Compose, Material 3, Navigation Compose
- DataStore Preferences (theme mode, haptics toggle, default converter category)
- Coil 2 (async local banner artwork)
- Gradle Kotlin DSL, AGP 9.1.1, compileSdk/targetSdk 36, minSdk 26