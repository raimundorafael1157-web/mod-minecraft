package br.modminecraft.client.input;

import br.modminecraft.input.PadButton;
import br.modminecraft.input.PadProfile;
import br.modminecraft.input.PadState;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;

/**
 * Controle de mentira para testes sem hardware. Só é usado com
 * -Dmodminecraft.simulatedGamepad=arquivo. Conteúdo do arquivo: "lx ly rx ry BOTÃO BOTÃO...";
 * arquivo ausente equivale a controle desconectado.
 */
public final class SimulatedGamepadSource implements GamepadSource {
    public static final String PROPERTY = "modminecraft.simulatedGamepad";
    private final Path file;

    public SimulatedGamepadSource(Path file) {
        this.file = file;
    }

    @Nullable
    @Override
    public Device findDevice() {
        return Files.isRegularFile(file) ? new Device("Simulated PS4 Controller", PadProfile.PLAYSTATION) : null;
    }

    @Nullable
    @Override
    public PadState read() {
        try {
            String[] parts = Files.readString(file).trim().split("\\s+");
            EnumSet<PadButton> down = EnumSet.noneOf(PadButton.class);
            for (int i = 4; i < parts.length; i++) {
                down.add(PadButton.valueOf(parts[i]));
            }
            return new PadState(down, Float.parseFloat(parts[0]), Float.parseFloat(parts[1]),
                    Float.parseFloat(parts[2]), Float.parseFloat(parts[3]));
        } catch (IOException | IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
            return null;
        }
    }
}
