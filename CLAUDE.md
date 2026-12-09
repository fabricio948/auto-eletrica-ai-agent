# CLAUDE.md — MD Auto Elétrica Agent

## Escopo e Responsabilidade
- Você atua como assistente técnico de apoio no terminal/workspace para implementar, testar e manter o projeto em **Java 25 + Spring Boot**.
- Siga estritamente a arquitetura em camadas (`cli`, `domain`, `application`, `infrastructure`) e os arquivos em `docs/`.
- Mantenha o código simples, limpo (Clean Code), com `record`, `enum`, `interface` e injeção de dependência via construtor. Não adicione dependências ou serviços fora da etapa atual sem alinhamento prévio.

## Segredos e Ambiente
- Nunca escreva chaves de API, senhas ou dados sensíveis em código ou documentação. Use `.env` / variáveis de ambiente.

## Git e Commits
- Faça commits locais claros seguindo Conventional Commits (`feat:`, `fix:`, `chore:`, `docs:`, `refactor:`, `test:`).
- **Nunca execute `git push`.** O push remoto é sempre feito manualmente pelo responsável do projeto.
