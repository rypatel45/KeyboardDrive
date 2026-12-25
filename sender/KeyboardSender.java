import java.awt.event.*;
import java.net.*;
import java.util.Arrays;
import java.util.BitSet;
import javax.swing.*;

/** Run: java KeyboardSender.java TEAM_NUMBER, an IP address, or nothing for the simulator. */
public class KeyboardSender {
    private static final BitSet held = new BitSet(256);

    public static void main(String[] args) throws Exception {
        InetAddress robot = InetAddress.getByName(address(args));
        DatagramSocket socket = new DatagramSocket();

        JFrame frame = new JFrame("Keyboard Drive: click here to drive");
        frame.setSize(420, 120);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setFocusTraversalKeysEnabled(false); // lets Tab be bound
        frame.add(new JLabel("Keys work while this window is selected", SwingConstants.CENTER));
        frame.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) { set(e.getKeyCode(), true); }
            public void keyReleased(KeyEvent e) { set(e.getKeyCode(), false); }
        });
        // Clicking away releases every key
        frame.addWindowFocusListener(new WindowAdapter() {
            public void windowLostFocus(WindowEvent e) { held.clear(); }
        });

        new Timer(20, e -> {
            byte[] data = Arrays.copyOf(held.toByteArray(), 32);
            try {
                socket.send(new DatagramPacket(data, data.length, robot, 5800));
            } catch (Exception ex) {
                frame.setTitle("Cannot reach robot");
            }
        }).start();
        frame.setVisible(true);
    }

    private static String address(String[] args) {
        if (args.length == 0) return "127.0.0.1";
        if (!args[0].matches("\\d{1,5}")) return args[0];
        int team = Integer.parseInt(args[0]);
        return "10." + team / 100 + "." + team % 100 + ".2";
    }

    private static void set(int code, boolean down) {
        if (code > 0 && code < 256) held.set(code, down);
    }
}
