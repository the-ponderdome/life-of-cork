import javax.swing.*;

/** Life of Cork - a VA blood bank game. Run: java -cp out LifeOfCork */
public class LifeOfCork {
    public static void main(String[] args) {
        System.setProperty("sun.java2d.uiScale.enabled", "true");
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Life of Cork");
            GamePanel p = new GamePanel();
            f.setContentPane(p);
            f.pack();
            f.setResizable(false);
            f.setLocationRelativeTo(null);
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.setVisible(true);
            p.start();
        });
    }
}
