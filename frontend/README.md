# FlowPay Frontend

Dashboard Angular para acompanhar em tempo real a distribuição de atendimentos da FlowPay.

## Requisitos

- Node.js compatível com Angular 22
- npm
- backend disponível em `http://localhost:8080`

## Executar localmente

Na pasta `frontend`, instale as dependências:

```bash
npm install
```

Depois inicie o servidor de desenvolvimento:

```bash
npm start
```

A aplicação ficará disponível em `http://localhost:4200`.

## Recursos implementados

- resumo geral dos atendimentos;
- capacidade e ocupação por time;
- carga de cada atendente;
- tabela paginada de atendimentos;
- filtros por status, time e assunto;
- atualização automática por Server-Sent Events;
- indicação do estado da conexão em tempo real;
- layout responsivo.

## Configuração da API

A URL da API está definida em:

```text
src/environments/environment.ts
```

O frontend usa o caminho relativo `/api`. Durante o desenvolvimento, o `proxy.conf.json` encaminha as requisições para `http://localhost:8080`. No Docker, o Nginx encaminha o mesmo caminho para o serviço do backend.

## Validação

```bash
npm run build
npm run test:ci
```
