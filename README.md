# FlowPay Attendance

[![CI](https://github.com/CardosoRepository/flowpay-attendance/actions/workflows/ci.yml/badge.svg)](https://github.com/CardosoRepository/flowpay-attendance/actions/workflows/ci.yml)

Sistema full stack para distribuição e monitoramento de atendimentos de uma central de relacionamento.

A aplicação classifica cada solicitação, encaminha o atendimento ao time correto, distribui a carga entre os atendentes disponíveis, mantém uma fila persistente quando o time está lotado e atualiza o dashboard em tempo real.

## Funcionalidades

- Cadastro, consulta, ativação e desativação de atendentes.
- Times fixos para Cartões, Empréstimos e Outros Assuntos.
- Criação e classificação automática de atendimentos.
- Limite de 3 atendimentos simultâneos por atendente.
- Distribuição pelo menor número de atendimentos ativos.
- Critério de desempate pela atribuição mais antiga e, depois, pelo menor ID.
- Fila FIFO separada por time.
- Redistribuição automática após a conclusão de um atendimento.
- Redistribuição da fila ao cadastrar ou reativar um atendente.
- Dashboard com métricas gerais, dados por time e carga individual.
- Filtros, ordenação e paginação de atendimentos.
- Atualização em tempo real com Server-Sent Events.
- Validação de entrada e respostas de erro padronizadas.
- Documentação da API com OpenAPI e Swagger UI.
- Migrations e restrições de integridade com Flyway.
- Testes unitários, de integração, concorrência e frontend.
- Execução completa com Docker Compose.

## Interface

### Visão geral do dashboard

![Visão geral do dashboard FlowPay](docs/images/dashboard-overview.png)

### Fila de atendimentos

![Atendimento aguardando distribuição](docs/images/attendance-queue.png)

### Criação de atendimento

![Formulário de criação de atendimento](docs/images/new-attendance.png)

### Gerenciamento de atendentes

![Gerenciamento de atendentes](docs/images/agent-management.png)

### Documentação da API

![Documentação Swagger da API](docs/images/swagger.png)

## Regras de negócio

### Classificação por assunto

| Assunto | Time responsável |
|---|---|
| `CARD_PROBLEM` | `CARDS` |
| `LOAN_APPLICATION` | `LOANS` |
| `OTHER` | `OTHERS` |

### Distribuição

1. Todo atendimento é criado inicialmente como `WAITING`.
2. O sistema procura atendentes ativos no time correspondente.
3. Atendentes com 3 atendimentos `IN_PROGRESS` são desconsiderados.
4. O atendente com menor carga recebe o próximo atendimento.
5. Em caso de empate, tem prioridade quem nunca recebeu um atendimento ou quem recebeu há mais tempo.
6. Se o empate continuar, o menor ID é utilizado.
7. Quando não existe capacidade, o atendimento permanece na fila.

### Fila

A fila é persistida no PostgreSQL. O próximo registro é selecionado por:

1. `createdAt` crescente.
2. `id` crescente como desempate.

Cada time possui sua própria fila. Um atendente de Empréstimos não recebe atendimentos de Cartões, mesmo que tenha capacidade disponível.

### Conclusão

Ao concluir um atendimento:

1. O status muda de `IN_PROGRESS` para `COMPLETED`.
2. A capacidade do atendente é liberada.
3. O primeiro atendimento aguardando no mesmo time é distribuído automaticamente.
4. O dashboard recebe uma atualização depois da confirmação da transação.

### Atendentes inativos

Um atendente inativo não recebe novos atendimentos. Os atendimentos já atribuídos permanecem vinculados até a conclusão. Essa decisão preserva a responsabilidade e o histórico do atendimento.

## Arquitetura

```mermaid
flowchart LR
    B[Navegador] -->|HTTP| N[Nginx]
    N -->|Arquivos estáticos| A[Angular]
    N -->|Proxy /api| S[Spring Boot]
    S -->|JPA| P[(PostgreSQL)]
    S -->|SSE /api/dashboard/events| B
```

O projeto utiliza um monólito modular no backend. A escolha evita complexidade de infraestrutura.

A fila é representada pelos atendimentos com status `WAITING`. Não há dependência de RabbitMQ, Kafka ou Redis.

## Tecnologias

### Backend

- Java 21
- Spring Boot 4.0.7
- Spring Web MVC
- Spring Data JPA
- Bean Validation
- PostgreSQL
- Flyway
- Spring Boot Actuator
- Springdoc OpenAPI
- JUnit
- Testcontainers

### Frontend

- Angular 22
- TypeScript 6
- RxJS
- Reactive Forms
- Vitest
- Nginx

### Infraestrutura

- Docker
- Docker Compose
- PostgreSQL 17 Alpine

## Estrutura do projeto

```text
flowpay-attendance/
├── backend/
│   └── flowpay-atendimento-api/
│       ├── src/main/java/
│       ├── src/main/resources/db/migration/
│       ├── src/test/java/
│       ├── Dockerfile
│       └── pom.xml
├── frontend/
│   ├── src/app/core/
│   ├── src/app/features/dashboard/
│   ├── Dockerfile
│   ├── nginx.conf
│   └── package.json
├── compose.yaml
├── .env.example
└── README.md
```

## Execução com Docker

### Pré-requisito

- Docker Desktop ou Docker Engine com Docker Compose.

### Iniciar o sistema

```bash
git clone https://github.com/CardosoRepository/flowpay-attendance.git
cd flowpay-attendance
docker compose up -d --build
```

Os valores padrão já funcionam sem um arquivo `.env`. Para alterar portas ou credenciais, copie `.env.example` para `.env` e ajuste os valores.

### Endereços

| Serviço | Endereço |
|---|---|
| Dashboard | `http://localhost:4200` |
| Backend | `http://localhost:8080` |
| Swagger UI | `http://localhost:8080/swagger-ui/index.html` |
| Health check | `http://localhost:8080/actuator/health` |
| PostgreSQL | `localhost:5432` |

### Verificar os containers

```bash
docker compose ps
```

Os serviços `postgres`, `backend` e `frontend` devem aparecer como saudáveis.

### Acompanhar os logs

```bash
docker compose logs -f
```

Logs de um serviço específico:

```bash
docker compose logs -f backend
docker compose logs -f frontend
docker compose logs -f postgres
```

### Parar o sistema

```bash
docker compose down
```

Os dados permanecem no volume do PostgreSQL.

Para apagar todos os dados locais:

```bash
docker compose down -v
```

Esse comando remove o volume do banco.

## Execução local para desenvolvimento

### Pré-requisitos

- Java 21
- Node.js 22.22.3 ou superior dentro da linha 22
- npm
- Docker

### Banco de dados

Na raiz do projeto:

```bash
docker compose up -d postgres
```

### Backend

No Windows:

```powershell
cd backend/flowpay-atendimento-api
.\mvnw.cmd spring-boot:run
```

No Linux ou macOS:

```bash
cd backend/flowpay-atendimento-api
./mvnw spring-boot:run
```

Também é possível executar `FlowpayAtendimentoApiApplication` diretamente pela IDE.

### Frontend

```bash
cd frontend
npm ci
npm start
```

O Angular utiliza `proxy.conf.json` para encaminhar `/api` ao backend em `http://localhost:8080`.

## Testes

O Docker precisa estar disponível para os testes de integração do backend, porque eles utilizam Testcontainers com PostgreSQL.

### Backend

No Windows:

```powershell
cd backend/flowpay-atendimento-api
.\mvnw.cmd clean verify
```

No Linux ou macOS:

```bash
cd backend/flowpay-atendimento-api
./mvnw clean verify
```

A suíte cobre, entre outros pontos:

- regras da entidade `Attendance`;
- distribuição imediata;
- limite de três atendimentos;
- fila FIFO;
- separação entre times;
- redistribuição após conclusão;
- ativação e desativação de atendentes;
- filtros, paginação e dashboard;
- criação concorrente de atendimentos;
- envio de eventos SSE;
- tratamento seguro de erros.

### Frontend

```bash
cd frontend
npm ci
npm run test:ci
npm run build
```

Os testes cobrem serviços HTTP, conexão SSE, filtros, formulários, criação e conclusão de atendimentos e gerenciamento de atendentes.

## API

A documentação interativa está disponível no Swagger UI enquanto o backend estiver em execução.

### Atendimentos

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/api/attendances` | Cria e tenta distribuir um atendimento |
| `GET` | `/api/attendances` | Pesquisa com filtros e paginação |
| `GET` | `/api/attendances/{id}` | Consulta um atendimento |
| `PATCH` | `/api/attendances/{id}/complete` | Conclui e redistribui a fila |

Filtros disponíveis em `GET /api/attendances`:

- `status`
- `teamCode`
- `subject`
- `agentId`
- `createdFrom`
- `createdTo`
- `page`
- `size`
- `direction`

### Atendentes

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/api/agents` | Cadastra um atendente |
| `GET` | `/api/agents` | Lista todos os atendentes |
| `GET` | `/api/agents/{id}` | Consulta um atendente |
| `PATCH` | `/api/agents/{id}/status` | Ativa ou desativa um atendente |

### Times e dashboard

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/api/teams` | Lista os times fixos |
| `GET` | `/api/dashboard/summary` | Retorna as métricas consolidadas |
| `GET` | `/api/dashboard/events` | Abre o fluxo SSE do dashboard |

### Exemplo de criação de atendimento

```json
{
  "customerName": "Maria Silva",
  "subject": "CARD_PROBLEM",
  "description": "O cartão foi recusado durante uma compra."
}
```

### Exemplo de cadastro de atendente

```json
{
  "name": "Ana Souza",
  "teamCode": "CARDS"
}
```

## Dashboard

O dashboard apresenta:

- total de atendimentos;
- atendimentos aguardando, em andamento e concluídos;
- capacidade e taxa de ocupação;
- tempo médio de espera e atendimento;
- situação individual de cada time;
- carga de cada atendente;
- tabela com filtros e paginação;
- criação e conclusão de atendimentos;
- cadastro e alteração de status de atendentes;
- estado da conexão em tempo real.

O frontend recebe um resumo inicial e novas atualizações por SSE. Os eventos são publicados somente depois do commit da transação no banco.

## Concorrência e integridade

As operações de criação, distribuição e conclusão são transacionais.

A distribuição usa bloqueios pessimistas nos atendentes candidatos e no primeiro atendimento da fila. A conclusão também bloqueia o atendimento antes da mudança de estado. Essa estratégia evita que requisições simultâneas ultrapassem o limite de três atendimentos por atendente ou retirem o mesmo item da fila duas vezes.

O banco possui restrições para impedir estados inválidos, incluindo:

- atendimento em espera com atendente atribuído;
- atendimento em andamento sem atendente;
- atendimento concluído sem data de conclusão;
- atribuição anterior à criação;
- conclusão anterior à atribuição.

## Métricas

A capacidade é calculada por:

```text
atendentes ativos x 3
```

A taxa de ocupação considera atendimentos `IN_PROGRESS` e a capacidade ativa.

O tempo médio de espera é calculado por:

```text
assignedAt - createdAt
```

O tempo médio de atendimento é calculado por:

```text
completedAt - assignedAt
```

## Decisões técnicas

- Monólito modular para simplificar o desenvolvimento, a implantação e a manutenção, mantendo a separação entre os domínios da aplicação.
- PostgreSQL como fonte de verdade da fila e das métricas.
- Flyway para versionamento do banco.
- SSE para atualizações unidirecionais do servidor ao dashboard.
- Nginx como servidor do frontend e proxy reverso da API.
- Maven Wrapper e `package-lock.json` para builds reproduzíveis.
- DTOs para não expor entidades JPA diretamente pela API.
- `ddl-auto: validate` para impedir alterações implícitas no schema.

## Limitações conhecidas

- Não há autenticação ou autorização.
- Os três times são fixos e criados pela migration inicial.
- Atendimentos já atribuídos não são redistribuídos quando um atendente é desativado.
- As conexões SSE são mantidas em memória. Para várias instâncias do backend seria necessário um mecanismo compartilhado de publicação, como Redis ou um broker.
- Não existe histórico de transferências, pois a versão atual não permite transferência manual entre atendentes.

## Fluxo rápido de demonstração

1. Cadastre um atendente no time Empréstimos.
2. Crie três atendimentos `LOAN_APPLICATION`.
3. Confirme que os três ficaram `IN_PROGRESS` com o mesmo atendente.
4. Crie um quarto atendimento do mesmo assunto.
5. Confirme que ele ficou `WAITING`.
6. Conclua um dos três atendimentos ativos.
7. Confirme que o primeiro da fila foi atribuído automaticamente.
8. Observe a atualização do dashboard sem recarregar a página.
