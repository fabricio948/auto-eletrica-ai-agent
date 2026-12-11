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
- `WHATSAPP_*` configura o webhook e o envio pela Cloud API (`WHATSAPP_ENABLED`, `WHATSAPP_VERIFY_TOKEN`, `WHATSAPP_ACCESS_TOKEN`, `WHATSAPP_PHONE_NUMBER_ID`, `WHATSAPP_API_URL`). Com `WHATSAPP_ENABLED=false` ou credenciais ausentes, o webhook continua recebendo, mas as respostas não são enviadas.
- As respostas são sempre enviadas ao remetente (`from`) extraído do payload do webhook; não há redirecionamento de destinatário. `WHATSAPP_TEST_REFERENCE_PHONE` não é lido pelo runtime e fica apenas como referência em testes automatizados/documentação.
- Nunca versione o arquivo `.env`; use `.env.example` como referência.

## Comandos Úteis no DevContainer

- Validar build e dependências: `mvn clean test-compile`
- Rodar testes: `mvn test`
- Subir a API HTTP na porta `8080` (ou `SERVER_PORT`): `mvn spring-boot:run`

## Execução

A aplicação sobe como API HTTP e expõe o webhook do WhatsApp:

| Método | Endpoint | Comportamento |
|---|---|---|
| `GET` | `/api/webhooks/whatsapp` | Valida `hub.mode=subscribe` e `hub.verify_token`; devolve o `hub.challenge` (`200`) ou `403` em JSON |
| `POST` | `/api/webhooks/whatsapp` | Processa mensagens de texto, ignora eventos não-texto, loops do número comercial e reenvios; JSON inválido retorna `400` |

O banco SQLite é criado automaticamente em `data/` (ou no caminho de `SQLITE_DB_PATH`). O seed da base de conhecimento é idempotente: só popula quando a base está vazia.

## Expor a API para a Meta em Desenvolvimento

A Meta precisa de uma URL pública HTTPS. Em desenvolvimento, use um túnel temporário:

```bash
# Cloudflare quick tunnel (sem login)
cloudflared tunnel --url http://localhost:8080
```

O comando imprime uma URL `https://<aleatorio>.trycloudflare.com`. Use como callback:

```text
https://<aleatorio>.trycloudflare.com/api/webhooks/whatsapp
```

> O quick tunnel é temporário: se ele reiniciar, a URL muda e precisa ser atualizada no painel da Meta.

## Configurar o Webhook na Meta

1. **App Dashboard → WhatsApp → Configuration → Webhook**.
2. Informe a **Callback URL** terminando em `/api/webhooks/whatsapp`.
3. Informe o **Verify token** exatamente igual ao `WHATSAPP_VERIFY_TOKEN` do `.env` (sem aspas ou espaços).
4. Clique em **Verify and save** e assine o campo **`messages`**.
5. Em **"Subscribe"**, inscreva a conta do WhatsApp (WABA) no app; sem isso a Meta não entrega os eventos.
6. No modo de teste, adicione o número que vai receber as respostas em **API Setup → To → Manage phone number list** (a Meta exige confirmação por código).
7. Envie uma mensagem de WhatsApp para o **número de teste comercial** exibido no painel e acompanhe o log da aplicação.

### Erros comuns

| Erro | Causa | Correção |
|---|---|---|
| `403 Forbidden` na verificação | `hub.verify_token` diferente do configurado no `.env` | Copie o valor de `WHATSAPP_VERIFY_TOKEN` sem aspas/espaços |
| `#131030 Recipient phone number not in allowed list` | Destinatário fora da lista do app de teste | Adicione o número em **Manage phone number list** |
| Verificação `200`, mas nenhuma mensagem chega | Campo `messages` ou conta/WABA não inscritos | Assine o campo e a conta no painel |
| Token `OAuthException` / expirado | Access token temporário do painel expirou | Gere outro; em produção use token permanente de System User |

### Teste local sem a Meta

```bash
# Simula uma mensagem recebida (a resposta vai para o `from` do payload e passa pela Cloud API)
curl -X POST http://localhost:8080/api/webhooks/whatsapp \
  -H "Content-Type: application/json" \
  -d '{"entry":[{"changes":[{"value":{"metadata":{"display_phone_number":"5551988887777"},"messages":[{"from":"5551999990000","id":"wamid.1","type":"text","text":{"body":"Oi"}}]}}]}]}'
```
