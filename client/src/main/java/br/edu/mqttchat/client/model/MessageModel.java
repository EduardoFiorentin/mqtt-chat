package br.edu.mqttchat.client.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Representa uma mensagem enviada no chat.
 *
 * Um registro de mensagem reúne o conteúdo textual e o instante em que ela foi
 * criada. O tipo é imutável, o que facilita compartilhar mensagens com a
 * interface sem risco de alteração acidental depois da criação.
 *
 * @param fromUserId identificador de quem enviou a mensagem
 * @param text conteúdo textual da mensagem
 * @param createdAt instante de criação da mensagem
 * @param receivedAt instante em que a mensagem foi recebida neste cliente
 * @see Instant
 * @since 0.1.0
 */
public record MessageModel(UUID messageId, UUID fromUserId, String text, Instant createdAt, Instant receivedAt) {
    /**
     * Cria uma mensagem com texto e instante explícitos.
     *
     * Este construtor canônico é útil quando o chamador já conhece o horário da
     * mensagem, como em testes, importações ou futuras integrações com dados
     * recebidos de outro cliente.
     *
     * @param text conteúdo textual da mensagem
     * @param createdAt instante de criação da mensagem
     */
    public MessageModel {
    }

    /**
     * Cria uma mensagem com o horário atual.
     *
     * Usa {@link Instant#now()} para registrar o momento de criação local quando
     * apenas o texto é informado. Esse é o caminho usado pelo modelo ao adicionar
     * mensagens digitadas na interface.
     *
     * @param text conteúdo textual da mensagem
     */
    public MessageModel(UUID fromUserId, String text) {
        this(UUID.randomUUID(), fromUserId, text, Instant.now(), Instant.now());
    }
}
