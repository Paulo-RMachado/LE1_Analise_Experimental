package com.furb.br;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class Main {
    private static final int DEFAULT_ELEMENT_COUNT = 50_000;
    private static final int TRIALS_MAIN = 20;
    private static final int TRIALS_CAPACITY = 10;
    private static final int ACCESS_COUNT = 10_000;
    private static final int WARMUP_ROUNDS = 3;
    private static volatile long blackhole;

    @FunctionalInterface
    private interface ListFactory {
        List<Integer> create();
    }

    private static final class Stats {
        private final String question;
        private final String scenario;
        private final String structure;
        private final List<Long> timesNs;

        private Stats(String question, String scenario, String structure, List<Long> timesNs) {
            this.question = question;
            this.scenario = scenario;
            this.structure = structure;
            this.timesNs = timesNs;
        }

        private double avgNs() {
            long sum = 0L;
            for (Long t : timesNs) {
                sum += t;
            }
            return (double) sum / timesNs.size();
        }

        private double avgMs() {
            return avgNs() / 1_000_000.0;
        }
    }

    public static void main(String[] args) {
        int elementCount = DEFAULT_ELEMENT_COUNT;
        if (args.length > 0) {
            elementCount = Integer.parseInt(args[0]);
        }

        Map<String, Stats> allStats = new LinkedHashMap<>();

        warmup(elementCount / 10);

        Stats q1Array = benchmarkInsertEnd("Q1", "insercao_final", "ArrayList", ArrayList::new, elementCount, TRIALS_MAIN);
        Stats q1Linked = benchmarkInsertEnd("Q1", "insercao_final", "LinkedList", LinkedList::new, elementCount, TRIALS_MAIN);
        allStats.put(key(q1Array), q1Array);
        allStats.put(key(q1Linked), q1Linked);

        int[] capacities = {10, 1_000, 100_000};
        for (int capacity : capacities) {
            Stats capStats = benchmarkInsertEnd(
                    "Q1", "arraylist_capacidade_inicial_" + capacity, "ArrayList(cap=" + capacity + ")",
                    () -> new ArrayList<>(capacity), elementCount, TRIALS_CAPACITY
            );
            allStats.put(key(capStats), capStats);
        }

        List<int[]> insertSequences = buildInsertSequences(elementCount, TRIALS_MAIN, 777);
        Stats q2Array = benchmarkInsertRandom("Q2", "insercao_indice_aleatorio", "ArrayList", ArrayList::new, insertSequences);
        Stats q2Linked = benchmarkInsertRandom("Q2", "insercao_indice_aleatorio", "LinkedList", LinkedList::new, insertSequences);
        allStats.put(key(q2Array), q2Array);
        allStats.put(key(q2Linked), q2Linked);

        Stats q3FirstArray = benchmarkRemoveFirst("Q3", "remocao_primeiro", "ArrayList", ArrayList::new, elementCount, TRIALS_MAIN);
        Stats q3FirstLinked = benchmarkRemoveFirst("Q3", "remocao_primeiro", "LinkedList", LinkedList::new, elementCount, TRIALS_MAIN);
        allStats.put(key(q3FirstArray), q3FirstArray);
        allStats.put(key(q3FirstLinked), q3FirstLinked);

        Stats q3LastArray = benchmarkRemoveLast("Q3", "remocao_ultimo", "ArrayList", ArrayList::new, elementCount, TRIALS_MAIN);
        Stats q3LastLinked = benchmarkRemoveLast("Q3", "remocao_ultimo", "LinkedList", LinkedList::new, elementCount, TRIALS_MAIN);
        allStats.put(key(q3LastArray), q3LastArray);
        allStats.put(key(q3LastLinked), q3LastLinked);

        List<int[]> removalSequences = buildRemovalSequences(elementCount, TRIALS_MAIN, 1313);
        Stats q4Array = benchmarkRemoveRandom("Q4", "remocao_indice_aleatorio", "ArrayList", ArrayList::new, elementCount, removalSequences);
        Stats q4Linked = benchmarkRemoveRandom("Q4", "remocao_indice_aleatorio", "LinkedList", LinkedList::new, elementCount, removalSequences);
        allStats.put(key(q4Array), q4Array);
        allStats.put(key(q4Linked), q4Linked);

        List<int[]> accessSequences = buildAccessSequences(elementCount, ACCESS_COUNT, TRIALS_MAIN, 2026);
        Stats q5Array = benchmarkRandomAccess("Q5", "acesso_aleatorio_10000", "ArrayList", ArrayList::new, elementCount, accessSequences);
        Stats q5Linked = benchmarkRandomAccess("Q5", "acesso_aleatorio_10000", "LinkedList", LinkedList::new, elementCount, accessSequences);
        allStats.put(key(q5Array), q5Array);
        allStats.put(key(q5Linked), q5Linked);

        try {
            writeResults(allStats, elementCount);
            System.out.println("Benchmark concluido. Resultados em: benchmark-results/");
        } catch (IOException e) {
            throw new RuntimeException("Falha ao gravar resultados", e);
        }
    }

    private static String key(Stats stats) {
        return stats.question + "|" + stats.scenario + "|" + stats.structure;
    }

    private static void warmup(int n) {
        int size = Math.max(1_000, n);
        for (int i = 0; i < WARMUP_ROUNDS; i++) {
            List<Integer> arr = new ArrayList<>();
            List<Integer> lnk = new LinkedList<>();
            for (int j = 0; j < size; j++) {
                arr.add(j);
                lnk.add(j);
            }
            for (int j = 0; j < Math.min(5_000, size); j++) {
                blackhole += arr.get(j % arr.size());
                blackhole += lnk.get(j % lnk.size());
            }
            while (!arr.isEmpty()) {
                arr.remove(arr.size() - 1);
            }
            while (!lnk.isEmpty()) {
                lnk.remove(lnk.size() - 1);
            }
        }
    }

    private static Stats benchmarkInsertEnd(String question, String scenario, String structure, ListFactory factory, int n, int trials) {
        List<Long> times = new ArrayList<>(trials);
        for (int t = 0; t < trials; t++) {
            long elapsed = elapsedNanos(() -> {
                List<Integer> list = factory.create();
                for (int i = 0; i < n; i++) {
                    list.add(i);
                }
                blackhole += list.size();
            });
            times.add(elapsed);
        }
        return new Stats(question, scenario, structure, times);
    }

    private static Stats benchmarkInsertRandom(String question, String scenario, String structure, ListFactory factory, List<int[]> sequences) {
        List<Long> times = new ArrayList<>(sequences.size());
        for (int[] seq : sequences) {
            long elapsed = elapsedNanos(() -> {
                List<Integer> list = factory.create();
                for (int i = 0; i < seq.length; i++) {
                    list.add(seq[i], i);
                }
                blackhole += list.size();
            });
            times.add(elapsed);
        }
        return new Stats(question, scenario, structure, times);
    }

    private static Stats benchmarkRemoveFirst(String question, String scenario, String structure, ListFactory factory, int n, int trials) {
        List<Long> times = new ArrayList<>(trials);
        for (int t = 0; t < trials; t++) {
            List<Integer> list = buildFilledList(factory, n);
            long elapsed = elapsedNanos(() -> {
                while (!list.isEmpty()) {
                    blackhole += list.remove(0);
                }
            });
            times.add(elapsed);
        }
        return new Stats(question, scenario, structure, times);
    }

    private static Stats benchmarkRemoveLast(String question, String scenario, String structure, ListFactory factory, int n, int trials) {
        List<Long> times = new ArrayList<>(trials);
        for (int t = 0; t < trials; t++) {
            List<Integer> list = buildFilledList(factory, n);
            long elapsed = elapsedNanos(() -> {
                while (!list.isEmpty()) {
                    blackhole += list.remove(list.size() - 1);
                }
            });
            times.add(elapsed);
        }
        return new Stats(question, scenario, structure, times);
    }

    private static Stats benchmarkRemoveRandom(String question, String scenario, String structure, ListFactory factory, int n, List<int[]> sequences) {
        List<Long> times = new ArrayList<>(sequences.size());
        for (int[] seq : sequences) {
            List<Integer> list = buildFilledList(factory, n);
            long elapsed = elapsedNanos(() -> {
                for (int idx : seq) {
                    blackhole += list.remove(idx);
                }
            });
            times.add(elapsed);
        }
        return new Stats(question, scenario, structure, times);
    }

    private static Stats benchmarkRandomAccess(String question, String scenario, String structure, ListFactory factory, int n, List<int[]> sequences) {
        List<Long> times = new ArrayList<>(sequences.size());
        for (int[] seq : sequences) {
            List<Integer> list = buildFilledList(factory, n);
            long elapsed = elapsedNanos(() -> {
                long local = 0L;
                for (int idx : seq) {
                    local += list.get(idx);
                }
                blackhole += local;
            });
            times.add(elapsed);
        }
        return new Stats(question, scenario, structure, times);
    }

    private static List<Integer> buildFilledList(ListFactory factory, int n) {
        List<Integer> list = factory.create();
        for (int i = 0; i < n; i++) {
            list.add(i);
        }
        return list;
    }

    private static long elapsedNanos(Runnable runnable) {
        long start = System.nanoTime();
        runnable.run();
        return System.nanoTime() - start;
    }

    private static List<int[]> buildInsertSequences(int n, int trials, long seedBase) {
        List<int[]> sequences = new ArrayList<>(trials);
        for (int t = 0; t < trials; t++) {
            Random random = new Random(seedBase + t);
            int[] seq = new int[n];
            for (int i = 0; i < n; i++) {
                seq[i] = random.nextInt(i + 1);
            }
            sequences.add(seq);
        }
        return sequences;
    }

    private static List<int[]> buildRemovalSequences(int n, int trials, long seedBase) {
        List<int[]> sequences = new ArrayList<>(trials);
        for (int t = 0; t < trials; t++) {
            Random random = new Random(seedBase + t);
            int[] seq = new int[n];
            for (int i = 0; i < n; i++) {
                seq[i] = random.nextInt(n - i);
            }
            sequences.add(seq);
        }
        return sequences;
    }

    private static List<int[]> buildAccessSequences(int n, int accesses, int trials, long seedBase) {
        List<int[]> sequences = new ArrayList<>(trials);
        for (int t = 0; t < trials; t++) {
            Random random = new Random(seedBase + t);
            int[] seq = new int[accesses];
            for (int i = 0; i < accesses; i++) {
                seq[i] = random.nextInt(n);
            }
            sequences.add(seq);
        }
        return sequences;
    }

    private static void writeResults(Map<String, Stats> allStats, int elementCount) throws IOException {
        Path outDir = Paths.get("benchmark-results");
        Files.createDirectories(outDir);

        writeRawCsv(outDir.resolve("raw_times.csv"), allStats);
        writeAveragesCsv(outDir.resolve("averages.csv"), allStats);
        writeSummary(outDir.resolve("summary.txt"), allStats, elementCount);
    }

    private static void writeRawCsv(Path path, Map<String, Stats> allStats) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("question,scenario,structure,trial,time_ns,time_ms\n");
        DecimalFormat df = decimalFormat();

        for (Stats s : allStats.values()) {
            for (int i = 0; i < s.timesNs.size(); i++) {
                long ns = s.timesNs.get(i);
                sb.append(s.question).append(',')
                        .append(s.scenario).append(',')
                        .append(s.structure).append(',')
                        .append(i + 1).append(',')
                        .append(ns).append(',')
                        .append(df.format(ns / 1_000_000.0)).append('\n');
            }
        }

        Files.writeString(path, sb.toString(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    private static void writeAveragesCsv(Path path, Map<String, Stats> allStats) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("question,scenario,structure,trials,avg_ns,avg_ms\n");
        DecimalFormat df = decimalFormat();

        for (Stats s : allStats.values()) {
            sb.append(s.question).append(',')
                    .append(s.scenario).append(',')
                    .append(s.structure).append(',')
                    .append(s.timesNs.size()).append(',')
                    .append(df.format(s.avgNs())).append(',')
                    .append(df.format(s.avgMs())).append('\n');
        }

        Files.writeString(path, sb.toString(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    private static void writeSummary(Path path, Map<String, Stats> allStats, int elementCount) throws IOException {
        DecimalFormat df = decimalFormat();
        StringBuilder sb = new StringBuilder();

        sb.append("Configuracao\n");
        sb.append("- elementos_por_lista=").append(elementCount).append('\n');
        sb.append("- testes_principais=").append(TRIALS_MAIN).append('\n');
        sb.append("- testes_capacidade_inicial=").append(TRIALS_CAPACITY).append('\n');
        sb.append("- acessos_aleatorios_q5=").append(ACCESS_COUNT).append('\n');
        sb.append('\n');

        appendComparison(sb, allStats, "Q1", "insercao_final", "ArrayList", "LinkedList", df);
        appendCapacityRanking(sb, allStats, df);
        appendComparison(sb, allStats, "Q2", "insercao_indice_aleatorio", "ArrayList", "LinkedList", df);
        appendComparison(sb, allStats, "Q3", "remocao_primeiro", "ArrayList", "LinkedList", df);
        appendComparison(sb, allStats, "Q3", "remocao_ultimo", "ArrayList", "LinkedList", df);
        appendComparison(sb, allStats, "Q4", "remocao_indice_aleatorio", "ArrayList", "LinkedList", df);
        appendComparison(sb, allStats, "Q5", "acesso_aleatorio_10000", "ArrayList", "LinkedList", df);

        Files.writeString(path, sb.toString(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    private static void appendComparison(StringBuilder sb, Map<String, Stats> allStats,
                                         String question, String scenario,
                                         String structureA, String structureB,
                                         DecimalFormat df) {
        Stats a = allStats.get(question + "|" + scenario + "|" + structureA);
        Stats b = allStats.get(question + "|" + scenario + "|" + structureB);
        if (a == null || b == null) {
            return;
        }

        double avgA = a.avgMs();
        double avgB = b.avgMs();

        String faster;
        double speedup;
        if (avgA < avgB) {
            faster = structureA;
            speedup = avgB / avgA;
        } else {
            faster = structureB;
            speedup = avgA / avgB;
        }

        sb.append(question).append(" - ").append(scenario).append('\n');
        sb.append("- ").append(structureA).append("_media_ms=").append(df.format(avgA)).append('\n');
        sb.append("- ").append(structureB).append("_media_ms=").append(df.format(avgB)).append('\n');
        sb.append("- mais_rapida=").append(faster).append('\n');
        sb.append("- fator_vezes=").append(df.format(speedup)).append('\n');
        sb.append('\n');
    }

    private static void appendCapacityRanking(StringBuilder sb, Map<String, Stats> allStats, DecimalFormat df) {
        Stats c10 = allStats.get("Q1|arraylist_capacidade_inicial_10|ArrayList(cap=10)");
        Stats c1000 = allStats.get("Q1|arraylist_capacidade_inicial_1000|ArrayList(cap=1000)");
        Stats c100000 = allStats.get("Q1|arraylist_capacidade_inicial_100000|ArrayList(cap=100000)");
        if (c10 == null || c1000 == null || c100000 == null) {
            return;
        }

        Stats fastest = c10;
        if (c1000.avgMs() < fastest.avgMs()) {
            fastest = c1000;
        }
        if (c100000.avgMs() < fastest.avgMs()) {
            fastest = c100000;
        }

        sb.append("Q1 - capacidade_inicial_arraylist\n");
        sb.append("- cap_10_media_ms=").append(df.format(c10.avgMs())).append('\n');
        sb.append("- cap_1000_media_ms=").append(df.format(c1000.avgMs())).append('\n');
        sb.append("- cap_100000_media_ms=").append(df.format(c100000.avgMs())).append('\n');
        sb.append("- mais_rapida=").append(fastest.structure).append('\n');
        sb.append('\n');
    }

    private static DecimalFormat decimalFormat() {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        DecimalFormat df = new DecimalFormat("0.000000", symbols);
        df.setGroupingUsed(false);
        return df;
    }
}