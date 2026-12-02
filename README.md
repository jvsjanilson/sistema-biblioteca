# Sistema de Biblioteca Universitária

| Integrante | Matrícula |
|---|---|
| Bruno Cézar de Oliveira Rodrigues | 20250052728 |
| Janilson Valera de Souza | 20250052764 |
| Sibelle Licianne Galina | 20250052791 |

**Repositório:** https://github.com/jvsjanilson/sistema-biblioteca.git

Sistema de terminal em Java para a biblioteca de uma universidade, com acervo, empréstimos, fila de reservas, multas, agendamento de salas de estudo e pedidos de compra de livros. Trabalho da Unidade 3 de IMD0040 - Linguagem de Programação II.

## Como executar

É preciso ter o JDK 17 ou mais recente instalado. No Windows, dentro da pasta do projeto:

```
executar.bat
```

Em outros sistemas:

```
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out biblioteca.app.Main
```

Na primeira execução, o sistema cria alguns dados de exemplo em `dados/biblioteca.dat`. Para começar do zero, apague a pasta `dados`.

Contas para testar:

| Login | Senha | Perfil |
|---|---|---|
| admin | admin123 | Atendimento (bibliotecária) |
| lia | lia123 | Leitora e atendimento (aluna bolsista da biblioteca) |
| rui, ana, pedro, carla, davi, julia | nome + 123 (ex.: rui123) | Leitores |

O diagrama de classes está em `docs/diagrama-classes.md`.

## Regras de negócio identificadas e não implementadas

- Clube do livro, com encontros, vagas e inscrição.
- Empréstimo para pessoas de fora da universidade, com cadastro de visitante e caução.
- Escolha manual, no balcão, de qual vínculo usar no empréstimo (hoje o sistema escolhe o mais vantajoso).
- Empréstimo entre bibliotecas setoriais e transferência de exemplares entre elas.
- Empréstimo de obra de referência a professores por um dia, para uso em aula.
- Calendário de feriados, para a devolução não cair em dia sem expediente.
- Avisos por e-mail de vencimento, de reserva disponível e de suspensão.
- Pagamento real de multas (hoje o pagamento só é registrado).
- Senhas guardadas com hash e bloqueio após várias tentativas erradas.
- Reativação de contas e obras desativadas.

## Situações de risco

### 1. Leitor mexendo em registro de outra pessoa

- **Situação:** Pedro, logado como leitor, tenta cancelar a reserva da Ana ou renovar um empréstimo que não é dele, informando o ID do registro.
- **Problema:** o menu só mostra os registros do próprio leitor, mas se a verificação ficasse só no menu, bastaria chegar à operação com outro ID.
- **Impacto:** um leitor cancela a reserva de outro para passar na frente da fila, ou age em nome de outra pessoa.
- **Mitigação:** a permissão é conferida na própria operação, e não no menu. Renovar, cancelar reserva, comunicar perda e cancelar agendamento verificam se o registro é do leitor logado e, se não for, lançam `AcessoNegadoException`.
- **Classes:** `ServicoBase`, `Sessao`, `CirculacaoServico`, `SalaServico`.

### 2. Atendente que tenta favorecer a si mesmo

- **Situação:** Lia é aluna e bolsista da biblioteca, então tem perfil de atendimento. Ela está com uma multa e quer pegar um livro.
- **Problema:** como atendente, ela tem acesso às opções "Abonar multa" e "Registrar empréstimo" e poderia usá-las para si mesma.
- **Impacto:** multas perdoadas sem motivo e bloqueios que não valem para quem trabalha no balcão.
- **Mitigação:** o abono de multa e o empréstimo são recusados quando o atendente é o próprio leitor. O abono também exige justificativa e guarda quem o concedeu.
- **Classes:** `Multa`, `Emprestimo`, `Usuario`, `CirculacaoServico`.

### 3. Bolsista que perde a bolsa e continua com acesso

- **Situação:** Lia conclui o curso ou deixa de ser bolsista, mas a conta dela continua com o perfil de atendimento.
- **Problema:** se o sistema olhasse só o perfil guardado na conta, ela continuaria entrando como atendente.
- **Impacto:** uma pessoa sem relação com a biblioteca abonando multas e registrando empréstimos.
- **Mitigação:** para entrar como atendente, a pessoa precisa ter um vínculo vigente que atue na biblioteca (bolsista ou servidor lotado nela). O sistema também não deixa tirar a bolsa ou encerrar esse vínculo enquanto o perfil de atendimento existir, a não ser que outro vínculo da pessoa também atue na biblioteca.
- **Classes:** `Usuario`, `Vinculo`, `AutenticacaoServico`, `UsuarioServico`.

### 4. Devolução de um livro que tem fila

- **Situação:** Rui devolve o único exemplar de "Código Limpo". Ana está na fila há três dias, e Pedro está no balcão pedindo o mesmo livro.
- **Problema:** se a devolução só colocasse o exemplar de volta como disponível, ele poderia ser emprestado ao Pedro, que chegou depois.
- **Impacto:** a fila perde o sentido e a Ana perde a vez.
- **Mitigação:** na devolução, o exemplar passa para "aguardando retirada" e fica separado para a primeira pessoa da fila. O exemplar só muda de situação pelas transições permitidas, e um exemplar separado só pode ser emprestado a quem reservou.
- **Classes:** `Exemplar`, `SituacaoExemplar`, `Reserva`, `CirculacaoServico`.

### 5. Dois balcões emprestando o último exemplar ao mesmo tempo

- **Situação:** na primeira semana do semestre, dois atendentes, em balcões diferentes, registram ao mesmo tempo o empréstimo do último exemplar de "Cálculo, Volume 1" para duas pessoas.
- **Problema:** o empréstimo primeiro verifica se o exemplar está disponível e só depois grava. Entre a verificação e a gravação de um balcão, o outro balcão também verifica e encontra o exemplar ainda disponível.
- **Impacto:** o mesmo exemplar fica emprestado para duas pessoas. Uma delas sai sem o livro e ainda pode receber multa por um livro que nunca levou.
- **Mitigação:** guardar um número de versão no registro do exemplar (lock otimista). A gravação só é aceita se a versão ainda for a mesma da verificação; a segunda é recusada com `ExemplarIndisponivelException`, e o leitor é orientado a entrar na fila. O mesmo vale para duas pessoas agendando a mesma sala no mesmo horário, com `HorarioIndisponivelException`. Hoje o sistema é usado em um terminal por vez, então essa é a mitigação prevista para quando houver vários balcões.
- **Classes:** `Exemplar`, `Emprestimo`, `CirculacaoServico`, `AgendamentoSala`, `SalaServico`.
