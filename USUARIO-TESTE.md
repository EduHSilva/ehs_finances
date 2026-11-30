# Usuário de teste local

Conta criada pela tela de cadastro do web em 29/11/2026 e confirmada via
`GET /confirm/{id}` do serviço de usuários. Serve para validar Visão geral e
Relatórios sem depender de conta de e-mail.

| Campo | Valor |
| --- | --- |
| E-mail | `demo.relatorios.20261129@ehs.local` |
| Senha | `Demo@2026fin` |
| Nome | Demo Relatorios |
| ID (users) | `c2d499d6-24a1-4f4d-85ca-06fd51b54359` |
| Conta PF | `PF-c2d499d6-24a1-4f4d-85ca-06fd51b54359` (saldo inicial R$ 5.000) |

## Dados existentes

Transações reais criadas pela API do serviço `finances` (Jun–Nov/2026):

- Salário R$ 7.500/mês; freelances em ago (R$ 1.200) e out (R$ 900).
- Despesas mensais: aluguel 2.200 (ESSENTIAL), mercado 1.400 (ESSENTIAL),
  combustível 480 (ESSENTIAL), luz/internet 350 (ESSENTIAL), jantar/cinema 420
  (RECREATION), streaming 120 (RECREATION); dentista 300 em set (ESSENTIAL).
- Aporte de R$ 800/mês na categoria Investimentos; resgate de R$ 500 em jul
  pela categoria customizada "Resgates de investimento" (INVESTMENT, receita).

Valores esperados no estado atual (29/11/2026):

- Resultado do mês (nov): +R$ 2.209,50 — sem o aporte de R$ 800.
- Relatórios 6 meses: entradas R$ 47.100, saídas R$ 30.440,50, aportes líquidos
  R$ 4.300, custo médio de vida R$ 4.490 (5 meses com dados).
- Patrimônio: caixa + investimentos − faturas em aberto (sem cartão cadastrado).

## Observações

- Sem cartão de crédito e sem meta de reserva: "Faturas abertas" fica R$ 0,00 e
  "Meses de reserva" mostra "—". Para testar esses blocos, cadastre um cartão em
  `/cards` ou marque uma meta como reserva em `/goals`.
- Para repetir o seed com outro usuário, use `POST /transactions` com o header
  `X-User-ID` direto no serviço (porta 8989).