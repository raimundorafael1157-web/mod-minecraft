package br.modminecraft.rpg;

import java.math.BigInteger;
import java.util.Arrays;

/** Ficha de um personagem: pontos de treino (TP) e atributos, sem nenhum teto. */
public final class Sheet {
    /** Experiência de prática que vira um ponto natural. */
    public static final int PRACTICE_XP = 100;
    private static final BigInteger BASE_COST = BigInteger.valueOf(5);
    private static final int COUNT = Attribute.values().length;

    private final BigInteger[] bought = zeros();
    private final BigInteger[] practiced = zeros();
    private final int[] xp = new int[COUNT];
    private BigInteger tp = BigInteger.ZERO;

    private static BigInteger[] zeros() {
        BigInteger[] values = new BigInteger[COUNT];
        Arrays.fill(values, BigInteger.ZERO);
        return values;
    }

    public BigInteger tp() {
        return tp;
    }

    public void setTp(BigInteger value) {
        tp = value.max(BigInteger.ZERO);
    }

    public BigInteger bought(Attribute attribute) {
        return bought[attribute.ordinal()];
    }

    public BigInteger practiced(Attribute attribute) {
        return practiced[attribute.ordinal()];
    }

    /** Experiência que sobrou do último ponto natural. */
    public int xp(Attribute attribute) {
        return xp[attribute.ordinal()];
    }

    public void set(Attribute attribute, BigInteger bought, BigInteger practiced, int xp) {
        int index = attribute.ordinal();
        this.bought[index] = bought.max(BigInteger.ZERO);
        this.practiced[index] = practiced.max(BigInteger.ZERO);
        this.xp[index] = Math.max(0, Math.min(PRACTICE_XP - 1, xp));
    }

    public BigInteger total(Attribute attribute) {
        return bought(attribute).add(practiced(attribute));
    }

    /** Só os pontos comprados encarecem o próximo. */
    public BigInteger cost(Attribute attribute) {
        return BASE_COST.add(bought(attribute));
    }

    public boolean canBuy(Attribute attribute) {
        return tp.compareTo(cost(attribute)) >= 0;
    }

    /** Compra um ponto. @return falso, sem mudar nada, se o saldo não basta */
    public boolean buy(Attribute attribute) {
        if (!canBuy(attribute)) {
            return false;
        }
        tp = tp.subtract(cost(attribute));
        bought[attribute.ordinal()] = bought(attribute).add(BigInteger.ONE);
        return true;
    }

    public void practice(Attribute attribute, int gained) {
        long all = (long) xp(attribute) + Math.max(0, gained);
        practiced[attribute.ordinal()] = practiced(attribute).add(BigInteger.valueOf(all / PRACTICE_XP));
        xp[attribute.ordinal()] = (int) (all % PRACTICE_XP);
    }

    public BigInteger level() {
        BigInteger sum = BigInteger.ZERO;
        for (Attribute attribute : Attribute.values()) {
            sum = sum.add(total(attribute));
        }
        return sum.divide(BigInteger.valueOf(COUNT)).add(BigInteger.ONE);
    }

    public BigInteger highest() {
        BigInteger highest = BigInteger.ZERO;
        for (Attribute attribute : Attribute.values()) {
            highest = highest.max(total(attribute));
        }
        return highest;
    }
}
