import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class LamportDistributedMutexV2 {
    private static final int NB_PROCESSUS = 3;
    private static final double PROBA_PERTE = 0.0;  // Q1
    private static final double PROBA_PANNE = 0.15; // Q2, entre deux demandes

    enum TypeMessage { REQUEST, REPLY, RELEASE }
    record Message(TypeMessage type, int horloge, int idSource) {}

    static class CanalReseau {
        final boolean mesure;
        final AtomicInteger compteurMessages = new AtomicInteger();
        final AtomicLong tempsAttenteTotalMs = new AtomicLong();
        final AtomicInteger nbEntreesSC = new AtomicInteger();
        final AtomicInteger enSC = new AtomicInteger();
        final AtomicInteger chevauchements = new AtomicInteger();

        CanalReseau(boolean mesure) {
            this.mesure = mesure;
        }

        // Une file FIFO par liaison orientée. Deux liaisons restent indépendantes.
        // Chaque émetteur manipule ses liaisons sous son propre verrou.
        void envoyerMessage(Processus src, Processus dest, Message msg) {
            var hasard = ThreadLocalRandom.current();
            if (!mesure && hasard.nextDouble() < PROBA_PERTE) {
                System.out.println("[PERTE] " + msg.type + " de P" + src.id + " vers P" + dest.id);
                return;
            }
            compteurMessages.incrementAndGet();
            int delai = mesure ? hasard.nextInt(1, 6) : hasard.nextInt(300, 801);
            var precedent = src.liaisons.getOrDefault(dest, CompletableFuture.completedFuture(null));
            var livraison = precedent.thenRunAsync(
                    () -> dest.recevoirMessage(src, msg),
                    CompletableFuture.delayedExecutor(delai, TimeUnit.MILLISECONDS));
            src.liaisons.put(dest, livraison);
        }
    }

    static class Processus implements Runnable {
        final int id;
        final CanalReseau canal;
        final List<Processus> autres = new ArrayList<>();
        final Map<Processus, CompletableFuture<Void>> liaisons = new HashMap<>();
        volatile boolean enPanne;
        private int horlogeLamport;
        private final Set<Integer> reponsesRecues = new HashSet<>();
        private static final Comparator<Message> ORDRE = Comparator
                .comparingInt(Message::horloge).thenComparingInt(Message::idSource);
        private final Queue<Message> fileRequetes = new PriorityQueue<>(ORDRE);

        Processus(int id, CanalReseau canal) {
            this.id = id;
            this.canal = canal;
        }

        private void diffuserMessage(Message msg) {
            for (Processus p : autres) {
                if (!p.enPanne) canal.envoyerMessage(this, p, msg);
            }
        }

        synchronized void recevoirMessage(Processus source, Message msg) {
            if (enPanne || source.enPanne) return;
            horlogeLamport = Math.max(horlogeLamport, msg.horloge) + 1;
            switch (msg.type) {
                case REQUEST -> {
                    fileRequetes.add(msg);
                    canal.envoyerMessage(this, source, new Message(TypeMessage.REPLY, ++horlogeLamport, id));
                    afficherFile();
                }
                case REPLY -> reponsesRecues.add(msg.idSource);
                case RELEASE -> {
                    fileRequetes.removeIf(m -> m.idSource == msg.idSource);
                    afficherFile();
                }
            }
            notifyAll();
        }

        // Le simulateur signale les pannes définitives, survenues hors SC.
        private synchronized void signalerPanne(int source) {
            fileRequetes.removeIf(m -> m.idSource == source);
            notifyAll();
        }

        void demanderSectionCritique() throws InterruptedException {
            long debut = System.nanoTime();
            synchronized (this) {
                Message demande = new Message(TypeMessage.REQUEST, ++horlogeLamport, id);
                fileRequetes.add(demande);
                reponsesRecues.clear();
                if (!canal.mesure) System.out.println("P" + id + " demande la section critique");
                afficherFile();
                diffuserMessage(demande);

                while (fileRequetes.peek() != demande ||
                        !autres.stream().allMatch(p -> p.enPanne || reponsesRecues.contains(p.id))) {
                    wait();
                }
                canal.tempsAttenteTotalMs.addAndGet(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - debut));
                canal.nbEntreesSC.incrementAndGet();
                if (!canal.mesure) System.out.println("P" + id + " entre en section critique (horloge=" + horlogeLamport + ")");
            }

            // Instrumentation uniquement : ce compteur ne contrôle jamais l'accès.
            if (canal.enSC.incrementAndGet() > 1) canal.chevauchements.incrementAndGet();
            try {
                Thread.sleep(canal.mesure ? 3 : ThreadLocalRandom.current().nextInt(1000, 2000));
            } finally {
                canal.enSC.decrementAndGet();
                synchronized (this) {
                    if (!canal.mesure) System.out.println("P" + id + " quitte la section critique");
                    fileRequetes.remove();
                    diffuserMessage(new Message(TypeMessage.RELEASE, ++horlogeLamport, id));
                    afficherFile();
                }
            }
        }

        private void afficherFile() {
            if (!canal.mesure) System.out.println("File de P" + id + " : " + fileRequetes.stream()
                    .sorted(ORDRE).map(m -> "P" + m.idSource + "@" + m.horloge).toList());
        }

        @Override
        public void run() {
            try {
                while (!enPanne) {
                    demanderSectionCritique();
                    Thread.sleep(2000);
                    if (ThreadLocalRandom.current().nextDouble() < PROBA_PANNE) {
                        enPanne = true;
                        System.out.println("P" + id + " tombe en panne !");
                        for (Processus p : autres) p.signalerPanne(id);
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    static List<Processus> creerProcessus(int n, CanalReseau canal) {
        List<Processus> tous = new ArrayList<>();
        for (int i = 1; i <= n; i++) tous.add(new Processus(i, canal));
        for (Processus p : tous) {
            for (Processus autre : tous) if (autre != p) p.autres.add(autre);
        }
        return tous;
    }

    public static void main(String[] args) throws InterruptedException {
        CanalReseau canal = new CanalReseau(false);
        var threads = creerProcessus(NB_PROCESSUS, canal).stream().map(Thread::new).toList();
        threads.forEach(Thread::start);
        Thread.sleep(18000);
        threads.forEach(Thread::interrupt);
        for (Thread thread : threads) thread.join();

        System.out.println("\n===== STATISTIQUES =====");
        System.out.println("Nombre de processus : " + NB_PROCESSUS);
        System.out.println("Nombre total de messages échangés : " + canal.compteurMessages.get());
        int entrees = canal.nbEntreesSC.get();
        System.out.println("Entrées en SC : " + entrees);
        System.out.println("Chevauchements : " + canal.chevauchements.get());
        if (entrees > 0) {
            System.out.println("Temps moyen d'attente : " + canal.tempsAttenteTotalMs.get() / entrees + " ms");
        }
    }
}
