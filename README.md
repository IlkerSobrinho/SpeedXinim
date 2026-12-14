# 🦝 SpeedXinim

Um aplicativo Android **100% honesto, leve, open-source e sem efeito placebo** para ajudar qualquer pessoa a acompanhar a saúde do celular, auditar permissões reais e testar a velocidade da internet — guiado pelo mascote guaxinim **Xinim**!

---

## ✨ Recursos (v2.0 — Fase 1)

- 💨 **Respiro Honesto:** Leitura real de RAM, espaço livre, temperatura da bateria e atividade recente via `UsageStatsManager`, com explicação amigável sobre por que manter 70–85% da RAM em cache no Android é saudável.
- 🩺 **Check-up Real de Permissões:** Ignora apps desativados, separa apps do usuário dos apps do sistema/fabricante, lê apenas permissões efetivamente concedidas + 4 acessos especiais ativos (Acessibilidade, Notificações, Admin do dispositivo e Sobreposição) e permite marcar apps conhecidos como confiáveis.
- ⚡ **Turbo Internet Calibrado:** SpeedTest via Cloudflare CDN com requisição de warm-up, mediana de 5 pings, cálculo de Jitter, download/upload com streams paralelas e histórico salvo no Room.
- 🔄 **Atualizações pelo GitHub:** Verifica automaticamente novas Releases em `IlkerSobrinho/SpeedXinim` e baixa o APK atualizado.

---

## 🛠️ Stack Técnica

- **Kotlin + Jetpack Compose + Material 3**
- **MVVM + Repositories + Coroutines/Flow + Room + DataStore**
- **Android 8.0 (API 26) até Android 15 (API 35)**

---

## 🚀 Publicar novas versões (APK automático)

1. Atualize `versionCode` e `versionName` em `app/build.gradle.kts`.
2. Crie e envie uma tag:
   ```bash
   git tag v2.0.0
   git push origin v2.0.0
   ```
3. O workflow `.github/workflows/release-apk.yml` compila e anexa o APK automaticamente na Release do GitHub.

---

## 📄 Licença

Distribuído sob a licença **MIT**. Veja [LICENSE](LICENSE).
