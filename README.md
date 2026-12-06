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

## Endpoints

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/v1/crypto/{symbol}` | Cotação de 24h de um par da Binance (ex.: `BTCUSDT`) |
| GET | `/actuator/health` | Saúde da aplicação |

Exemplo:

```bash
curl -s localhost:8080/api/v1/crypto/BTCUSDT
```

Toda cotação traz `source` (origem do dado) e `fetchedAt` (horário da consulta).

## Fontes de dados

- Criptomoedas: API pública de dados de mercado da Binance (`data-api.binance.vision`), sem autenticação.

## Roadmap

- [x] Fase 0: scaffold e cotação de cripto
- [ ] Fase 1: erros, validação, timeouts e ações da B3
- [ ] Fase 2: watchlist e coleta agendada com Postgres
- [ ] Fase 3: alertas por variação
- [ ] Fase 4: resumo por LLM via llm-gateway
- [ ] Fase 5: guardrails
- [ ] Fase 6: observabilidade, testes de integração e CI

## Desenvolvido por

João Victor · [GitHub](https://github.com/nevvesdev) · [LinkedIn](https://www.linkedin.com/in/nevvesdev/)

## Licença

Distribuído sob a licença MIT. Veja o arquivo [LICENSE](LICENSE).