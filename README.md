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
A análise considera o sistema em cenário real de produção, reunindo dois riscos já mitigados na implementação atual e três riscos em aberto para escala.

### 1. Bolsista que perde a bolsa e continua com acesso *(implementada)*

- **Situação:** Lia conclui o curso ou deixa de ser bolsista, mas a conta dela continua com o perfil de atendimento.
- **Problema:** se o sistema olhasse só o perfil guardado na conta, ela continuaria entrando como atendente.
- **Impacto:** uma pessoa sem relação com a biblioteca abonando multas e registrando empréstimos.
- **Mitigação:** para entrar como atendente, a pessoa precisa ter um vínculo vigente que atue na biblioteca (bolsista ou servidor lotado nela). O sistema também não deixa tirar a bolsa ou encerrar esse vínculo enquanto o perfil de atendimento existir, a não ser que outro vínculo da pessoa também atue na biblioteca.
- **Classes:** `Usuario`, `Vinculo`, `AutenticacaoServico`, `UsuarioServico`.

### 2. Atendente que altera o próprio vínculo *(em aberto)*

- **Situação:** Lia é bolsista e atendente. O curso dela termina mês que vem e, com isso, ela perderia o acesso de atendente e o direito de pegar livros.
- **Problema:** em "Usuários → Editar cadastro", `UsuarioServico.atualizarVinculo` confere apenas se quem edita tem perfil de atendimento, sem verificar se a pessoa está editando a própria conta. A Lia consegue adiar a própria data de conclusão em dois anos — diferente do abono de multa e do empréstimo, em que o sistema já bloqueia o autoatendimento.
- **Impacto:** ela continua operando como atendente depois de formada e contorna a proteção da situação 1 pela porta dos fundos.
- **Mitigação:** impedir em `UsuarioServico.atualizarVinculo` que o atendente edite o próprio vínculo (lançando `AcessoNegadoException`) e obter a data de conclusão diretamente da base acadêmica (SIGAA), em vez de permitir digitação manual no balcão.
- **Classes:** `UsuarioServico`, `Usuario`, `Vinculo`.

### 3. Devolução de um livro que tem fila *(implementada)*

- **Situação:** Rui devolve o único exemplar de "Código Limpo". Ana está na fila há três dias, e Pedro está no balcão pedindo o mesmo livro.
- **Problema:** se a devolução só colocasse o exemplar de volta como `DISPONIVEL`, ele poderia ser emprestado ao Pedro, que chegou depois.
- **Impacto:** a fila perde o sentido e a Ana perde a vez.
- **Mitigação:** na devolução, o exemplar passa para `AGUARDANDO_RETIRADA` e fica separado para a primeira pessoa da fila. O exemplar só muda de estado pelas transições permitidas em `SituacaoExemplar.podeMudarPara`, e um exemplar separado só pode ser emprestado a quem reservou.
- **Classes:** `Exemplar`, `SituacaoExemplar`, `Reserva`, `CirculacaoServico`.

### 4. Busca lenta no catálogo na primeira semana de aula *(em aberto)*

- **Situação:** na primeira semana de aula, milhares de alunos pesquisam ao mesmo tempo, no catálogo, os livros da bibliografia das disciplinas.
- **Problema:** a busca em `AcervoServico.pesquisar` procura por correspondência parcial ("título contém o termo") e percorre o acervo inteiro a cada consulta (`Repositorio.filtrar`). Mesmo em um banco de dados relacional, uma busca por substring no meio do texto não aproveita um índice comum e força a varredura completa da tabela.
- **Impacto:** o catálogo público fica lento ou indisponível justamente na semana de maior procura, e o atendimento no balcão, que usa a mesma busca, também trava.
- **Mitigação:** criar um índice invertido por palavra (busca *full-text*) para localizar obras sem varrer todos os registros e aplicar cache para as consultas mais repetidas, já que nessa semana milhares de alunos procuram exatamente os mesmos títulos.
- **Classes:** `AcervoServico`, `Repositorio`, `Obra`.

### 5. Concorrência alta pelas Salas Multimídia *(em aberto)*

- **Situação:** em semana de provas, assim que abre a janela de 7 dias de antecedência, dezenas de estudantes tentam agendar ao mesmo tempo a Sala Multimídia 1 para o horário das 14h às 17h.
- **Problema:** `SalaServico` primeiro percorre os agendamentos existentes verificando sobreposição com `AgendamentoSala.conflitaCom` e só depois grava o novo registro. Entre a verificação e a gravação de um pedido, outra requisição simultânea também encontra o horário livre e passa pela validação.
- **Impacto:** dois grupos diferentes recebem confirmação para a mesma sala no mesmo horário, gerando conflito físico na hora do uso e obrigando um deles a perder o horário de estudo.
- **Mitigação:** aplicar controle de concorrência na gravação — com trava otimista (controle de versão na agenda da sala) ou restrição de exclusão por intervalo de horário no banco de dados — para que apenas o primeiro agendamento seja efetivado e os demais sejam recusados com `HorarioIndisponivelException`.
- **Classes:** `Sala`, `AgendamentoSala`, `SalaServico`.
