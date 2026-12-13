# market-guard

[![CI](https://github.com/nevvesdev/market-guard/actions/workflows/ci.yml/badge.svg)](https://github.com/nevvesdev/market-guard/actions/workflows/ci.yml)

Monitor de criptomoedas e ações da B3 com alertas de variação e resumos em linguagem natural validados por guardrails: o texto do LLM só chega ao cliente se cada número, data e frase passar por verificações feitas em código.

## Por que existe

LLMs escrevem bem e erram números com a mesma confiança. Em mercado financeiro, um preço inventado ou uma recomendação de compra é inaceitável. O market-guard separa as responsabilidades: o código coleta, calcula e verifica; o modelo apenas redige.

## Arquitetura

```text
 Binance / brapi.dev
         │
         ▼
 QuoteCollector (agendado) ──► Postgres (snapshots)
         │                           │
         ▼                           ▼
 AlertEvaluator            MarketSummaryService
 (janela + cooldown)        ├─ SummaryFactsBuilder (números calculados em código)
                            ├─ llm-gateway         (só redige o texto)
                            └─ GuardrailChain      (recomendação, previsão,
                                 │                  números, datas e tamanho)
                                 ▼
                       VERIFIED ou FALLBACK
                    (resumo determinístico seguro)
```

## Decisões de projeto

- **Dinheiro em `BigDecimal`**, nunca em `double`.
- **Um `RestClient` por provedor**, com timeouts próprios e erros traduzidos para uma hierarquia de exceções mapeada para `ProblemDetail`.
- **Alertas por janela e cooldown**: compara com a leitura mais próxima do início da janela e evita disparos repetidos.
- **LLM sem autoridade sobre números**: os fatos vêm do banco e o bloco `facts` volta na resposta para auditoria.
- **Guardrails em código, não em prompt**, com fallback determinístico quando algo é bloqueado.
- **Integração testada contra Postgres real** (Testcontainers) e gateway HTTP simulado (WireMock), incluindo cenários de timeout.

## Como rodar

Requisitos: Java 21 e Docker. O projeto usa Spring Boot 4.2.0 e Maven.

```bash
docker compose up -d
export BRAPI_TOKEN=seu-token
./mvnw spring-boot:run
```

O token da brapi.dev é opcional: sem ele, somente PETR4, VALE3, MGLU3 e ITUB4 respondem. O schema é criado por migrações Flyway. O agendador coleta a watchlist a cada 5 minutos e grava cada leitura no Postgres. Ações são coletadas em dias úteis, dentro da janela configurada; feriados da B3 não são considerados.

Para gerar resumos, o [llm-gateway](https://github.com/nevvesdev/llm-gateway) também precisa estar rodando (por padrão em `http://localhost:8081`).

## Endpoints

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/v1/crypto/{symbol}` | Cotação de 24h de um par da Binance (ex.: `BTCUSDT`) |
| GET | `/api/v1/stocks/{ticker}` | Cotação de uma ação da B3 (ex.: `PETR4`) |
| GET | `/actuator/health` | Saúde da aplicação |
| GET | `/api/v1/watchlist` | Lista os ativos monitorados |
| POST | `/api/v1/watchlist` | Adiciona um ativo (`{"assetType":"CRYPTO","symbol":"BTCUSDT"}`); o provedor é consultado antes de salvar |
| DELETE | `/api/v1/watchlist/{id}` | Remove um ativo da watchlist |
| GET | `/api/v1/watchlist/{id}/snapshots?limit=20` | Histórico de cotações coletadas, das mais recentes para as mais antigas |
| POST | `/api/v1/alert-rules` | Cria uma regra (`{"watchlistItemId":1,"direction":"DROP","thresholdPercent":3,"windowMinutes":60,"cooldownMinutes":30}`) |
| GET | `/api/v1/alert-rules` | Lista as regras de alerta |
| DELETE | `/api/v1/alert-rules/{id}` | Remove uma regra |
| GET | `/api/v1/alerts?limit=20` | Alertas disparados, dos mais recentes para os mais antigos |
| GET | `/api/v1/watchlist/{id}/summary` | Resumo do ativo gerado pelo llm-gateway, junto com os dados usados |
| GET | `/actuator/prometheus` | Métricas no formato Prometheus |

Toda cotação traz `source` (origem do dado), `marketTime` (horário informado pelo provedor) e `fetchedAt` (horário da consulta). A janela de variação, máxima, mínima e volume é de 24h para cripto e do pregão do dia para ações.

## Observabilidade, guardrails e testes

As métricas ficam em `/actuator/prometheus`:

| Métrica | Tags | O que mede |
|---|---|---|
| `market_summary_generated_total` | `status` (`verified`, `fallback`) | Resumos entregues, com ou sem bloqueio dos guardrails |
| `market_guardrail_violations_total` | `rule` | Violações por regra |
| `market_llm_request_seconds` | `outcome` (`success`, `error`) | Latência das chamadas ao llm-gateway |

Consulta útil para a taxa de fallback: `sum(rate(market_summary_generated_total{status="fallback"}[5m])) / sum(rate(market_summary_generated_total[5m]))`.

O texto do modelo só é devolvido se passar por verificações determinísticas, feitas em código:

| Regra | Verificação |
|---|---|
| `RECOMENDACAO` | Bloqueia linguagem de compra, venda ou manutenção |
| `PREVISAO` | Bloqueia projeções e verbos no futuro sobre preço |
| `NUMERO_NAO_FUNDAMENTADO` | Exige que todo número exista em `facts`, aceitando arredondamento e formato brasileiro |
| `DATA_NAO_FUNDAMENTADA` | Exige que toda data ou hora corresponda a um horário dos fatos (UTC ou Brasília) |
| `TEXTO_LONGO` | Aplica limite configurável de caracteres |

Se uma regra falhar, `summary` é substituído por um resumo montado pelo código; `guardrail.status` vira `FALLBACK` e `guardrail.violations` lista os bloqueios. Se todas passarem, o status é `VERIFIED`. O campo `attribution` sempre traz a fonte e os horários do dado, gerados pelo código. As regras de linguagem são heurísticas em português: conselhos fora da lista podem passar, e textos legítimos podem cair no fallback — a opção segura.

Os testes de integração usam Postgres real via Testcontainers e WireMock no lugar do llm-gateway, cobrindo resposta normal, limite (429), erro (5xx), resposta vazia e timeout. Com Docker rodando, execute:

```bash
./mvnw clean verify
```

O CI do GitHub Actions executa o mesmo comando a cada push.

## Configuração

| Variável | Descrição | Padrão |
|---|---|---|
| `BRAPI_TOKEN` | Token da brapi.dev; opcional | vazio |
| `MARKET_HTTP_CONNECT_TIMEOUT` | Timeout de conexão com os provedores | `2s` |
| `MARKET_HTTP_READ_TIMEOUT` | Timeout de leitura das respostas dos provedores | `5s` |
| `DB_URL` | URL JDBC do Postgres | `jdbc:postgresql://localhost:5432/marketguard` |
| `DB_USER` | Usuário do banco | `marketguard` |
| `DB_PASSWORD` | Senha do banco | `marketguard` |
| `MARKET_COLLECTOR_ENABLED` | Liga ou desliga a coleta agendada | `true` |
| `MARKET_COLLECTOR_INTERVAL` | Intervalo entre coletas, em formato ISO-8601 | `PT5M` |
| `MARKET_COLLECTOR_INITIAL_DELAY` | Espera antes da primeira coleta | `PT10S` |
| `MARKET_COLLECTOR_STOCK_OPEN_HOUR` | Abertura da janela de coleta de ações (Brasília) | `10` |
| `MARKET_COLLECTOR_STOCK_CLOSE_HOUR` | Fechamento da janela de coleta de ações (Brasília) | `18` |
| `LLM_GATEWAY_URL` | URL base do llm-gateway | `http://localhost:8081` |
| `LLM_GATEWAY_READ_TIMEOUT` | Timeout de leitura das respostas do gateway | `30s` |
| `MARKET_GUARDRAILS_MAX_SUMMARY_CHARACTERS` | Tamanho máximo do texto aceito pelos guardrails | `1200` |

## Fontes de dados e alertas

- **Criptomoedas**: API pública de dados de mercado da Binance (`data-api.binance.vision`), sem autenticação.
- **Ações da B3**: brapi.dev. O plano gratuito tem cota mensal e atraso nas cotações; por isso, `marketTime` acompanha cada resposta.

Cada regra de alerta pertence a um ativo da watchlist e define direção (`DROP`, `RISE` ou `ANY`), limite percentual, janela em minutos e cooldown. A cada cotação coletada, o preço atual é comparado ao último preço registrado até o início da janela. Quando a variação atinge o limite, o app grava um evento e registra no log; a mesma regra não dispara de novo até o fim do cooldown. Regras sem histórico suficiente para cobrir a janela não são avaliadas. Os alertas são informativos: o app não recomenda compra ou venda.

Os erros seguem a RFC 9457 (`application/problem+json`):

| Status | Quando |
|---|---|
| 400 | Símbolo ou ticker com formato inválido |
| 404 | Ativo não encontrado no provedor |
| 429 | Provedor recusou por excesso de uso (repassa `Retry-After` quando informado) |
| 502 | Provedor indisponível ou respondeu com erro |
| 504 | Provedor não respondeu dentro do timeout |

## Roadmap

- [x] Fase 0: scaffold e cotação de cripto
- [x] Fase 1: erros, validação, timeouts e ações da B3
- [x] Fase 2: watchlist e coleta agendada com Postgres
- [x] Fase 3: alertas por variação
- [x] Fase 4: resumo por LLM via llm-gateway
- [x] Fase 5: guardrails
- [x] Fase 6: observabilidade, testes de integração e CI

## Desenvolvido por

João Victor · [GitHub](https://github.com/nevvesdev) · [LinkedIn](https://www.linkedin.com/in/nevvesdev/)

## Licença

Distribuído sob a licença MIT. Veja o arquivo [LICENSE](LICENSE).
