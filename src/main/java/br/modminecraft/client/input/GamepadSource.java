package br.modminecraft.client.input;

import br.modminecraft.input.PadProfile;
import br.modminecraft.input.PadState;

import javax.annotation.Nullable;

/** Origem física (ou simulada) das leituras de um controle. */
public interface GamepadSource {
    /** Informações do controle em uso. */
    record Device(String name, PadProfile profile) {}

    /** Procura ou confirma o controle conectado; nulo se não houver. */
    @Nullable
    Device findDevice();

    /** Lê o controle atual; nulo se ele foi desconectado. */
    @Nullable
    PadState read();

    /** Com o controle atual em repouso, passa para outro que tenha começado a ser usado; nulo se nada mudou. */
    @Nullable
    default Device switchToUsed() {
        return null;
    }
}
