package br.edu.mqttchat.client.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mantém os grupos conhecidos pelo cliente.
 *
 * @since 0.1.0
 */
public final class GroupService {
    private final List<String> groups = new ArrayList<>(List.of("Grupo MQTT"));

    /**
     * Retorna os grupos conhecidos.
     *
     * @return visão não modificável dos grupos
     */
    public List<String> groups() {
        return Collections.unmodifiableList(groups);
    }

    /**
     * Adiciona um grupo.
     *
     * Remove espaços extras do nome informado e rejeita valores vazios.
     *
     * @param name nome do grupo que será criado
     * @return {@code true} quando o grupo foi criado; {@code false} quando o nome
     *         estava vazio
     */
    public boolean addGroup(String name) {
        final String normalizedName = name.trim();
        if (normalizedName.isEmpty()) {
            return false;
        }

        groups.add(normalizedName);
        return true;
    }
}
