# CLAUDE.md — MD Auto Elétrica Agent

## Escopo e Responsabilidade
- Você atua como assistente técnico de apoio no terminal/workspace para implementar, testar e manter o projeto em **Java 25 + Spring Boot 3.5 + Maven**.
- Siga estritamente a arquitetura em camadas (`web`, `application`, `domain`, `infrastructure`) e os arquivos em `docs/`.
- O `domain` é Java puro (sem Spring ou JDBC); a `application` concentra casos de uso e portas; a `infrastructure` implementa os adaptadores; o `web` expõe o webhook do WhatsApp e apenas conversa com a `application`.
- Não adicione dependências ou serviços fora da etapa atual sem alinhamento prévio.

## Regras de Negócio
- **Horário comercial**: segunda a sexta, das **08:00 às 12:00** e das **13:30 às 18:00**. Fechado no almoço (**12:00–13:30**), após as **18:00**, aos sábados e domingos (feriados são tratados no prompt, pois ainda não há calendário no domínio). A regra de dias/horários fica em `domain/HorarioComercial` e é validada no construtor de `OrdemServico`.
- **Taxa de deslocamento/socorro**: **R$ 50,00**, cobrada apenas em `TipoServico.SOCORRO`; atendimentos de oficina não têm taxa. Totais Pix/Cartão são calculados pelo sistema com `BigDecimal`, nunca pelo LLM.
- **Valores de referência (socorro na rua)**: bateria nova **R$ 500,00**; motor de partida novo **R$ 1.200,00**; alternador novo **R$ 1.000,00**; correias novas **R$ 110,00**; sempre somar a taxa de deslocamento de **R$ 50,00**; troca de parafuso ou suporte soma **R$ 120,00**. São referências sujeitas à confirmação conforme veículo/peça; o LLM não deve inventar outros valores.
- **Pagamento**: Pix é **à vista e sem juros**. Cartão de crédito: parcelamento em **até 5x sem juros**; acima de 5x há juros (taxa de referência de 24%, sempre confirmada pela equipe/sistema). Não inventar valores fechados de peças/serviços, prazos, disponibilidade ou diagnóstico.
- **Abertura de OS**: o LLM emite o bloco `[ABRIR_OS]` com JSON; o parsing é determinístico (`ExtratorIntencaoAberturaOs`), o domínio valida e a `application` persiste. Se faltar dado, o bloco não deve ser emitido.
- **Socorro fora da oficina**: informar a taxa antes de confirmar; o deslocamento não garante que o veículo sairá funcionando.
- **Endereço no socorro**: em `SOCORRO`, exigir **Rua, Número e CEP** (Ponto de referência é opcional) antes de abrir a OS; exibir no e-mail de confirmação. Em `OFICINA`, não pedir endereço; se o veículo não se movimentar, a oficina não busca o veículo (não faz guincho/reboque) e não indica guincho.
- **Peças no socorro**: trabalhar apenas com peça nova; usada ou reparo tem valor de referência da metade do novo e depende de disponibilidade/avaliação na oficina. Troca de parafuso ou periférico é avaliada e cobrada pelo profissional no local.
- **Cancelamento**: na `OFICINA`, até **3 horas antes** do horário agendado; no `SOCORRO`, chegada de até **1h30** e cancelamento até **30 minutos antes** do prazo final de chegada; após esse limite, cobrar a taxa de deslocamento de **R$ 50,00**.
- **Segurança**: em caso de cheiro de queimado, fumaça ou faíscas, orientar desligar o veículo, afastar-se e acionar ajuda/emergência; não orientar o cliente a mexer na parte elétrica por conta própria.
- **Privacidade e identidade**: nunca fingir ser humano, nunca revelar nomes de donos/colaboradores e nunca pedir senha, cartão, CPF ou dados sensíveis.
- **Tom**: respostas curtas (até ~4 linhas), sem títulos ou tabelas, no máximo 1–2 emojis e no máximo 1 piada/trocadilho elétrico por conversa; nenhuma piada em emergência, carro parado, reclamação ou risco.
- **Encaminhamento humano**: informar o contato de teste `(51) 9911-5355` e registrar resumo interno com `Motivo`, `Cliente`, `Veículo`, `Problema`, `Situação` e `Observações`.
- **RAG**: a base de conhecimento usa SQLite FTS5 e é injetada no prompt como contexto; o seed é idempotente e nunca deve duplicar documentos.

## Estilo de Código Java
- Priorize **POO direta e simples**: `enum` (inclusive com estado/métodos), `record`, `interface`, `switch` expressions e text blocks. Evite abstrações complexas e overengineering.
- Use **encapsulamento explícito**: `public` para a API, `private` para detalhes e o nível padrão (*package-private*) para colaboração interna e testes.
- Prefira **constantes `static final`** em vez de literais repetidos e **métodos `static`/`private` auxiliares** para responsabilidades pontuais.
- Use `List`, `Stream`, `Optional`, `BigDecimal` (sempre para dinheiro) e `java.time` para datas/horas.
- **Injeção de dependência via construtor**, com validação de dependências nulas nas bordas (`Objects.requireNonNull`).
- Mantenha nomes e métodos em português do projeto, comentários curtos e apenas onde agregam.

## Testes
- Antes de commitar, rode `mvn test` e garanta a suíte verde.
- Use JUnit 5 e Mockito; para SQLite, prefira `@TempDir`/banco em memória. Cubra regras de domínio, casos de uso e adaptadores.

## Segredos e Ambiente
- Nunca escreva chaves de API, senhas ou dados sensíveis em código ou documentação. Use `.env` / variáveis de ambiente (`.env.example` como referência).
- Nunca versione o arquivo `.env`.

## Git e Commits
- Faça commits locais claros seguindo Conventional Commits (`feat:`, `fix:`, `chore:`, `docs:`, `refactor:`, `test:`).
- **Nunca execute `git push` sob nenhuma hipótese.** O push remoto é sempre feito manualmente pelo responsável do projeto.
