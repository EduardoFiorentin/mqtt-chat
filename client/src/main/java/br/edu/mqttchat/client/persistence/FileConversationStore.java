package br.edu.mqttchat.client.persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import br.edu.mqttchat.client.service.PersistenceService.ConversationData;
import br.edu.mqttchat.client.service.PersistenceService.ConversationStore;

/** 
 * Classe responsável por leitura e escrita de arquivos em disco
 * 
 * Armazena um snapshot por usuário, substituindo o arquivo somente após escrevê-lo por inteiro. 
 */
public final class FileConversationStore implements ConversationStore {
    private final Path directory;
    private final ObjectMapper mapper = new ObjectMapper()
        .registerModule(new JavaTimeModule())   // adiciona conversão dos campos Instant
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)    // faz os instantes serem armazenados como texto também
        .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);    // rejeita caso haja mais conteúdo depois do objeto válido armazenado

    public FileConversationStore(Path directory) {
        this.directory = Objects.requireNonNull(directory, "diretório não pode ser nulo");
    }

    /** 
     * Carrega arquivo de conversa de um usuário. 
     * 
     * Recebe a identidade do usuário e devolve suas conversas persistidas, ou uma lista vazia caso não haja arquivo. 
     * Lança IOException se o arquivo estiver corrompido ou for de outro usuário. 
    */
    @Override
    public List<ConversationData> load(UUID userId) throws IOException {
        final byte[] bytes;
        try {
            // le o conteúdo completo do arquivo do usuário
            bytes = Files.readAllBytes(fileFor(userId));
        } catch (NoSuchFileException exception) {
            // se ainda não existe arquivo, começa sem histórico
            return List.of();
        }

        // conversão do json do arquivo para objeto de Snapshot
        Snapshot snapshot = mapper.readValue(bytes, Snapshot.class);
        
        
        if (snapshot == null || snapshot.version() != 1 || !userId.equals(snapshot.userId())) {
            throw new IOException("Arquivo de conversas inválido, de outro usuário ou com versão incompatível");
        }
        validate(snapshot.conversations());
        return List.copyOf(snapshot.conversations());
    }

    /**
     * Recebe e salva histórico de conversa de determinado usuário
     * 
     * 
     */
    @Override
    public void save(UUID userId, List<ConversationData> conversations) throws IOException {
        validate(conversations);

        // pega o arquivo correspondente ao usuário
        Path target = fileFor(userId);
        
        // garante que o diretório de destino existe
        Files.createDirectories(target.getParent());

        // serializa snapshot em JSON
        byte[] bytes = mapper.writerWithDefaultPrettyPrinter()
            .writeValueAsBytes(new Snapshot(1, userId, List.copyOf(conversations)));

        // cria arquivo de gravação temporário 
        // processo de substituição segura - permite rollback se algo der errado na gravação
        Path temporary = Files.createTempFile(target.getParent(), "conversations-", ".tmp");
        
        try {
            // escreve snapshot no arquivo temporário
            Files.write(temporary, bytes);

            // substitui o arquivo anterior pelo novo 
            // operação atômica
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } 
        finally {
            Files.deleteIfExists(temporary);
        }
    }

    /**
     * Garante a existência do arquivo para armazenamento dos dados de usuário
     */
    private Path fileFor(UUID userId) {
        // Garante que a montagem do caminho para salvamento esteja finalizada
        // cria diretórios e arquivo, caso não existam
        return directory.resolve(Objects.requireNonNull(userId, "userId não pode ser nulo").toString())
            .resolve("conversations.json");
    }

    private static void validate(List<ConversationData> conversations) throws IOException {
        if (conversations == null) {
            throw new IOException("Lista de conversas ausente");
        }
        var topics = new HashSet<String>();
        for (ConversationData conversation : conversations) {
            if (conversation == null || !topics.add(conversation.topic())) {
                throw new IOException("Conversa ausente ou identidade de conversa duplicada");
            }
        }
    }

    private record Snapshot(int version, UUID userId, List<ConversationData> conversations) { }
}
