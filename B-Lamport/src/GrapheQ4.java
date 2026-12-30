import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.concurrent.*;
import javax.imageio.ImageIO;

public class GrapheQ4 {
    // Un tour complet par taille : chaque processus effectue une entrée en SC.
    static int mesurer(int n, int tours) throws Exception {
        var canal = new LamportDistributedMutexV2.CanalReseau(true);
        var tous = LamportDistributedMutexV2.creerProcessus(n, canal);
        var depart = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(n);
        try {
            var travaux = tous.stream().map(p -> pool.submit(() -> {
                depart.await();
                for (int i = 0; i < tours; i++) p.demanderSectionCritique();
                return true;
            })).toList();
            depart.countDown();
            for (var travail : travaux) travail.get(15, TimeUnit.SECONDS);
            for (var p : tous) {
                for (var livraison : p.liaisons.values()) livraison.get(5, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
        int total = canal.compteurMessages.get();
        if (canal.chevauchements.get() != 0 || canal.nbEntreesSC.get() != n * tours
                || total != 3 * n * (n - 1) * tours) {
            throw new AssertionError("Simulation incohérente pour N = " + n);
        }
        return total;
    }

    public static void main(String[] args) throws Exception {
        int[] valeurs = new int[11];
        var csv = new StringBuilder("processus,entrees_sc,messages,messages_par_entree,chevauchements\n");
        for (int n = 2; n <= 10; n++) {
            valeurs[n] = mesurer(n, 1);
            csv.append(n + "," + n + "," + valeurs[n] + "," + valeurs[n] / n + ",0\n");
        }
        System.out.print(csv);
        Files.writeString(Path.of("Q4-Lamport.csv"), csv);
        dessiner(valeurs);
    }

    private static void texte(Graphics2D g, String texte, int x, int y, int taille, boolean gras, boolean centre) {
        g.setFont(new Font("Segoe UI", gras ? Font.BOLD : Font.PLAIN, taille));
        if (centre) x -= g.getFontMetrics().stringWidth(texte) / 2;
        g.drawString(texte, x, y);
    }

    private static void dessiner(int[] valeurs) throws Exception {
        var image = new BufferedImage(1600, 1000, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color encre = new Color(0x132F48), vert = new Color(0x007970), gris = new Color(0x475E72);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 1600, 1000);
        g.setColor(vert);
        texte(g, "TP 3    /    LAMPORT                                       PARTIE B    ·    QUESTION 4", 80, 65, 24, true, false);
        g.setColor(encre);
        texte(g, "Messages échangés selon le nombre de processus", 80, 137, 53, true, false);
        g.setColor(gris);
        texte(g, "Une entrée en section critique par processus, sans perte ni panne", 82, 190, 31, false, false);
        texte(g, "Total des messages", 80, 263, 25, true, false);
        for (int m = 0; m <= 270; m += 30) {
            int y = 830 - 2 * m;
            g.setColor(new Color(0xDCE5EC));
            g.drawLine(160, y, 1500, y);
            g.setColor(gris);
            texte(g, "" + m, 112, y + 9, 24, false, true);
        }
        var ligne = new Path2D.Double();
        for (int n = 2; n <= 10; n++) {
            int x = 198 + (n - 2) * 157, y = 830 - 2 * valeurs[n];
            if (n == 2) ligne.moveTo(x, y);
            else ligne.lineTo(x, y);
            texte(g, "" + n, x, 873, 26, false, true);
        }
        g.setColor(vert);
        g.setStroke(new BasicStroke(6));
        g.draw(ligne);
        for (int n = 2; n <= 10; n++) {
            int x = 198 + (n - 2) * 157, y = 830 - 2 * valeurs[n];
            g.setColor(Color.WHITE);
            g.fillOval(x - 14, y - 14, 28, 28);
            g.setColor(vert);
            g.fillOval(x - 10, y - 10, 20, 20);
            texte(g, "" + valeurs[n], x, y - 24, 28, true, true);
        }
        g.setColor(encre);
        texte(g, "Nombre de processus (N)", 826, 917, 26, true, true);
        g.setColor(gris);
        texte(g, "Mesures de la V2     /     3(N − 1) messages par entrée     /     3N(N − 1) messages par tour", 800, 974, 25, false, true);
        g.dispose();
        ImageIO.write(image, "png", Path.of("Q4-Lamport.png").toFile());
    }
}
