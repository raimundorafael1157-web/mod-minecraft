package br.modminecraft.transformation;

/**
 * Números de uma forma. Os multiplicadores valem 1 quando a forma não muda nada.
 *
 * @param damage  multiplica o dano dos golpes do jogador
 * @param defense divide o dano recebido
 * @param speed   multiplica a velocidade de movimento
 */
public record FormStats(int kiPerSecond, double damage, double defense, double speed) {
    public static final FormStats BASE = new FormStats(0, 1, 1, 1);

    static FormStats draining(int kiPerSecond) {
        return new FormStats(kiPerSecond, 1, 1, 1);
    }
}
