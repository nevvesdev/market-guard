# Market Guard

[![CI](https://github.com/nevvesdev/market-guard/actions/workflows/ci.yml/badge.svg)](https://github.com/nevvesdev/market-guard/actions/workflows/ci.yml)

Monitor de mercado de criptomoedas e ações com guardrails: cotações com fonte e horário sempre visíveis e, nas próximas fases, alertas e resumos por LLM que nunca recomendam compra ou venda.

## Stack

- Java 21
- Spring Boot 4.2.0
- Maven

## Como rodar

```bash
docker compose up -d
export BRAPI_TOKEN=seu-token
./mvnw spring-boot:run
```

O schema é criado por migrações Flyway. Um agendador coleta as cotações de toda a watchlist a cada 5 minutos e grava cada leitura no Postgres. Ações só são coletadas em dias úteis, dentro da janela configurada, para poupar a cota da brapi; feriados da B3 não são considerados.

Os testes de persistência e de fluxo sobem um Postgres real com Testcontainers, então o Docker precisa estar rodando para o `./mvnw verify`.

## Configuração

| Variável | Descrição | Padrão |
|---|---|---|
| `BRAPI_TOKEN` | Token da brapi.dev. Opcional: sem ele, só PETR4, VALE3, MGLU3 e ITUB4 respondem | vazio |
| `MARKET_HTTP_CONNECT_TIMEOUT` | Timeout de conexão com os provedores | `2s` |
| `MARKET_HTTP_READ_TIMEOUT` | Timeout de leitura das respostas dos provedores | `5s` |
| `DB_URL` | URL JDBC do Postgres | `jdbc:postgresql://localhost:5432/marketguard` |
| `DB_USER` | Usuário do banco | `marketguard` |
| `DB_PASSWORD` | Senha do banco | `marketguard` |
| `MARKET_COLLECTOR_ENABLED` | Liga ou desliga a coleta agendada | `true` |
| `MARKET_COLLECTOR_INTERVAL` | Intervalo entre coletas, em formato ISO-8601 | `PT5M` |
| `MARKET_COLLECTOR_INITIAL_DELAY` | Espera antes da primeira coleta | `PT10S` |
| `MARKET_COLLECTOR_STOCK_OPEN_HOUR` | Hora de abertura da janela de coleta de ações (Brasília) | `10` |
| `MARKET_COLLECTOR_STOCK_CLOSE_HOUR` | Hora de fechamento da janela de coleta de ações (Brasília) | `18` |
| `LLM_GATEWAY_URL` | URL base do llm-gateway | `http://localhost:8081` |
| `LLM_GATEWAY_READ_TIMEOUT` | Timeout de leitura das respostas do gateway | `30s` |
| `MARKET_GUARDRAILS_MAX_SUMMARY_CHARACTERS` | Tamanho máximo do texto do modelo aceito pelos guardrails | `1200` |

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
| POST | `/api/v1/alert-rules` | Cria uma regra de alerta (`{"watchlistItemId":1,"direction":"DROP","thresholdPercent":3,"windowMinutes":60,"cooldownMinutes":30}`) |
| GET | `/api/v1/alert-rules` | Lista as regras de alerta |
| DELETE | `/api/v1/alert-rules/{id}` | Remove uma regra |
| GET | `/api/v1/alerts?limit=20` | Alertas disparados, dos mais recentes para os mais antigos |
| GET | `/api/v1/watchlist/{id}/summary` | Resumo em linguagem natural do ativo, gerado pelo llm-gateway a partir do histórico e dos alertas, junto com os dados usados |
| GET | `/actuator/prometheus` | Métricas no formato Prometheus |

Toda cotação traz `source` (origem do dado), `marketTime` (horário do dado no provedor) e `fetchedAt` (horário da consulta). A janela de variação, máxima, mínima e volume é de 24h para cripto e do pregão do dia para ações.

## Erros

Os erros seguem a RFC 9457 (`application/problem+json`).

| Status | Quando |
|---|---|
| 400 | Símbolo ou ticker com formato inválido |
| 404 | Ativo não encontrado no provedor |
| 429 | Provedor recusou por excesso de uso (repassa `Retry-After` quando informado) |
| 502 | Provedor indisponível ou respondeu com erro |
| 504 | Provedor não respondeu dentro do timeout |

## Fontes de dados

- Criptomoedas: API pública de dados de mercado da Binance (`data-api.binance.vision`), sem autenticação.
- Ações da B3: brapi.dev. O plano gratuito tem cota mensal e atraso nas cotações, por isso o `marketTime` vem sempre na resposta.

## Alertas de variação

Cada regra pertence a um ativo da watchlist e tem uma direção (`DROP`, `RISE` ou `ANY`), um limite percentual, uma janela em minutos e um cooldown. A cada cotação coletada, o preço atual é comparado ao último preço registrado até o início da janela. Quando a variação atinge o limite, o app grava um evento de alerta, registra no log e não dispara a mesma regra de novo até o fim do cooldown. Regras sem histórico suficiente para cobrir a janela não são avaliadas. Os alertas são informativos: o app não recomenda compra ou venda.

## Resumo de mercado por LLM

O resumo é gerado pelo [llm-gateway](https://github.com/nevvesdev/llm-gateway), que precisa estar rodando (por padrão em `localhost:8081`). Os números são calculados pelo código a partir do histórico no Postgres, e o modelo só redige o texto: o prompt contém apenas preço, variação, fonte, horários e alertas recentes, com instruções para não inventar números, não prever e não recomendar compra ou venda. A resposta inclui o bloco `facts` com exatamente os dados enviados ao modelo.

## Guardrails

O texto do modelo só é devolvido se passar por verificações determinísticas, feitas em código e não por prompt:

| Regra | Verificação |
|---|---|
| `RECOMENDACAO` | bloqueia linguagem de compra, venda ou manutenção |
| `PREVISAO` | bloqueia projeções e verbos no futuro sobre preço |
| `NUMERO_NAO_FUNDAMENTADO` | todo número do texto deve existir no bloco `facts`, aceitando arredondamento e formato brasileiro |
| `DATA_NAO_FUNDAMENTADA` | toda data ou hora do texto deve bater com um horário dos fatos (UTC ou Brasília) |
| `TEXTO_LONGO` | limite de caracteres configurável |

Se qualquer regra falhar, o campo `summary` é substituído por um resumo montado pelo código apenas com os fatos, `guardrail.status` vira `FALLBACK` e `guardrail.violations` lista o que foi bloqueado. Quando tudo passa, o status é `VERIFIED`. O campo `attribution` sempre traz a fonte e os horários do dado, gerados pelo código.

As regras de linguagem são heurísticas em português: frases de conselho fora da lista podem passar, e textos legítimos podem cair no fallback, que é a opção segura.

## Observabilidade

As métricas ficam em `/actuator/prometheus`:

| Métrica | Tags | O que mede |
|---|---|---|
| `market_summary_generated_total` | `status` (`verified`, `fallback`) | resumos entregues, com ou sem bloqueio dos guardrails |
| `market_guardrail_violations_total` | `rule` | violações por regra |
| `market_llm_request_seconds` | `outcome` (`success`, `error`) | latência das chamadas ao llm-gateway |

Consulta útil de taxa de bloqueio: `sum(rate(market_summary_generated_total{status="fallback"}[5m])) / sum(rate(market_summary_generated_total[5m]))`.

## Testes

Os testes de integração usam Postgres real via Testcontainers e um servidor WireMock no lugar do llm-gateway, cobrindo resposta normal, limite (429), erro (5xx), resposta vazia e timeout. É preciso ter o Docker rodando: `./mvnw clean verify`. O CI do GitHub Actions roda o mesmo comando a cada push.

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