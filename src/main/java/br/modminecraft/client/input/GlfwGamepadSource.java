package br.modminecraft.client.input;

import br.modminecraft.input.PadButton;
import br.modminecraft.input.PadProfile;
import br.modminecraft.input.PadState;
import br.modminecraft.input.PadSwitcher;
import br.modminecraft.input.TriggerLatch;
import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWGamepadState;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/** Leitura nativa pelo GLFW incluído no Minecraft. Só pode ser usada na thread de renderização. */
public final class GlfwGamepadSource implements GamepadSource {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Mapeamentos extras no formato SDL_GameControllerDB, para controles genéricos. */
    private static final String EXTRA_MAPPINGS = "modminecraft-gamecontrollerdb.txt";

    private final GLFWGamepadState buffer = GLFWGamepadState.create();
    private static final int SLOTS = GLFW.GLFW_JOYSTICK_LAST + 1;
    private final TriggerLatch[] leftTriggers = latches();
    private final TriggerLatch[] rightTriggers = latches();
    private final PadSwitcher switcher = new PadSwitcher(SLOTS);
    private final Set<String> reportedUnmapped = new HashSet<>();
    private boolean mappingsLoaded;
    private int joystick = -1;

    @Nullable
    @Override
    public Device findDevice() {
        loadExtraMappings();
        if (joystick < 0 || !GLFW.glfwJoystickIsGamepad(joystick)) {
            joystick = -1;
            switcher.reset();
            for (int id = GLFW.GLFW_JOYSTICK_1; id <= GLFW.GLFW_JOYSTICK_LAST; id++) {
                if (GLFW.glfwJoystickIsGamepad(id)) {
                    joystick = id;
                    break;
                }
                reportUnmapped(id);
            }
        }
        return joystick < 0 ? null : describe();
    }

    private Device describe() {
        String name = GLFW.glfwGetGamepadName(joystick);
        String guid = GLFW.glfwGetJoystickGUID(joystick);
        return new Device(name == null ? "Gamepad" : name, PadProfile.detect(name, guid));
    }

    @Nullable
    @Override
    public PadState read() {
        PadState state = joystick < 0 ? null : read(joystick);
        if (state == null) {
            joystick = -1;
        }
        return state;
    }

    @Nullable
    @Override
    public Device switchToUsed() {
        for (int id = GLFW.GLFW_JOYSTICK_1; id < SLOTS; id++) {
            if (id != joystick && switcher.startedUse(id, read(id))) {
                joystick = id;
                switcher.reset();
                return describe();
            }
        }
        return null;
    }

    private static TriggerLatch[] latches() {
        TriggerLatch[] all = new TriggerLatch[SLOTS];
        java.util.Arrays.setAll(all, i -> new TriggerLatch());
        return all;
    }

    @Nullable
    private PadState read(int id) {
        if (!GLFW.glfwJoystickIsGamepad(id) || !GLFW.glfwGetGamepadState(id, buffer)) {
            leftTriggers[id].reset();
            rightTriggers[id].reset();
            return null;
        }
        EnumSet<PadButton> down = EnumSet.noneOf(PadButton.class);
        PadButton[] all = PadButton.values();
        for (int i = 0; i < PadButton.DIGITAL_COUNT; i++) {
            if (buffer.buttons(i) == GLFW.GLFW_PRESS) {
                down.add(all[i]);
            }
        }
        if (leftTriggers[id].update(buffer.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER))) {
            down.add(PadButton.LT);
        }
        if (rightTriggers[id].update(buffer.axes(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER))) {
            down.add(PadButton.RT);
        }
        return new PadState(down,
                buffer.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X), buffer.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y),
                buffer.axes(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X), buffer.axes(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y));
    }

    private void reportUnmapped(int id) {
        if (!GLFW.glfwJoystickPresent(id)) {
            return;
        }
        String guid = GLFW.glfwGetJoystickGUID(id);
        if (reportedUnmapped.add(String.valueOf(guid))) {
            LOGGER.warn("Controle sem mapeamento: {} (GUID {}). Adicione a linha dele em config/{}",
                    GLFW.glfwGetJoystickName(id), guid, EXTRA_MAPPINGS);
        }
    }

    private void loadExtraMappings() {
        if (mappingsLoaded) {
            return;
        }
        mappingsLoaded = true;
        Path file = FMLPaths.CONFIGDIR.get().resolve(EXTRA_MAPPINGS);
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            byte[] bytes = Files.readAllBytes(file);
            ByteBuffer text = BufferUtils.createByteBuffer(bytes.length + 1);
            text.put(bytes).put((byte) 0).flip();
            LOGGER.info("Mapeamentos extras de controle: {}", GLFW.glfwUpdateGamepadMappings(text) ? "carregados" : "inválidos");
        } catch (IOException e) {
            LOGGER.warn("Não foi possível ler {}", file, e);
        }
    }
}
