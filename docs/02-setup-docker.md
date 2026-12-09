# 02 — Setup Docker e Ambiente

## Requisitos no Host
- Apenas Docker e VS Code com extensão **Dev Containers** (nenhuma instalação local de Java ou Maven).

## Variáveis de Ambiente (`.env`)
- Copie `.env.example` para `.env` e preencha `GROQ_API_KEY`.
- Nunca versione o arquivo `.env`.

## Comandos Úteis no DevContainer
- Validar build e dependências: `mvn clean test-compile`
- Rodar testes: `mvn test`
- Executar agente no terminal: `mvn spring-boot:run`
