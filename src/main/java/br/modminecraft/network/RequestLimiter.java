package br.modminecraft.network;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Intervalo mínimo entre pedidos caros do mesmo jogador. Começar um duelo troca o jogador de dimensão e
 * cria o adversário; sem limite, um cliente adulterado poderia repetir isso muitas vezes por tick.
 */
final class RequestLimiter<K> {
    private final int interval;
    /** Chaves fracas: quem sai do servidor não fica guardado aqui. */
    private final Map<K, Integer> last = new WeakHashMap<>();

    RequestLimiter(int intervalTicks) {
        interval = intervalTicks;
    }

    /** @return falso se o pedido chegou cedo demais; pedidos recusados não prolongam a espera */
    boolean allow(K key, int tick) {
        Integer previous = last.get(key);
        if (previous != null && tick - previous < interval) {
            return false;
        }
        last.put(key, tick);
        return true;
    }
}
