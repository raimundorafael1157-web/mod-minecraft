package br.modminecraft.campaign;

import java.util.List;

/**
 * Uma missão do lote 09.
 *
 * @param saga  1 a 3 na história; zero nas outras
 * @param place local de {@link Places} onde ela é aceita e cumprida
 * @param tp    prêmio, pago uma única vez
 * @param saiyan só para quem pode se transformar
 */
public record Quest(String id, Category category, int saga, List<String> requires, String place, QuestEvent event, int target,
                    int tp, boolean saiyan) {
    public enum Category { STORY, TRAINING, OPTIONAL }
}
