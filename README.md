# Sistema de Biblioteca Universitária

| Integrante | Matrícula |
| Bruno Cézar de Oliveira Rodrigues | 20250052728 |
| Janilson Valera de Souza | 20250052764 |
| Sibelle Licianne Galina | 20250052791 |

**Repositório:** (https://github.com/jvsjanilson/sistema-biblioteca.git)

Sistema de terminal em Java 17 para a biblioteca de uma universidade: acervo com obras e exemplares, empréstimos com fila de reservas, multas e suspensões, Salas de Estudo Multimídia com agendamento, solicitações de compra de material e relatórios. Trabalho da Unidade 3 de IMD0040 - Linguagem de Programação II.

## Como executar

Requisitos: JDK 17 (ou mais recente) com `java` e `javac` no `PATH`. Não há bibliotecas externas, Maven ou banco de dados.

No Windows, abra o PowerShell ou o Prompt de Comando na pasta do projeto:

```powershell
.\executar.bat
```

O script compila tudo (`compilar.bat`) e inicia o sistema. Em outros sistemas operacionais:

```bash
javac --release 17 -encoding UTF-8 -d out $(find src -name "*.java")
java -Dfile.encoding=UTF-8 -cp out biblioteca.app.Main
```

Na primeira execução, o sistema cria dados de demonstração em `dados/biblioteca.dat`. Para recomeçar a demonstração do zero, apague a pasta `dados`.

> A senha não aparece enquanto é digitada (nem com asteriscos). Esse é o comportamento padrão do terminal; basta digitar e pressionar Enter. Dentro de IDEs (IntelliJ, VS Code) a senha aparece normalmente, porque não há console real.

### Contas de demonstração

| Login | Senha | Quem é | Para demonstrar |
|---|---|---|---|
| `admin` | `admin123` | Marta Lopes, servidora lotada na biblioteca | Atendimento completo |
| `lia` | `lia123` | Lia Fernandes, aluna de graduação e **bolsista da biblioteca** | Uma conta com os dois perfis; empréstimo em atraso; conflito de interesse |
| `rui` | `rui123` | Rui Campos, docente de Matemática | Está com o único exemplar de "Código Limpo"; agendamento a registrar como ausência |
| `ana` | `ana123` | Ana Souza, mestranda em Ciências da Saúde | Está na fila de "Código Limpo"; empréstimo renovável |
| `pedro` | `pedro123` | Pedro Alves, aluno de Direito | Multa pendente e suspensão ativa |
| `carla` | `carla123` | Carla Dias, servidora de outro setor | "Dom Casmurro" separado para retirada; uma ausência em sala |
| `davi` | `davi123` | Davi Nunes, aluno com curso concluído | Vínculo fora de vigência |

As datas dos dados de demonstração são relativas ao dia da primeira execução, para que sempre existam atrasos, filas e prazos a mostrar.

## Estrutura do projeto

```text
src/biblioteca/
├── app/           Main (ponto de entrada)
├── modelo/        Entidades e enums do domínio
│   ├── usuario/     Usuario, Vinculo (+ Aluno, Docente, Servidor), Perfil, NivelEnsino
│   ├── acervo/      Obra (+ Livro, Periodico), Exemplar, SituacaoExemplar, AreaConhecimento
│   ├── circulacao/  Emprestimo, Reserva e seus status
│   ├── penalidade/  Penalidade (+ Multa, Suspensao), StatusMulta
│   ├── sala/        Sala, AgendamentoSala, StatusAgendamento
│   └── aquisicao/   SolicitacaoAquisicao, StatusSolicitacao
├── servico/       Regras que envolvem várias entidades e controle de acesso
├── persistencia/  Repositorio<T> genérico, BaseDados, ArquivoDados, DadosIniciais
├── excecao/       Exceções personalizadas
├── ui/            Menus do terminal e leitura de dados
└── util/          Comparação de textos e validação de formato
docs/diagrama-classes.md   Diagrama UML (Mermaid), exibido pelo GitHub
docs/uml/                  Cada diagrama em .mmd (para o Mermaid Live) e visualizar.html (para apresentar)
docs/roteiro-apresentacao.md   Passo a passo da demonstração
```

As regras que dizem respeito a um único objeto ficam nele (ex.: `Emprestimo.renovar`, `Multa.abonar`, `Exemplar.emprestar`). Os serviços coordenam as regras que envolvem vários objetos (ex.: a devolução, que encerra o empréstimo, lança a multa e repassa o exemplar à fila).

## Classes de domínio

São **17 classes** contabilizáveis (enums, interface, serviços, repositórios, telas e exceções ficam fora da contagem):

| Pacote | Classes |
|---|---|
| usuario | `Usuario`, `Vinculo` (abstrata), `VinculoAluno`, `VinculoDocente`, `VinculoServidor` |
| acervo | `Obra` (abstrata), `Livro`, `Periodico`, `Exemplar` |
| circulacao | `Emprestimo`, `Reserva` |
| penalidade | `Penalidade` (abstrata), `Multa`, `Suspensao` |
| sala | `Sala`, `AgendamentoSala` |
| aquisicao | `SolicitacaoAquisicao` |

Todas as subclasses têm atributos e comportamentos próprios.

### Por que conta, vínculo e perfil são separados

Na versão anterior, `Bibliotecario` e `Leitor` eram ramos diferentes da herança de `Usuario`. Uma bolsista da biblioteca não conseguiria pegar livros, porque a classe dela não era "leitor". Agora:

- **`Usuario`** é a conta (uma por pessoa);
- **`Vinculo`** é a relação com a universidade (aluno, docente ou servidor) e define as regras de circulação;
- **`Perfil`** é o que a pessoa pode fazer no sistema. Toda conta é `LEITOR`, e `BIBLIOTECARIO` é um perfil a mais, escolhido no login por quem tem os dois.

Usar composição em vez de herança evita que a classe de um objeto o "prenda" a um papel.

## Encapsulamento

- Todos os atributos são `private`. Não há setters de estado: o status só muda por métodos com regra (`devolver`, `renovar`, `abonar`, `expirar`...), que lançam `TransicaoInvalidaException` quando a mudança não é permitida.
- A senha não tem getter; a conferência acontece em `Usuario.autenticar`.
- Listas internas são expostas como somente leitura (`Collections.unmodifiableList/Set`). Exemplares só são criados por `Obra.adicionarExemplar` (o construtor de `Exemplar` é de pacote).
- Dinheiro usa `BigDecimal`; datas usam `LocalDate`/`LocalTime`.

## Polimorfismo

São três situações em que os tipos compartilham comportamento, mas têm regras próprias.

### 1. Vínculo: quem pode levar o quê, por quanto tempo

`Vinculo.validarEmprestimo` é um **Template Method**: a ordem das verificações é fixa (vigência → limite → regras do tipo), e cada subclasse fornece as partes que variam.

| | Aluno | Docente | Servidor técnico |
|---|---|---|---|
| Vigência (`estaVigente`) | até a conclusão prevista do curso | enquanto ativo | enquanto ativo |
| Limite de empréstimos | 3 (graduação) / 6 (pós) | 10 | 4 |
| Prazo concedido | 7 (graduação) / 15 (pós) dias | 30 dias | 14 dias |
| Material de pesquisa (periódicos) | só pós-graduação | sim | só se lotado na biblioteca |
| Pode receber perfil de atendimento | se for bolsista da biblioteca | nunca | se estiver lotado na biblioteca |
| Solicitações de compra em aberto | 2 / 4 | 10 | 3 |
| Área para recomendações | do curso | do departamento | nenhuma (usa só o histórico) |

`CirculacaoServico` chama `leitor.getVinculo().validarEmprestimo(...)` e `calcularDataDevolucao(...)` sem saber o tipo do vínculo.

### 2. Obra: como cada material circula

| | Livro | Periódico |
|---|---|---|
| Pode sair da biblioteca (`podeCircular`) | sim, exceto obra de referência | só edições de anos anteriores |
| Teto de prazo | 30 dias | 7 dias |
| Renovações | 2 | nenhuma |
| Multa por dia | R$ 1,00 | R$ 0,50 |
| Material de pesquisa | não | sim |

O prazo final combina os dois polimorfismos: `min(prazo do vínculo, teto do material)`. Um docente (30 dias) que leva um periódico (teto 7) recebe 7 dias. `Obra.calcularMulta` usa a multa diária do tipo e limita o valor ao custo de reposição.

### 3. Penalidade: o que cada uma bloqueia e como termina

| | Multa | Suspensão |
|---|---|---|
| Origem | atraso na devolução ou extravio | reserva não retirada no prazo |
| `bloqueiaEmprestimo` | sim, enquanto pendente | não |
| `bloqueiaReservas` (fila e salas) | não | sim, até a data final |
| Como termina | pagamento ou abono por outro atendente | sozinha, ao fim do período |

Os serviços perguntam `penalidade.bloqueiaEmprestimo(hoje)` ou `bloqueiaReservas(hoje)` sem testar o tipo concreto.

## Estado dinâmico

Seis entidades têm estados com transições controladas. Os enums definem quais transições são permitidas (`podeMudarPara`), e as entidades lançam `TransicaoInvalidaException` nas demais.

| Entidade | Transições |
|---|---|
| `Exemplar` | DISPONIVEL → EMPRESTADO → DISPONIVEL ou AGUARDANDO_RETIRADA (há fila) → EMPRESTADO; DISPONIVEL → EM_MANUTENCAO → DISPONIVEL; EMPRESTADO → EXTRAVIADO; DISPONIVEL/EM_MANUTENCAO/EXTRAVIADO → BAIXADO (final) |
| `Reserva` | NA_FILA → AGUARDANDO_RETIRADA → ATENDIDA ou EXPIRADA; NA_FILA/AGUARDANDO → CANCELADA |
| `Emprestimo` | ATIVO → DEVOLVIDO ou EXTRAVIADO ("atrasado" é calculado pela data) |
| `Multa` | PENDENTE → PAGA ou ABONADA |
| `AgendamentoSala` | AGENDADO → EM_USO → CONCLUIDO; AGENDADO → CANCELADO ou NAO_COMPARECEU |
| `SolicitacaoAquisicao` | PENDENTE → APROVADA → ADQUIRIDA; PENDENTE → RECUSADA |

Exemplos de transições proibidas: um exemplar emprestado não vai para manutenção sem antes voltar; um baixado não volta a circular; um agendamento não pode ser marcado como ausência antes da tolerância de 15 minutos.

## Regras de negócio implementadas

Validações de formato (matrícula com 11 dígitos, SIAPE com 7, campos obrigatórios) existem, mas não estão contadas aqui.

**Contas e acesso**
1. Login e matrícula/SIAPE não se repetem entre contas (`UsuarioServico`).
2. Não se cadastra pessoa com vínculo já fora de vigência.
3. Conta desativada não entra no sistema (`AutenticacaoServico`).
4. O perfil de atendimento só é concedido a bolsista da biblioteca ou a servidor lotado nela (`Usuario.concederAtendimento` + `Vinculo.podeReceberPerfilAtendimento`).
5. O perfil de atendimento exige vínculo vigente para entrar: um bolsista que se formou perde o acesso.
6. Ninguém revoga o próprio perfil de atendimento nem desativa a própria conta.
7. Tirar a condição de bolsista ou a lotação na biblioteca exige revogar o perfil antes.
8. A desativação de conta é lógica e só ocorre sem empréstimos ativos, multas pendentes, reservas pendentes ou agendamentos futuros.

**Empréstimo, devolução e renovação**

9. **Conflito de interesse:** um atendente não registra empréstimo para si mesmo (`CirculacaoServico.realizarEmprestimo`).
10. Vínculo fora de vigência impede empréstimos (`Vinculo.validarEmprestimo`).
11. Limite de empréstimos simultâneos conforme o vínculo.
12. Prazo = menor valor entre o prazo do vínculo e o teto do material.
13. Alunos de graduação e servidores de outros setores não levam periódicos.
14. Obras de referência e a edição corrente de periódicos não saem da biblioteca.
15. Multa pendente bloqueia empréstimos e renovações.
16. Empréstimo em atraso bloqueia novos empréstimos.
17. O leitor não pode estar com dois exemplares da mesma obra.
18. Exemplar separado para reserva só sai para quem reservou.
19. Renovação: não pode estar atrasado, respeita o limite do material, é proibida se houver fila e só é aceita se de fato estender o prazo (`Emprestimo.renovar`).
20. O leitor só renova, cancela ou comunica perda dos próprios registros.
21. A multa é calculada por dias de atraso × valor diário do material, limitada ao valor de reposição, e só é lançada na devolução (antes disso o leitor vê uma estimativa).
22. Na devolução, o exemplar vai para o primeiro da fila, e não para a estante (`ServicoBase.destinarExemplar`).

**Reservas**

23. Só é possível entrar na fila quando não há exemplar na estante.
24. Não se reserva a obra que já está com o leitor, nem duas vezes a mesma obra.
25. Máximo de 3 reservas pendentes por leitor.
26. O exemplar separado fica reservado por 2 dias. Se não for retirado, a reserva expira, o leitor recebe 7 dias de suspensão e o exemplar segue para o próximo da fila (`processarReservasVencidas`).
27. Suspensões se acumulam: uma nova começa no dia seguinte ao fim da atual.
28. Exemplar novo ou que volta da manutenção atende primeiro a fila.

**Penalidades**

29. Suspensão bloqueia reservas e agendamentos de sala; multa bloqueia empréstimos.
30. O abono de multa exige justificativa e não pode ser feito pelo próprio devedor (`Multa.abonar`).
31. Comunicar a perda de um exemplar o marca como extraviado e gera multa de reposição.

**Acervo**

32. Obra repetida (mesmo tipo, título, autor, ano e fascículo) não é cadastrada; o sistema orienta a adicionar exemplares.
33. Uma obra só é desativada sem exemplares emprestados ou separados e sem fila; os exemplares da estante são baixados.

**Salas de Estudo Multimídia**

34. O uso respeita o horário de funcionamento e a capacidade mínima e máxima da sala (`Sala.validarUso`).
35. Não se agenda horário passado, com mais de 7 dias de antecedência ou por mais de 3 horas.
36. Não há sobreposição de horários na mesma sala (`AgendamentoSala.conflitaCom`).
37. Cada leitor tem no máximo um agendamento futuro.
38. Duas ausências nos últimos 60 dias bloqueiam novos agendamentos.
39. A entrada vale de 15 minutos antes a 15 minutos depois do início; a ausência só é registrada após essa tolerância; o cancelamento só vale antes do início.

**Solicitações de compra**

40. Não se solicita o que já está no acervo.
41. Pedido de um título que já foi solicitado vira "interessado" no pedido existente, sem duplicata.
42. Limite de solicitações em aberto por vínculo.
43. A recusa exige motivo; ao cadastrar uma obra com o mesmo título de uma solicitação aprovada, ela passa para "adquirida" automaticamente.

**Relatórios**

44. O nada consta só é emitido sem empréstimos ativos e sem multas pendentes.
45. O relatório de alta demanda sugere compra quando a fila é igual ou maior que o número de exemplares em circulação.
46. As recomendações mostram apenas obras que o vínculo do leitor permite levar e que ele ainda não leu.

## Regras identificadas e não implementadas

- **Clube do livro:** encontros com vagas, inscrição e sala virtual. Seria uma classe associada a `Obra` e `Usuario`.
- **Assistente de perguntas (IA)** sobre acervo e regras da biblioteca.
- **Empréstimo para a comunidade externa**, com cadastro de visitante e caução. Hoje o visitante só consulta o catálogo.
- **Vários vínculos simultâneos** para a mesma pessoa (ex.: aluno de pós que também é servidor), com escolha do vínculo no empréstimo.
- **Empréstimo entre bibliotecas setoriais** e transferência de exemplares entre elas.
- **Empréstimo especial de obra de referência** a docentes por um dia, para uso em aula.
- **Calendário de feriados e recesso**: a devolução não poderia cair em dia sem expediente.
- **Notificações** por e-mail de vencimento, de reserva disponível e de suspensão.
- **Pagamento real de multas** (GRU ou integração bancária); hoje o pagamento é apenas registrado.
- **Senhas com hash** e bloqueio após várias tentativas de login erradas.
- **Agendamento de cabines individuais e salas de grupo comuns**, que hoje são de uso livre por ordem de chegada.
- **Reativação** de contas e obras desativadas.

## Exceções personalizadas

Todas derivam de `BibliotecaException` (checked), o que obriga a interface a tratá-las. O menu mostra apenas a mensagem da regra, sem detalhes técnicos.

| Exceção | Quando ocorre |
|---|---|
| `ValidacaoException` | campo obrigatório vazio, formato inválido |
| `AcessoNegadoException` | credenciais inválidas, perfil sem permissão, registro de outra pessoa, conflito de interesse |
| `EntidadeNaoEncontradaException` | ID ou tombo inexistente |
| `PersistenciaException` | falha ao gravar dados ou relatório |
| `RegraNegocioException` | violação de regra (base das próximas) |
| ↳ `TransicaoInvalidaException` | mudança de estado não permitida |
| ↳ `ExemplarIndisponivelException` | nenhum exemplar na estante, consulta local, material restrito ao vínculo |
| ↳ `LimiteExcedidoException` | limite de empréstimos, renovações, reservas, agendamentos ou solicitações |
| ↳ `LeitorBloqueadoException` | multa, suspensão, atraso, ausências ou vínculo fora de vigência |
| ↳ `HorarioIndisponivelException` | sobreposição de horário ou fora do funcionamento da sala |
| ↳ `DuplicidadeException` | login, matrícula/SIAPE, reserva ou interesse repetidos |

## Autenticação e autorização

- Login com senha oculta (`Console.readPassword`). Quem tem os dois perfis escolhe com qual entrar.
- **Leitor:** consulta o acervo, entra em filas, renova, comunica perda, paga multas, emite o próprio nada consta, agenda salas, recebe recomendações e solicita compras.
- **Atendimento da biblioteca:** cadastra pessoas e obras, concede perfis, registra empréstimos, devoluções e retiradas, abona multas, controla salas, avalia solicitações e emite relatórios.
- As permissões são conferidas nos **serviços** (`exigirAtendimento`, `exigirLeitor`, `exigirDonoOuAtendimento`), e não só pelas opções do menu.

## Funcionalidades

**Cadastros (CRUD)**: cadastrar aluno, docente e servidor; consultar, editar e desativar usuários; cadastrar livro e periódico; adicionar exemplares; consultar o acervo com filtros por título, autor e área; editar e desativar obras; manutenção e baixa de exemplares; cadastrar, listar e desativar salas.

**Além do CRUD**

1. Login com escolha de perfil
2. Conceder e revogar perfil de atendimento
3. Registrar empréstimo
4. Registrar devolução, com cálculo de multa e repasse à fila
5. Renovar empréstimo
6. Entrar na fila de reserva pelo acervo e acompanhar a posição
7. Retirada de reserva no balcão
8. Cancelar reserva, repassando o exemplar
9. Expiração automática de reservas, com suspensão
10. Comunicar perda de exemplar
11. Pagar multa
12. Abonar multa
13. Aviso de multa estimada para empréstimos em atraso
14. Agendar Sala de Estudo Multimídia
15. Registrar entrada, saída e ausência na sala
16. Solicitar compra de material
17. Aprovar e recusar solicitações; marcar como adquirida
18. Recomendações por área do curso e histórico
19. Relatório de empréstimos em atraso
20. Relatório de obras em alta demanda, com sugestão de compra
21. Emissão de nada consta em arquivo `.txt`
22. Catálogo público para a comunidade externa
23. Gravação automática e carregamento dos dados ao iniciar

## Persistência

- Todo o estado fica em `BaseDados`, serializado em `dados/biblioteca.dat` (`ObjectOutputStream`). Ao iniciar, `ArquivoDados.carregar` lê o arquivo; se ele não existir, cria os dados de demonstração.
- Toda operação que altera dados chama `salvarAposAlteracao()` em seguida. Não há opção "salvar" no menu.
- A gravação passa por um arquivo temporário (`.tmp`), que só substitui o definitivo depois de escrito por completo.
- Se o arquivo existente não puder ser lido (corrompido ou de uma versão antiga das classes), ele é preservado como `biblioteca.dat.ilegivel-<data>` em vez de ser sobrescrito.
- O nada consta é gravado como texto em `relatorios/`.
- `Repositorio<T extends Identificavel & Serializable>` é uma classe genérica que guarda cada tipo de entidade e gera os IDs.

## Situações de risco

As situações partem dos estudos de caso discutidos em aula, principalmente o de **Autenticação x Autorização** (aula de polimorfismo). Cada uma segue o formato situação → problema → impacto → mitigação, e todas estão tratadas no código.

| # | Situação | Estudo de caso |
|---|---|---|
| 1 | Leitor mexendo em registro de outra pessoa | Alterar o ID da requisição; usuário comum em função administrativa; não verificar acesso a recursos |
| 2 | Atendente que tenta favorecer a si mesmo | "O admin pode fazer tudo?" |
| 3 | Bolsista que perde a bolsa e mantém o acesso | Usuário muda de situação funcional; privilégios antigos; confiar no papel sem considerar o estado da conta |
| 4 | Devolução de um exemplar que tem fila | Mudança de estado indevida |
| 5 | Queda de energia durante a gravação | Muita escrita em disco; persistência em arquivos |

### 1. Leitor mexendo em registro de outra pessoa

- **Situação:** Pedro está logado como leitor e quer cancelar a reserva da Ana para "Código Limpo", ou renovar um empréstimo que não é dele, informando o ID do registro.
- **Problema:** se a única proteção fosse o menu mostrar só os registros do próprio leitor, bastaria chegar ao serviço com outro ID (o mesmo que trocar o ID de uma requisição). Da mesma forma, um leitor poderia chamar uma operação de atendimento, como registrar empréstimo ou abonar multa.
- **Impacto:** um leitor cancela a reserva de outro e "fura" a fila, renova ou comunica perda em nome de terceiros, ou executa operações administrativas.
- **Mitigação:** a autorização é conferida nos **serviços**, não na interface. Operações sobre um registro chamam `ServicoBase.exigirDonoOuAtendimento(dono)` (`CirculacaoServico.renovar`, `cancelarReserva`, `comunicarPerda`, `SalaServico.cancelar`), que lança `AcessoNegadoException` ("Este registro pertence a outro leitor"). `PenalidadeServico.pagarMulta` responde como se a multa de outra pessoa não existisse. Toda operação de atendimento começa com `exigirAtendimento()`, que confere o perfil escolhido no login (`Sessao`).
- **Classes:** `ServicoBase`, `Sessao`, `CirculacaoServico`, `PenalidadeServico`, `SalaServico`.

### 2. Atendente que tenta favorecer a si mesmo

- **Situação:** Lia é aluna e bolsista da biblioteca, com perfil de atendimento. Ela tem uma multa e quer pegar um livro.
- **Problema:** no perfil de atendimento, ela tem acesso a "Abonar multa" e "Registrar empréstimo". Ter o perfil não significa poder fazer tudo: sem verificação, ela perdoaria a própria dívida ou registraria um empréstimo para si driblando os bloqueios.
- **Impacto:** perda de receita, bloqueios sem efeito e falta de controle sobre quem autorizou o quê.
- **Mitigação:** `Multa.abonar(atendente, ...)` compara o atendente com o devedor e lança `AcessoNegadoException`. O abono exige justificativa e registra quem o concedeu. Da mesma forma, `CirculacaoServico.realizarEmprestimo` recusa empréstimo em que leitor e atendente são a mesma pessoa. O atendimento também não revoga o próprio perfil nem desativa a própria conta (`UsuarioServico`).
- **Classes:** `Multa`, `Usuario`, `Emprestimo`, `CirculacaoServico`, `UsuarioServico`.

### 3. Bolsista que perde a bolsa e mantém o acesso

- **Situação:** Lia conclui o curso, ou deixa de ser bolsista da biblioteca, mas a conta dela continua com o perfil de atendimento.
- **Problema:** se o sistema olhasse apenas o perfil guardado na conta, ela continuaria entrando como atendente, com um privilégio que vinha de uma situação que já acabou.
- **Impacto:** uma ex-bolsista abonando multas, registrando empréstimos e editando cadastros sem nenhuma relação com a biblioteca.
- **Mitigação:** o perfil depende do estado do vínculo, e não só da conta:
  - `AutenticacaoServico.iniciarSessao` só abre a sessão de atendimento se o vínculo estiver vigente (`VinculoAluno.estaVigente`, que usa a data prevista de conclusão).
  - `UsuarioServico.atualizarAluno` não deixa retirar a bolsa enquanto o perfil existir ("Revogue o perfil de atendimento antes de retirar a condição de bolsista"); `atualizarServidor` faz o mesmo com a lotação.
  - `Usuario.concederAtendimento` só aceita vínculos que permitem atendimento (`Vinculo.podeReceberPerfilAtendimento`).
  - `Usuario.desativar` remove o perfil de atendimento, e conta desativada não entra no sistema.
- **Classes:** `Usuario`, `Vinculo`, `VinculoAluno`, `VinculoServidor`, `AutenticacaoServico`, `UsuarioServico`.

### 4. Devolução de um exemplar que tem fila

- **Situação:** Rui devolve "Código Limpo" (único exemplar). Ana está na fila há três dias, e Pedro está no balcão pedindo o mesmo livro.
- **Problema:** se a devolução apenas colocasse o exemplar na estante (`DISPONIVEL`), `CirculacaoServico.realizarEmprestimo` o entregaria a Pedro, que chegou depois. O exemplar pularia um estado que deveria passar.
- **Impacto:** a fila perde o sentido, Ana perde a vez e a biblioteca recebe reclamação de favorecimento.
- **Mitigação:** `registrarDevolucao` chama `ServicoBase.destinarExemplar`, que verifica a fila (`filaDe`) e separa o exemplar para a primeira reserva (`Exemplar.separarParaReserva` + `Reserva.disponibilizar`). As mudanças de situação só acontecem pelas transições permitidas (`SituacaoExemplar.podeMudarPara`, `TransicaoInvalidaException`). `realizarEmprestimo` só entrega um exemplar separado ao dono da reserva; Pedro recebe `ExemplarIndisponivelException` e é orientado a entrar na fila.
- **Classes:** `Exemplar`, `SituacaoExemplar`, `Reserva`, `Emprestimo`, `CirculacaoServico`.

### 5. Queda de energia durante a gravação

- **Situação:** a energia cai enquanto `ArquivoDados.salvar` grava o arquivo depois de uma devolução.
- **Problema:** o `biblioteca.dat` fica escrito pela metade, e a leitura falha na próxima execução.
- **Impacto:** perda de todo o acervo, dos empréstimos e do histórico de multas. Se o sistema simplesmente recriasse os dados, a próxima gravação apagaria de vez o que restou.
- **Mitigação:** `salvar` escreve primeiro em `biblioteca.dat.tmp` e só então substitui o arquivo definitivo com `Files.move` (movimento atômico quando suportado), então o arquivo anterior permanece íntegro até o novo estar completo. Se mesmo assim o arquivo estiver ilegível, `carregar` o renomeia para `biblioteca.dat.ilegivel-<data>` em vez de sobrescrevê-lo.
- **Classes:** `ArquivoDados`, `BaseDados`.

### Outras situações tratadas

- **Reserva separada que ninguém busca:** a reserva tem prazo de 2 dias para retirada. `CirculacaoServico.processarReservasVencidas`, executado ao iniciar o sistema e a cada login, expira a reserva, aplica uma `Suspensao` de 7 dias e repassa o exemplar ao próximo da fila.
- **Agendamentos sobrepostos na mesma sala:** `AgendamentoSala.conflitaCom` compara intervalos (`inicio < outroFim && outroInicio < fim`), detectando também a sobreposição parcial. `SalaServico.agendar` lança `HorarioIndisponivelException`.
- **Dinheiro com casas decimais** (estudo de caso de `float`/`double`): multas e valores de reposição usam `BigDecimal`, então R$ 0,50 × 3 dias dá exatamente R$ 1,50.

### Riscos conhecidos e não tratados

- **Senhas guardadas em texto** (estudo de caso de autenticação do app de entregas): quem obtiver o arquivo de dados lê as senhas. Mitigação prevista: guardar apenas o hash da senha e bloquear após tentativas erradas.
- **Crescimento do acervo** (estudos de caso de escala e de busca em 10 mil registros): `Repositorio` busca percorrendo a lista inteira, e cada alteração regrava o arquivo completo. Com dezenas de milhares de registros, isso fica lento. Mitigação prevista: índices em `Map` por ID e login e, depois, um banco de dados.
- **Dois terminais ao mesmo tempo** (estudo de caso de ID único e *race condition*): o sistema é de um usuário por vez. Duas instâncias abertas gravariam o mesmo arquivo, e a última apagaria as alterações da outra.

## Roteiro sugerido para a apresentação

1. **Catálogo público:** pesquise "Houaiss" e mostre que é de consulta local.
2. **Login com dois perfis:** entre como `lia`, escolha *Atendimento* e tente registrar um empréstimo para ela mesma (risco 2).
3. **Fila:** entre como `admin` (Atendimento). Em *Relatórios → Alta demanda*, "Código Limpo" aparece com sugestão de compra (1 exemplar, 1 leitora na fila). Depois registre a devolução do exemplar do Rui: ele vai para Ana (risco 4). Por fim, tente emprestar o mesmo livro a outra pessoa.
4. **Multa:** devolva o "Java: Como Programar" da Lia (3 dias de atraso). Em *Pendências*, tente abonar entrando como `lia` (bloqueado) e depois como `admin` (permitido).
5. **Bloqueios polimórficos:** tente emprestar algo para `pedro` (multa) e para `davi` (vínculo vencido). Entre como `pedro` e tente entrar numa fila (suspensão).
6. **Salas:** entre como `ana` e agende a Sala Multimídia 1 para amanhã das 14h30 às 15h30 (conflito); depois, das 16h às 17h.
7. **Solicitação de compra:** como `ana`, solicite "Engenharia de Software" (vira interessada). Como `admin`, aprove e cadastre a obra: a solicitação passa a "adquirida".
8. **Privilégio antigo:** como `admin`, edite a Lia e responda que ela não é mais bolsista: o sistema exige revogar o perfil de atendimento antes (risco 3).
9. **Nada consta:** emita para `carla` (sem pendências, gera o `.txt`) e tente para `ana` (recusado, ela está com um livro).

## Limitações conhecidas

- Interface apenas pelo terminal; um único usuário por vez.
- Senhas guardadas sem criptografia.
- Persistência por serialização: mudanças nas classes tornam o arquivo antigo ilegível (ele é preservado, e novos dados de demonstração são criados).
- Datas e horas vêm do relógio do computador.
