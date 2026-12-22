# Arda

**Uma tela inicial para Android TV com o visual do Apple tvOS, integrada ao Nuvio.**
*An Android TV home screen with the look of Apple tvOS, built around Nuvio.*

Arda é um app só, compilado por este repositório (veja *Releases*): um fork do Nuvio Echo cuja página inicial é também
a tela inicial da TV, com destaque, Continuar assistindo, coleções, seus apps instalados e catálogos.
Ele instala ao lado do Nuvio oficial.

Dentro dele vem o **Arda Home Button**, um pequeno serviço de Acessibilidade que faz o botão Home do controle abrir o
Arda. O Android exige que ele seja um app separado; o próprio Arda o instala.

Plano completo em [`docs/superpowers/specs/2026-12-20-arda-design.md`](docs/superpowers/specs/2026-12-20-arda-design.md).

## Instalar

1. Baixe `ArdaPlayer-*-universal.apk` (ou `arm64-v8a` para Shield / Google TV novos) na página *Releases*.
2. Instale na TV (app *Downloader*, pen drive ou `adb install`). Se tiver o antigo *ArdaHome*, desinstale-o.
3. Abra o Arda, desça até **Apps** e escolha o último cartão, **Tela inicial Arda**. Instale o *Botão Home* e ative-o
   na Acessibilidade.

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
