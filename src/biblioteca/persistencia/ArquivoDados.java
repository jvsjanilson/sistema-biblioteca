package biblioteca.persistencia;

import biblioteca.excecao.PersistenciaException;

import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ArquivoDados {

    private final Path arquivo;
    private String mensagemCarregamento;

    public ArquivoDados(Path arquivo) {
        this.arquivo = arquivo;
    }

        public BaseDados carregar() {
        if (!Files.exists(arquivo)) {
            mensagemCarregamento = "Primeira execução: dados de demonstração criados em " + arquivo + ".";
            return criarDadosIniciais();
        }
        try (ObjectInputStream entrada = new ObjectInputStream(Files.newInputStream(arquivo))) {
            BaseDados dados = (BaseDados) entrada.readObject();
            mensagemCarregamento = "Dados carregados de " + arquivo + ".";
            return dados;
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            return recuperarDeArquivoIlegivel(e);
        }
    }

    private BaseDados recuperarDeArquivoIlegivel(Exception causa) {
        String sufixo = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path copia = arquivo.resolveSibling(arquivo.getFileName() + ".ilegivel-" + sufixo);
        String motivo = causa instanceof InvalidClassException
                ? "as classes do sistema mudaram desde a última gravação"
                : "o arquivo está corrompido";
        try {
            Files.move(arquivo, copia, StandardCopyOption.REPLACE_EXISTING);
            mensagemCarregamento = "Não foi possível ler os dados (" + motivo + "). O arquivo antigo foi "
                    + "preservado como " + copia.getFileName() + " e dados de demonstração foram criados.";
        } catch (IOException e) {
            mensagemCarregamento = "Não foi possível ler nem preservar o arquivo de dados: " + e.getMessage();
        }
        return criarDadosIniciais();
    }

    private BaseDados criarDadosIniciais() {
        BaseDados dados = DadosIniciais.criar();
        try {
            salvar(dados);
        } catch (PersistenciaException e) {
            mensagemCarregamento += " Atenção: " + e.getMessage();
        }
        return dados;
    }

    public void salvar(BaseDados dados) throws PersistenciaException {
        Path temporario = arquivo.resolveSibling(arquivo.getFileName() + ".tmp");
        try {
            Path pasta = arquivo.toAbsolutePath().getParent();
            if (pasta != null) {
                Files.createDirectories(pasta);
            }
            try (ObjectOutputStream saida = new ObjectOutputStream(Files.newOutputStream(temporario))) {
                saida.writeObject(dados);
            }
            try {
                Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new PersistenciaException("Falha ao gravar os dados em " + arquivo + ": " + e.getMessage(), e);
        }
    }

    public String getMensagemCarregamento() {
        return mensagemCarregamento;
    }
}
