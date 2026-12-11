# 02 — Setup Docker e Ambiente

## Requisitos no Host

- Apenas Docker e VS Code com a extensão **Dev Containers** (nenhuma instalação local de Java ou Maven).
- O `docker-compose.yml` sobe o serviço `app` com Java 25 e Maven 3.9, montando o workspace e a pasta `data/`.

## Variáveis de Ambiente (`.env`)

```bash
cp .env.example .env
# edite o .env e preencha GROQ_API_KEY
```

- `GROQ_API_KEY` é obrigatória.
- `SQLITE_DB_PATH` define o banco (padrão: `./data/md_auto_eletrica.db`).
- `EMAIL_OS_*` configura o envio da confirmação de OS (`EMAIL_OS_HABILITADO`, `EMAIL_OS_HOST`, `EMAIL_OS_PORTA`, `EMAIL_OS_USUARIO`, `EMAIL_OS_SENHA`, `EMAIL_OS_REMETENTE`, `EMAIL_OS_STARTTLS`). Com `EMAIL_OS_HABILITADO=false` (padrão) ou configuração incompleta, a OS é criada normalmente e apenas o agendamento fica registrado.
- Nunca versione o arquivo `.env`; use `.env.example` como referência.

## Comandos Úteis no DevContainer

- Validar build e dependências: `mvn clean test-compile`
- Rodar testes: `mvn test`
- Executar o agente no terminal: `mvn spring-boot:run`

## Execução

O agente sobe como aplicação CLI (`spring.main.web-application-type: none`) e abre o chat interativo:

- `/os` — lista as Ordens de Serviço registradas.
- `/rag <termo>` — consulta a base de conhecimento (SQLite FTS5).
- `sair` / `exit` / `Ctrl+D` — encerra o atendimento.

O banco SQLite é criado automaticamente em `data/` (ou no caminho de `SQLITE_DB_PATH`). O seed da base de conhecimento é idempotente: só popula quando a base está vazia.
