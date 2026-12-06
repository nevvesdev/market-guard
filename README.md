# Market Guard

Monitor de mercado de criptomoedas e ações com guardrails: cotações com fonte e horário sempre visíveis e, nas próximas fases, alertas e resumos por LLM que nunca recomendam compra ou venda.

## Stack

- Java 21
- Spring Boot 4.2.0
- Maven

## Executar

```bash
./mvnw spring-boot:run
```

Não requer chave de API nesta fase.

## Configuração

| Variável | Descrição | Padrão |
|---|---|---|
| `BRAPI_TOKEN` | Token da brapi.dev. Opcional: sem ele, só PETR4, VALE3, MGLU3 e ITUB4 respondem | vazio |
| `MARKET_HTTP_CONNECT_TIMEOUT` | Timeout de conexão com os provedores | `2s` |
| `MARKET_HTTP_READ_TIMEOUT` | Timeout de leitura das respostas dos provedores | `5s` |

## Endpoints

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/v1/crypto/{symbol}` | Cotação de 24h de um par da Binance (ex.: `BTCUSDT`) |
| GET | `/api/v1/stocks/{ticker}` | Cotação de uma ação da B3 (ex.: `PETR4`) |
| GET | `/actuator/health` | Saúde da aplicação |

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
## Roadmap

- [x] Fase 0: scaffold e cotação de cripto
- [x] Fase 1: erros, validação, timeouts e ações da B3
- [ ] Fase 2: watchlist e coleta agendada com Postgres
- [ ] Fase 3: alertas por variação
- [ ] Fase 4: resumo por LLM via llm-gateway
- [ ] Fase 5: guardrails
- [ ] Fase 6: observabilidade, testes de integração e CI

## Desenvolvido por

João Victor · [GitHub](https://github.com/nevvesdev) · [LinkedIn](https://www.linkedin.com/in/nevvesdev/)

## Licença

Distribuído sob a licença MIT. Veja o arquivo [LICENSE](LICENSE).