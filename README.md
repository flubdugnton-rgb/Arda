# Arda

**Uma tela inicial para Android TV com o visual do Apple tvOS, integrada ao Nuvio.**
*An Android TV home screen with the look of Apple tvOS, built around Nuvio.*

Arda tem três apps, todos compilados por este repositório (veja *Releases*):

| APK | O que é |
|---|---|
| **ArdaHome** | A tela inicial (launcher). Já traz dentro o *Arda Home Button*. |
| **Arda Home Button** | Pequeno serviço de Acessibilidade que faz o botão Home do controle abrir o Arda. O Arda instala ele sozinho. |
| **ArdaPlayer** | O app de filmes e séries: um fork do Nuvio Echo com o visual do tvOS. Instala ao lado do Nuvio oficial. |

## Status

Fase 1: repositório e compilação automática. A tela inicial ainda é provisória. Plano completo em
[`docs/superpowers/specs/2026-12-20-arda-design.md`](docs/superpowers/specs/2026-12-20-arda-design.md).

## Instalar

1. Baixe `ArdaHome-*.apk` e `ArdaPlayer-*-universal.apk` (ou `arm64-v8a` para Shield / Google TV novos) na página *Releases*.
2. Instale na TV (app *Downloader*, pen drive ou `adb install`).
3. Abra o Arda e escolha-o como tela inicial.

> **Fase 1 (versão de teste):** a tela do Arda ainda não tem a lista de apps. **Não ative o *Arda Home Button* na
> Acessibilidade ainda**: com ele ligado, o botão Home sempre abre essa tela provisória. Para sair, aperte Home duas
> vezes (apps recentes) ou desligue o serviço em Configurações → Acessibilidade.

## Assinatura das versões

Antes da primeira versão publicada, rode uma vez no seu computador (com `gh auth login` feito):

```bash
scripts/create-signing-key.sh
```

Ele cria a chave que assina todos os APKs, salva como segredo do GitHub e guarda um backup em `~/Arda-signing`.
**Guarde esse backup**: sem a mesma chave, a TV não consegue atualizar o Arda sem desinstalar.
Versões (`v*`) não são publicadas sem essa chave.

## Compilar

Tudo roda no GitHub Actions (`.github/workflows/build.yml`). Chaves opcionais ficam em *Settings → Secrets*:
`NUVIO_SUPABASE_URL`, `NUVIO_SUPABASE_ANON_KEY`, `TMDB_API_KEY`, `TRAKT_CLIENT_ID`, `SIMKL_CLIENT_ID`,
`MDBLIST_CLIENT_ID`, `PREMIUMIZE_CLIENT_ID`, `AVATAR_PUBLIC_BASE_URL` e, para assinar, `ARDA_KEYSTORE_B64`,
`ARDA_KEYSTORE_PASSWORD`, `ARDA_KEY_ALIAS`, `ARDA_KEY_PASSWORD`. Sem elas o build funciona; só o login Nuvio fica desligado.

## Licença

GPL-3.0. Créditos aos projetos de origem em [`NOTICE`](NOTICE).
Arda não tem relação com a Apple. Nenhuma fonte, ícone ou som da Apple está incluído.
