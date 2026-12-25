package frc.keyboard;

import edu.wpi.first.math.filter.SlewRateLimiter;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.Timer;
import edu.wpi.first.wpilibj2.command.button.Trigger;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.function.DoubleSupplier;

/** Keyboard version of CommandXboxController, fed by KeyboardSender. Every binding can be changed. */
public class KeyboardController {
    public enum Button {
        A, B, X, Y, LEFT_BUMPER, RIGHT_BUMPER, LEFT_TRIGGER, RIGHT_TRIGGER,
        BACK, START, LEFT_STICK, RIGHT_STICK, POV_UP, POV_DOWN, POV_LEFT, POV_RIGHT
    }

    public enum Axis { LEFT_X, LEFT_Y, RIGHT_X, RIGHT_Y }

    private static final double TIMEOUT_SECONDS = 0.25;
    private static final int PACKET_BYTES = 32;

    private final DatagramChannel channel;
    private final ByteBuffer buffer = ByteBuffer.allocate(PACKET_BYTES + 1);
    private final EnumMap<Button, Key> buttons = new EnumMap<>(Button.class);
    private final EnumMap<Axis, KeyAxis> axes = new EnumMap<>(Axis.class);

    private final ArrayList<KeyAxis> allAxes = new ArrayList<>();

    private final BitSet pressMemory = new BitSet();
    private final BitSet releaseMemory = new BitSet();

    private BitSet keys = new BitSet();
    private double lastPacket = Double.NEGATIVE_INFINITY;
    private double speed = 0.3;
    private double rampSeconds = 0;
    private Key slowKey = Key.SHIFT;
    private double slowFactor = 0.4;

    public KeyboardController() {
        this(5800);
    }

    public KeyboardController(int port) {
        try {
            channel = DatagramChannel.open();
            channel.bind(new InetSocketAddress(port));
            channel.configureBlocking(false);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        map(Button.A, Key.J);
        map(Button.B, Key.K);
        map(Button.X, Key.U);
        map(Button.Y, Key.I);
        map(Button.LEFT_BUMPER, Key.L);
        map(Button.RIGHT_BUMPER, Key.O);
        map(Button.LEFT_TRIGGER, Key.Q);
        map(Button.RIGHT_TRIGGER, Key.E);
        map(Button.BACK, Key.NUM_1);
        map(Button.START, Key.NUM_2);
        map(Button.LEFT_STICK, Key.NUM_3);
        map(Button.RIGHT_STICK, Key.NUM_4);
        map(Button.POV_UP, Key.UP);
        map(Button.POV_DOWN, Key.DOWN);
        map(Button.POV_LEFT, Key.N);
        map(Button.POV_RIGHT, Key.M);

        // Same signs as an Xbox stick: up and left are negative
        mapAxis(Axis.LEFT_Y, Key.W, Key.S);
        mapAxis(Axis.LEFT_X, Key.A, Key.D);
        mapAxis(Axis.RIGHT_X, Key.LEFT, Key.RIGHT);
        mapAxis(Axis.RIGHT_Y, Key.R, Key.F);
    }

    // ---- Customization ----

    /** Change which key a button uses. */
    public void map(Button button, Key key) {
        buttons.put(button, key);
    }

    /** Change which keys an axis uses. */
    public void mapAxis(Axis axis, Key negative, Key positive) {
        axes.put(axis, new KeyAxis(negative, positive));
    }

    /** Fraction of full stick for all axes, 0 to 1. */
    public void setSpeed(double speed) {
        this.speed = clamp(speed);
    }

    /** Separate speed for one axis. Call after mapAxis. */
    public void setSpeed(Axis axis, double speed) {
        axes.get(axis).speed = clamp(speed);
    }

    /** While this key is held, all axes are multiplied by factor. */
    public void setSlowKey(Key key, double factor) {
        slowKey = key;
        slowFactor = clamp(factor);
    }

    /** Seconds to go from stopped to full stick. 0 turns ramping off. Stopping is always instant. */
    public void setRamp(double seconds) {
        rampSeconds = Math.max(0, seconds);
        allAxes.forEach(KeyAxis::rebuild);
    }

    // ---- Your own controls ----

    /** A trigger for any key, for example key(Key.G).onTrue(intake.run()). */
    public Trigger key(Key key) {
        return new Trigger(() -> held(key));
    }

    /** Your own axis for any mechanism, for example an elevator on T and G. */
    public DoubleSupplier axis(Key negative, Key positive) {
        KeyAxis custom = new KeyAxis(negative, positive);
        return custom::get;
    }

    // ---- For robots that don't use commands: check these in teleopPeriodic ----

    public boolean getKey(Key key) { return held(key); }
    public boolean getButton(Button button) { return held(buttons.get(button)); }

    /** True once each time the key goes down. */
    public boolean getKeyPressed(Key key) {
        boolean now = held(key);
        boolean before = pressMemory.get(key.code);
        pressMemory.set(key.code, now);
        return now && !before;
    }

    /** True once each time the key comes up. */
    public boolean getKeyReleased(Key key) {
        boolean now = held(key);
        boolean before = releaseMemory.get(key.code);
        releaseMemory.set(key.code, now);
        return before && !now;
    }

    public boolean getButtonPressed(Button button) { return getKeyPressed(buttons.get(button)); }
    public boolean getButtonReleased(Button button) { return getKeyReleased(buttons.get(button)); }

    // ---- Same method names as CommandXboxController ----

    public double getLeftX() { return axes.get(Axis.LEFT_X).get(); }
    public double getLeftY() { return axes.get(Axis.LEFT_Y).get(); }
    public double getRightX() { return axes.get(Axis.RIGHT_X).get(); }
    public double getRightY() { return axes.get(Axis.RIGHT_Y).get(); }

    public Trigger a() { return button(Button.A); }
    public Trigger b() { return button(Button.B); }
    public Trigger x() { return button(Button.X); }
    public Trigger y() { return button(Button.Y); }
    public Trigger leftBumper() { return button(Button.LEFT_BUMPER); }
    public Trigger rightBumper() { return button(Button.RIGHT_BUMPER); }
    public Trigger leftTrigger() { return button(Button.LEFT_TRIGGER); }
    public Trigger rightTrigger() { return button(Button.RIGHT_TRIGGER); }
    public Trigger back() { return button(Button.BACK); }
    public Trigger start() { return button(Button.START); }
    public Trigger leftStick() { return button(Button.LEFT_STICK); }
    public Trigger rightStick() { return button(Button.RIGHT_STICK); }
    public Trigger povUp() { return button(Button.POV_UP); }
    public Trigger povDown() { return button(Button.POV_DOWN); }
    public Trigger povLeft() { return button(Button.POV_LEFT); }
    public Trigger povRight() { return button(Button.POV_RIGHT); }

    public double getLeftTriggerAxis() { return held(buttons.get(Button.LEFT_TRIGGER)) ? 1 : 0; }
    public double getRightTriggerAxis() { return held(buttons.get(Button.RIGHT_TRIGGER)) ? 1 : 0; }

    // ---- Internals ----

    // Looks the key up on every poll, so map() also affects bindings made earlier
    private Trigger button(Button button) {
        return new Trigger(() -> held(buttons.get(button)));
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    // No input while disabled, in autonomous, or when the laptop has gone quiet
    private boolean held(Key key) {
        receive();
        if (!DriverStation.isTeleopEnabled() && !DriverStation.isTestEnabled()) return false;
        if (Timer.getFPGATimestamp() - lastPacket >= TIMEOUT_SECONDS) return false;
        return keys.get(key.code);
    }

    private void receive() {
        try {
            buffer.clear();
            while (channel.receive(buffer) != null) {
                if (buffer.position() == PACKET_BYTES) {
                    buffer.flip();
                    keys = BitSet.valueOf(buffer);
                    lastPacket = Timer.getFPGATimestamp();
                }
                buffer.clear();
            }
        } catch (IOException e) {
            keys.clear();
        }
    }

    private class KeyAxis {
        private final Key negative;
        private final Key positive;
        private double speed = -1; // -1 means use the shared speed
        private SlewRateLimiter limiter;
        private double last = 0;

        KeyAxis(Key negative, Key positive) {
            this.negative = negative;
            this.positive = positive;
            rebuild();
            allAxes.add(this);
        }

        void rebuild() {
            limiter = rampSeconds > 0 ? new SlewRateLimiter(1 / rampSeconds) : null;
        }

        double get() {
            int direction = (held(positive) ? 1 : 0) - (held(negative) ? 1 : 0);
            double target = direction * (speed < 0 ? KeyboardController.this.speed : speed);
            if (held(slowKey)) target *= slowFactor;
            if (limiter == null) return target;
            // Drop to zero at once when released or reversed, ramp only when speeding up
            if (target == 0 || target * last < 0) limiter.reset(0);
            last = limiter.calculate(target);
            return last;
        }
    }
}
